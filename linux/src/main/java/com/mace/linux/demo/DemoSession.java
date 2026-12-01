package com.mace.linux.demo;

import com.mace.application.usecase.MonitoringService;
import com.mace.application.usecase.TerminateProcessService;
import com.mace.infrastructure.telemetry.SubmissionTelemetryPublisher;

interface DemoSession extends AutoCloseable {
    MonitoringService monitoring();
    TerminateProcessService termination();
    SubmissionTelemetryPublisher publisher();
    @Override void close();
}
