package com.mace.linux.demo;

import com.mace.application.usecase.ListProcessesService;
import com.mace.application.usecase.MonitoringService;
import com.mace.application.usecase.PollSystemMetricsService;
import com.mace.application.usecase.ProcessInspectionService;
import com.mace.application.usecase.TerminateProcessService;
import com.mace.domain.service.HangDetector;
import com.mace.domain.service.MemoryLeakDetector;
import com.mace.domain.service.SystemProcessGuard;
import com.mace.domain.service.ThermalAlertEvaluator;
import com.mace.infrastructure.mock.MockProcessAdapter;
import com.mace.infrastructure.mock.MockScenario;
import com.mace.infrastructure.mock.MockSensorsAdapter;
import com.mace.infrastructure.telemetry.NoOpBlackboxSink;
import com.mace.infrastructure.telemetry.SubmissionTelemetryPublisher;

import java.time.Clock;

/** Simulation only: no native adapter, Windows instance reservation or persistent sink. */
final class PreviewSession implements DemoSession {
    final SubmissionTelemetryPublisher publisher = new SubmissionTelemetryPublisher();
    final MonitoringService monitoring;
    final TerminateProcessService termination;

    PreviewSession(MockScenario scenario, long seed) {
        var sensors = new MockSensorsAdapter(scenario, seed, Clock.systemUTC(), System::nanoTime);
        var processes = new MockProcessAdapter(seed);
        var blackbox = new NoOpBlackboxSink();
        var poll = new PollSystemMetricsService(sensors, publisher, blackbox, new ThermalAlertEvaluator());
        termination = new TerminateProcessService(processes, new SystemProcessGuard(), blackbox, Clock.systemUTC());
        monitoring = new MonitoringService(poll, new ListProcessesService(processes),
                new ProcessInspectionService(processes), new MemoryLeakDetector(), new HangDetector(),
                blackbox, publisher);
    }

    @Override public MonitoringService monitoring() { return monitoring; }
    @Override public TerminateProcessService termination() { return termination; }
    @Override public SubmissionTelemetryPublisher publisher() { return publisher; }
    @Override public void close() {
        try { monitoring.close(); }
        finally { publisher.close(); }
    }
}
