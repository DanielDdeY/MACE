package com.mace.linux.demo;

import com.mace.domain.model.*;
import com.mace.domain.port.out.ProcessLifecyclePort;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;

/** Actual process inventory, RSS only. No kill API and no claim about X11 responsiveness. */
final class LinuxReadOnlyProcesses implements ProcessLifecyclePort {
    private static LongMetricReading rss(long pid) {
        try {
            for (String line : Files.readAllLines(Path.of("/proc", Long.toString(pid), "status"))) {
                if (line.startsWith("VmRSS:")) {
                    String[] parts = line.trim().split("\\s+");
                    if (parts.length < 3 || !parts[2].equals("kB")) break;
                    return LongMetricReading.valid(Math.multiplyExact(Long.parseLong(parts[1]), 1024L));
                }
            }
            return LongMetricReading.unavailable(MetricState.UNSUPPORTED);
        } catch (IOException | IllegalArgumentException | ArithmeticException | SecurityException error) {
            MetricState state=error instanceof java.nio.file.AccessDeniedException || error instanceof SecurityException
                    ? MetricState.ACCESS_DENIED : error instanceof java.nio.file.NoSuchFileException
                    ? MetricState.NO_PROVIDER : MetricState.READ_FAILED;
            return LongMetricReading.unavailable(state);
        }
    }

    @Override public ProcessInventory enumerateProcesses() {
        var entries = new ArrayList<ProcessEntry>();
        int skipped = 0;
        try (var stream = ProcessHandle.allProcesses()) {
            for (ProcessHandle handle : stream.toList()) {
                try {
                    var info = handle.info();
                    if (info.startInstant().isEmpty() || info.command().isEmpty()) { skipped++; continue; }
                    String command = info.command().orElseThrow();
                    var identity = ProcessIdentity.of(handle.pid(), ProcessIdentity.toFileTime(info.startInstant().orElseThrow()));
                    var resident = rss(handle.pid());
                    if (!handle.isAlive()) { skipped++; continue; }
                    entries.add(new ProcessEntry(identity, Path.of(command).getFileName().toString(), ImagePath.of(command),
                            new MemoryMetrics(resident, LongMetricReading.unavailable(MetricState.UNSUPPORTED))));
                } catch (RuntimeException error) { skipped++; }
            }
        }
        return new ProcessInventory(entries, skipped, Instant.now(), System.nanoTime());
    }

    @Override public ProcessSampleResult sample(ProcessIdentity identity) {
        var handle = ProcessHandle.of(identity.pid().value());
        if (handle.isEmpty()) return ProcessSampleResult.failed(identity, ProcessQueryStatus.PROCESS_EXITED, 0);
        var start = handle.orElseThrow().info().startInstant();
        if (start.isEmpty()) return ProcessSampleResult.failed(identity, ProcessQueryStatus.ACCESS_DENIED, 0);
        if (ProcessIdentity.toFileTime(start.orElseThrow()) != identity.creationTime100nsUtc()) {
            return ProcessSampleResult.failed(identity, ProcessQueryStatus.PID_REUSED, 0);
        }
        var resident = rss(identity.pid().value());
        if (!handle.orElseThrow().isAlive()) return ProcessSampleResult.failed(identity, ProcessQueryStatus.PROCESS_EXITED, 0);
        return ProcessSampleResult.of(new ProcessSample(identity, System.nanoTime(), resident,
                LongMetricReading.unavailable(MetricState.UNSUPPORTED)));
    }

    @Override public ResponsivenessResult checkResponsiveness(ProcessIdentity identity) {
        return ResponsivenessResult.of(identity, ResponsivenessOutcome.ERROR); // Unimplemented, not "responding".
    }

    @Override public TerminationAttempt terminate(ProcessIdentity identity) {
        return new TerminationAttempt(identity, TerminationOutcome.PROTECTED_PROCESS, 0); // Intentionally no kill call.
    }
}
