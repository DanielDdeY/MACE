package com.mace.linux.demo;

import com.mace.domain.model.MetricReading;
import com.mace.domain.model.MetricState;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

/** Read-only sysfs/proc helpers. No shell, permission changes or privileged fallback. */
final class SensorFiles {
    private SensorFiles() { }

    static String text(Path path) throws IOException { return Files.readString(path).trim(); }
    static long number(Path path) throws IOException { return Long.parseLong(text(path)); }

    static List<Path> directories(Path root) throws IOException {
        try (var stream = Files.list(root)) {
            return stream.filter(Files::isDirectory).sorted().toList();
        }
    }

    static MetricState failure(Exception error) {
        if (error instanceof AccessDeniedException || error instanceof SecurityException) return MetricState.ACCESS_DENIED;
        if (error instanceof NoSuchFileException) return MetricState.NO_PROVIDER;
        return MetricState.READ_FAILED;
    }

    static MetricReading scaled(Path path, double divisor) {
        try {
            long value = number(path);
            if (value < 0) return MetricReading.unavailable(MetricState.READ_FAILED);
            return MetricReading.valid(value / divisor);
        } catch (IOException | IllegalArgumentException | SecurityException error) {
            return MetricReading.unavailable(failure(error));
        }
    }
}
