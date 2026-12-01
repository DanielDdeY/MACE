package com.mace.linux.demo;

import com.mace.domain.model.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicBoolean;

/** Small fixture-based checks. No sensor, driver, GUI, process kill or permission change. */
final class SensorChecks {
    private static int checks;
    private static void require(boolean condition, String reason) {
        if (!condition) throw new IllegalStateException("Fixture fallo: " + reason);
        checks++;
    }
    private static void put(Path root, String file, String value) throws Exception {
        Path path = root.resolve(file);
        Files.createDirectories(path.getParent());
        Files.writeString(path, value);
    }

    static void run() throws Exception {
        Path output = Path.of(System.getProperty("mace.linux.check.output", "linux/target"));
        Files.createDirectories(output);
        Path root = Files.createTempDirectory(output, "sensor-fixture-");
        Path proc = root.resolve("proc"), sys = root.resolve("sys");
        put(proc, "cpuinfo", "vendor_id : GenuineIntel\n");
        put(proc, "stat", "cpu 100 0 100 800 0 0 0 0 50 0\n");
        put(proc, "meminfo", "MemTotal: 8192000 kB\nMemAvailable: 4096000 kB\n");
        put(sys, "class/hwmon/hwmon7/name", "coretemp");
        put(sys, "class/hwmon/hwmon7/temp1_label", "Package id 0");
        put(sys, "class/hwmon/hwmon7/temp1_input", "43000");
        put(sys, "class/hwmon/hwmon7/temp2_label", "Core 0");
        put(sys, "class/hwmon/hwmon7/temp2_input", "47000");
        put(sys, "class/powercap/intel-rapl0/name", "package-0");
        put(sys, "class/powercap/intel-rapl0/max_energy_range_uj", "100000000");
        put(sys, "class/powercap/intel-rapl0/energy_uj", "95000000");
        var clock = new AtomicLong(1_000_000_000L);
        var fanStopped = new AtomicBoolean();
        NvidiaTelemetry fake = pci -> new NvidiaTelemetry.Sample("NVIDIA simulada",
                MetricReading.valid(43), MetricReading.unavailable(MetricState.UNSUPPORTED),
                MetricReading.unavailable(MetricState.UNSUPPORTED), fanStopped.get() ? LongMetricReading.valid(0)
                        : LongMetricReading.unavailable(MetricState.UNSUPPORTED),
                LongMetricReading.valid(64 * 1024 * 1024L), LongMetricReading.valid(2004 * 1024 * 1024L));
        for (String entry : new String[]{"intel", "nvidia"}) {
            String prefix = "bus/pci/devices/" + entry + "/";
            put(sys, prefix + "class", entry.equals("intel") ? "0x030000" : "0x030200");
            put(sys, prefix + "vendor", entry.equals("intel") ? "0x8086" : "0x10de");
            put(sys, prefix + "device", entry.equals("intel") ? "0x1616" : "0x1299");
            put(sys, prefix + "uevent", "PCI_SLOT_NAME=" + (entry.equals("intel") ? "0000:00:02.0" : "0000:04:00.0"));
        }
        try (var sensors = new LinuxSensorsAdapter(proc, sys, fake, Clock.systemUTC(), clock::get)) {
            var first = sensors.fetchHardwareSnapshot();
            require(first.cpu().usagePercent().state() == MetricState.WARMING_UP, "primera CPU");
            require(first.cpu().powerWatts().state() == MetricState.WARMING_UP, "primera RAPL");
            require(first.cpu().temperatureCelsius().value() == 43, "package antes de core, hwmon no fijo");
            require(first.memory().totalBytes().value() == 8192000L * 1024 && first.memory().usedPercent().value() == 50,
                    "RAM kB a bytes y MemAvailable");
            require(first.gpus().size() == 2 && !first.gpus().get(0).adapterId().equals(first.gpus().get(1).adapterId()), "GPU separadas");
            var intel = first.gpus().get(0); var nv = first.gpus().get(1);
            require(intel.adapter().vendorId() == 0x8086 && !intel.temperatureCelsius().isValid(), "Intel no hereda CPU");
            require(nv.temperatureCelsius().isValid() && nv.videoMemoryTotalBytes().value() == 2004L * 1024 * 1024
                    && nv.usagePercent().state() == MetricState.UNSUPPORTED && nv.powerWatts().state() == MetricState.UNSUPPORTED,
                    "920M parcial no invalida temperatura/VRAM");
            require(!nv.fanRpm().isValid() && nv.fanPercent().state() == MetricState.UNSUPPORTED, "ventilador no se inventa");
            put(proc, "stat", "cpu 150 0 100 850 0 0 0 0 100 0\n");
            put(sys, "class/powercap/intel-rapl0/energy_uj", "5000000");
            clock.addAndGet(1_000_000_000L);
            var next = sensors.fetchHardwareSnapshot();
            require(next.cpu().usagePercent().value() == 50, "CPU guest no contado dos veces");
            require(next.cpu().powerWatts().value() == 10, "RAPL wrap y microjoules/segundo");
            put(proc, "stat", "cpu 150 0 100 950 0 0 0 0 100 0\n");
            clock.addAndGet(1_000_000_000L);
            require(sensors.fetchHardwareSnapshot().cpu().usagePercent().value() == 0, "cero CPU legitimo");
            fanStopped.set(true);
            var stopped = sensors.fetchHardwareSnapshot().gpus().get(1).fanPercent();
            require(stopped.isValid() && stopped.value() == 0, "cero ventilador legitimo");
            put(proc, "meminfo", "MemTotal: 100 kB\nMemAvailable: 101 kB\n");
            require(!sensors.fetchHardwareSnapshot().memory().totalBytes().isValid(), "RAM incoherente no valida");
            put(sys, "class/hwmon/hwmon7/temp1_fault", "1");
            require(sensors.fetchHardwareSnapshot().cpu().temperatureCelsius().value() == 47, "sensor fault no usado");
            put(sys, "class/hwmon/hwmon7/temp2_input", "no-es-numero");
            require(!sensors.fetchHardwareSnapshot().cpu().temperatureCelsius().isValid(), "temperatura fallida no conserva muestra vieja");
            put(proc, "stat", "cpu roto\n");
            require(sensors.fetchHardwareSnapshot().cpu().usagePercent().state() == MetricState.READ_FAILED, "CPU malformada no se convierte en cero");
            put(proc, "stat", "cpu 150 0 100 950 0 0 0 0 100 0\n");
            clock.addAndGet(6_000_000_000L);
            var gap = sensors.fetchHardwareSnapshot();
            require(gap.cpu().usagePercent().state() == MetricState.WARMING_UP
                    && gap.cpu().powerWatts().state() == MetricState.WARMING_UP, "intervalo largo invalida diferencial");
        }
        require(NvmlLibrary.state(3) == MetricState.UNSUPPORTED && NvmlLibrary.state(4) == MetricState.ACCESS_DENIED
                && NvmlLibrary.state(15) == MetricState.DEVICE_INACTIVE, "motivos NVML");
        System.out.println("PASS sensor_fixtures=" + checks + " simulated=1 real_hardware_tested=0 nvml_native_called=0");
    }
}
