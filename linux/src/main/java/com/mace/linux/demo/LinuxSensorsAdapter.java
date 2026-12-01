package com.mace.linux.demo;

import com.mace.domain.model.*;
import com.mace.domain.port.out.HardwareSensorsPort;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/** Linux-only sensor implementation. Never calls CP_*, LHM, PawnIO or a subprocess. */
final class LinuxSensorsAdapter implements HardwareSensorsPort, AutoCloseable {
    private final Path sys;
    private final LinuxCpuMemory cpuMemory;
    private final NvidiaTelemetry nvidia;
    private final Clock clock;
    private final LongSupplier time;
    private final Map<String, GpuAdapterId> identities = new HashMap<>();
    private List<GpuAdapter> adapters = List.of();
    private boolean closed;
    private record Device(Path path, String pci, GpuAdapter adapter) { }

    LinuxSensorsAdapter() { this(Path.of("/proc"), Path.of("/sys"), new NvmlLibrary(), Clock.systemUTC(), System::nanoTime); }
    LinuxSensorsAdapter(Path proc, Path sys, NvidiaTelemetry nvidia, Clock clock, LongSupplier time) {
        this.sys = sys; this.cpuMemory = new LinuxCpuMemory(proc, sys); this.nvidia = nvidia; this.clock = clock; this.time = time;
    }

    private static int hex(Path file) throws IOException { return Integer.parseUnsignedInt(SensorFiles.text(file).replaceFirst("^0x", ""), 16); }

    private List<Device> devices() {
        List<Device> result = new ArrayList<>();
        try {
            for (Path path : SensorFiles.directories(sys.resolve("bus/pci/devices"))) {
                try {
                    if ((hex(path.resolve("class")) >>> 16) != 3) continue;
                    String pci = path.getFileName().toString();
                    if (Files.exists(path.resolve("uevent"))) {
                        for (String line : Files.readAllLines(path.resolve("uevent"))) {
                            if (line.startsWith("PCI_SLOT_NAME=")) pci = line.substring("PCI_SLOT_NAME=".length());
                        }
                    }
                    if (!pci.matches("[0-9a-fA-F]{4,8}:[0-9a-fA-F]{2}:[0-9a-fA-F]{2}\\.[0-7]")) continue;
                    int vendor = hex(path.resolve("vendor")), device = hex(path.resolve("device"));
                    GpuAdapterId id = identities.computeIfAbsent(pci, key -> new GpuAdapterId(identities.size() + 1, 0x4c4e5801));
                    String label = (vendor == 0x10de ? "NVIDIA" : vendor == 0x8086 ? "Intel" : vendor == 0x1002 ? "AMD" : "GPU")
                            + " PCI " + String.format("%04x", device) + " (" + pci + ")";
                    result.add(new Device(path, pci, new GpuAdapter(id, vendor, device, 0, 0, 0, result.size(), label)));
                } catch (IOException | IllegalArgumentException | SecurityException ignored) { }
            }
        } catch (IOException | SecurityException ignored) { }
        return result;
    }

    @Override public synchronized HardwareSnapshot fetchHardwareSnapshot() {
        if (closed) throw new IllegalStateException("Sensores Linux cerrados");
        long nanos = time.getAsLong();
        CpuReading cpu = cpuMemory.cpu(nanos);
        SystemMemoryReading memory = cpuMemory.memory(nanos);
        List<GpuReading> gpus = new ArrayList<>();
        for (Device device : devices()) {
            if (device.adapter.vendorId() == 0x10de) {
                NvidiaTelemetry.Sample sample = nvidia.read(device.pci);
                GpuAdapter original = device.adapter;
                GpuAdapter named = sample.name().isBlank() ? original : new GpuAdapter(original.id(), original.vendorId(),
                        original.deviceId(), original.subsystemId(), original.revision(), 0, original.adapterIndex(), sample.name());
                gpus.add(new GpuReading(named, SensorProvider.NVIDIA_NVML, PowerScope.GPU_BOARD,
                        sample.temperature(), sample.power(), sample.usage(), LongMetricReading.unavailable(MetricState.UNSUPPORTED),
                        sample.fanPercent(), sample.used(), sample.total(), nanos));
            } else {
                gpus.add(sysfsGpu(device, nanos));
            }
        }
        adapters = gpus.stream().map(GpuReading::adapter).toList();
        return new HardwareSnapshot(clock.instant(), cpu, gpus, memory);
    }

    private GpuReading sysfsGpu(Device device, long nanos) {
        MetricReading temperature = MetricReading.unavailable(MetricState.UNSUPPORTED);
        LongMetricReading fan = LongMetricReading.unavailable(MetricState.UNSUPPORTED);
        try {
            // Only hwmon attached to this PCI function; never borrow the CPU sensor.
            for (Path chip : SensorFiles.directories(device.path.resolve("hwmon"))) {
                if (Files.exists(chip.resolve("temp1_input"))) temperature = SensorFiles.scaled(chip.resolve("temp1_input"), 1000);
                if (Files.exists(chip.resolve("fan1_input"))) {
                    try { fan = LongMetricReading.valid(SensorFiles.number(chip.resolve("fan1_input"))); }
                    catch (IOException | IllegalArgumentException | SecurityException error) { fan = LongMetricReading.unavailable(SensorFiles.failure(error)); }
                }
            }
        } catch (IOException | SecurityException ignored) { }
        var missing = MetricReading.unavailable(MetricState.UNSUPPORTED);
        var missingInteger = LongMetricReading.unavailable(MetricState.UNSUPPORTED);
        // No fake Intel VRAM capacity from system RAM, no PWM-to-RPM conversion or unknown-scope power.
        return new GpuReading(device.adapter, SensorProvider.NONE, PowerScope.UNKNOWN,
                temperature, missing, missing, fan, missingInteger, missingInteger, missingInteger, nanos);
    }

    @Override public synchronized List<GpuAdapter> listGpuAdapters() {
        return adapters.isEmpty() ? devices().stream().map(Device::adapter).toList() : adapters;
    }

    @Override public synchronized void close() {
        closed = true;
        nvidia.close();
    }
}
