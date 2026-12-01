package com.mace.linux.demo;

import com.mace.application.usecase.*;
import com.mace.domain.service.*;
import com.mace.infrastructure.telemetry.NoOpBlackboxSink;
import com.mace.infrastructure.telemetry.SubmissionTelemetryPublisher;

import java.time.Clock;

/** Real Linux hardware and read-only processes; never a fallback to mock data. */
final class RealSession implements DemoSession {
    private final LinuxSensorsAdapter sensors = new LinuxSensorsAdapter();
    private final SubmissionTelemetryPublisher publisher = new SubmissionTelemetryPublisher();
    private final MonitoringService monitoring;
    private final TerminateProcessService termination;

    RealSession() {
        var processes = new LinuxReadOnlyProcesses();
        var blackbox = new NoOpBlackboxSink();
        var poll = new PollSystemMetricsService(sensors, publisher, blackbox, new ThermalAlertEvaluator());
        termination = new TerminateProcessService(processes, new SystemProcessGuard(), blackbox, Clock.systemUTC());
        monitoring = new MonitoringService(poll, new ListProcessesService(processes), new ProcessInspectionService(processes),
                new MemoryLeakDetector(), new HangDetector(), blackbox, publisher);
    }

    @Override public MonitoringService monitoring() { return monitoring; }
    @Override public TerminateProcessService termination() { return termination; }
    @Override public SubmissionTelemetryPublisher publisher() { return publisher; }
    @Override public void close() {
        try { monitoring.close(); }
        finally { try { sensors.close(); } finally { publisher.close(); } }
    }
}
