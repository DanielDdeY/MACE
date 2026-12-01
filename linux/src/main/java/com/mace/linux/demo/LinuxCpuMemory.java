package com.mace.linux.demo;

import com.mace.domain.model.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** One differential CPU/RAPL sample per hardware tick; RAM and temperatures are fresh reads. */
final class LinuxCpuMemory {
    private final Path proc;
    private final Path sys;
    private long previousTotal = -1;
    private long previousIdle;
    private long previousNanos;
    private final Map<Path, Energy> energies = new HashMap<>();
    private record Energy(long microjoules, long maximum, long nanos) { }
    private record Temperature(int priority, double value) { }

    LinuxCpuMemory(Path proc, Path sys) { this.proc = proc; this.sys = sys; }

    CpuReading cpu(long nanos) {
        return new CpuReading(vendor(), SensorProvider.NONE, PowerScope.CPU_PACKAGE,
                temperature(), power(nanos), usage(nanos), nanos);
    }

    SystemMemoryReading memory(long nanos) {
        try {
            Map<String, Long> values = new HashMap<>();
            for (String line : Files.readAllLines(proc.resolve("meminfo"))) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length >= 3 && (parts[0].equals("MemTotal:") || parts[0].equals("MemAvailable:"))) {
                    if (!parts[2].equals("kB")) throw new IllegalArgumentException("Unidad meminfo desconocida");
                    values.put(parts[0], Math.multiplyExact(Long.parseLong(parts[1]), 1024L));
                }
            }
            long total = values.getOrDefault("MemTotal:", -1L);
            long available = values.getOrDefault("MemAvailable:", -1L);
            if (total <= 0 || available < 0 || available > total) throw new IllegalArgumentException("Memoria incoherente");
            return new SystemMemoryReading(LongMetricReading.valid(total), LongMetricReading.valid(available), nanos);
        } catch (IOException | IllegalArgumentException | ArithmeticException | SecurityException error) {
            return SystemMemoryReading.unavailable(SensorFiles.failure(error), nanos);
        }
    }

    private CpuVendor vendor() {
        try {
            for (String line : Files.readAllLines(proc.resolve("cpuinfo"))) {
                if (line.startsWith("vendor_id")) {
                    if (line.contains("GenuineIntel")) return CpuVendor.INTEL;
                    if (line.contains("AuthenticAMD")) return CpuVendor.AMD;
                }
            }
        } catch (IOException | SecurityException ignored) { }
        return CpuVendor.UNKNOWN;
    }

    private MetricReading usage(long nanos) {
        try (var reader = Files.newBufferedReader(proc.resolve("stat"))) {
            String line = reader.readLine();
            if (line == null || !line.startsWith("cpu ")) throw new IllegalArgumentException("Falta CPU agregada");
            String[] parts = line.trim().split("\\s+");
            if (parts.length < 5) throw new IllegalArgumentException("CPU incompleta");
            long total = 0, idle = 0;
            // user..steal only: guest and guest_nice are already included in user/nice.
            for (int i = 1; i < Math.min(parts.length, 9); i++) {
                long value = Long.parseLong(parts[i]);
                if (value < 0) throw new IllegalArgumentException("Contador CPU negativo");
                total = Math.addExact(total, value);
                if (i == 4 || i == 5) idle = Math.addExact(idle, value);
            }
            long delta = total - previousTotal, idleDelta = idle - previousIdle;
            boolean warming = previousTotal < 0 || total < previousTotal || nanos - previousNanos > 5_000_000_000L;
            previousTotal = total; previousIdle = idle; previousNanos = nanos;
            if (warming || delta == 0) return MetricReading.unavailable(MetricState.WARMING_UP);
            if (delta < 0 || idleDelta < 0 || idleDelta > delta) return MetricReading.unavailable(MetricState.READ_FAILED);
            return MetricReading.valid(100.0 * (delta - idleDelta) / delta);
        } catch (IOException | IllegalArgumentException | ArithmeticException | SecurityException error) {
            previousTotal = -1;
            return MetricReading.unavailable(SensorFiles.failure(error));
        }
    }

    private MetricReading temperature() {
        List<Temperature> values = new ArrayList<>();
        MetricState failed = MetricState.NO_PROVIDER;
        try {
            for (Path chip : SensorFiles.directories(sys.resolve("class/hwmon"))) {
                String name;
                try { name = SensorFiles.text(chip.resolve("name")); }
                catch (IOException | SecurityException error) { continue; }
                if (!name.equals("coretemp") && !name.equals("k10temp")) continue;
                try (var inputs = Files.newDirectoryStream(chip, "temp*_input")) {
                    for (Path input : inputs) {
                        try {
                            String stem = input.getFileName().toString().replace("_input", "");
                            Path fault = chip.resolve(stem + "_fault");
                            if (Files.exists(fault) && SensorFiles.number(fault) != 0) {
                                failed = MetricState.READ_FAILED; continue;
                            }
                            String label = Files.exists(chip.resolve(stem + "_label"))
                                    ? SensorFiles.text(chip.resolve(stem + "_label")).toLowerCase(Locale.ROOT) : "";
                            double degrees = SensorFiles.number(input) / 1000.0;
                            if (degrees < 0 || degrees > 200) { failed = MetricState.READ_FAILED; continue; }
                            int priority = label.startsWith("package id") || label.equals("tdie") ? 0
                                    : label.equals("tctl") ? 1 : 2;
                            values.add(new Temperature(priority, degrees));
                        } catch (IOException | IllegalArgumentException | SecurityException error) { failed = SensorFiles.failure(error); }
                    }
                }
            }
        } catch (IOException | SecurityException error) { failed = SensorFiles.failure(error); }
        int best = values.stream().mapToInt(Temperature::priority).min().orElse(-1);
        return best < 0 ? MetricReading.unavailable(failed)
                : MetricReading.valid(values.stream().filter(v -> v.priority == best).mapToDouble(Temperature::value).max().orElseThrow());
    }

    private List<Path> packages() throws IOException {
        List<Path> found = new ArrayList<>();
        for (Path entry : SensorFiles.directories(sys.resolve("class/powercap"))) {
            if (!entry.getFileName().toString().startsWith("intel-rapl")) continue;
            if (Files.exists(entry.resolve("name")) && SensorFiles.text(entry.resolve("name")).startsWith("package-")) {
                Path real = entry.toRealPath();
                if (!found.contains(real)) found.add(real);
            } else {
                for (Path child : SensorFiles.directories(entry)) {
                    if (child.getFileName().toString().startsWith("intel-rapl") && Files.exists(child.resolve("name"))
                            && SensorFiles.text(child.resolve("name")).startsWith("package-")) {
                        Path real = child.toRealPath();
                        if (!found.contains(real)) found.add(real);
                    }
                }
            }
        }
        return found;
    }

    private MetricReading power(long nanos) {
        try {
            List<Path> domains = packages();
            energies.keySet().retainAll(domains);
            if (domains.isEmpty()) return MetricReading.unavailable(MetricState.NO_PROVIDER);
            double watts = 0;
            boolean warming = false;
            for (Path domain : domains) {
                long energy = SensorFiles.number(domain.resolve("energy_uj"));
                long maximum = SensorFiles.number(domain.resolve("max_energy_range_uj"));
                if (energy < 0 || maximum <= 0 || energy > maximum) throw new IllegalArgumentException("Energia incoherente");
                Energy old = energies.put(domain, new Energy(energy, maximum, nanos));
                if (old == null || old.maximum != maximum || nanos <= old.nanos || nanos - old.nanos > 5_000_000_000L) {
                    warming = true; continue;
                }
                long delta = energy >= old.microjoules ? energy - old.microjoules : maximum - old.microjoules + energy;
                watts += delta * 1000.0 / (nanos - old.nanos);
            }
            return warming ? MetricReading.unavailable(MetricState.WARMING_UP) : MetricReading.valid(watts);
        } catch (IOException | IllegalArgumentException | SecurityException error) {
            energies.clear();
            return MetricReading.unavailable(SensorFiles.failure(error));
        }
    }
}
