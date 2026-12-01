package com.mace.linux.demo;

import com.mace.infrastructure.mock.MockScenario;
import com.mace.infrastructure.nativebridge.NativeLoadProfile;
import javafx.application.Application;

import java.util.Arrays;
import java.util.Locale;

/** Separate Linux entry: real data is never silently replaced by Preview. */
public final class LinuxDemoLauncher {
    private static boolean realMode;
    private static boolean nativeMode;
    private static NativeRealSession nativeSession;
    private LinuxDemoLauncher() { }

    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !java.util.Set.of("--preview", "--check-preview", "--real", "--check-real", "--check-fixtures",
                "--native-real", "--check-native", "--check-native-codec", "--check-native-ffi").contains(args[0])) {
            throw new IllegalArgumentException("Modo Linux desconocido; consulta run-demo.sh --help.");
        }
        if (args[0].equals("--check-fixtures")) { SensorChecks.run(); return; }
        if (args[0].equals("--check-native-codec")) { NativeCpuRamChecks.codec(); return; }
        if (args[0].equals("--check-native-ffi")) {
            try { NativeCpuRamChecks.fixture(java.nio.file.Path.of(System.getProperty("mace.linux.native.fixture",""))); }
            catch (RuntimeException | LinkageError error) { throw new IllegalStateException("No se pudo ejecutar el fixture FFM Linux."); }
            return;
        }
        nativeMode=args[0].equals("--native-real") || args[0].equals("--check-native");
        realMode = nativeMode || args[0].equals("--real") || args[0].equals("--check-real");
        // Validate before the toolkit starts; unknown scenarios must not silently fall back.
        if (!realMode) { scenario(); seed(); }
        if (args[0].equals("--check-preview")) {
            checkPreview();
            return;
        }
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).equals("linux")) {
            throw new IllegalStateException("Los sensores y la ventana son solo para Linux; las comprobaciones simuladas son portables.");
        }
        if (args[0].equals("--check-native")) { NativeCpuRamChecks.real(); return; }
        if (args[0].equals("--check-real")) { checkReal(); return; }
        System.out.println("MACE_LINUX mode=" + (realMode ? "REAL simulated=0" : "PREVIEW simulated=1")
                + " backend=" + (nativeMode ? "C" : "JAVA") + " windows_native_loaded=0 blackbox_persistence=0");
        if (nativeMode) nativeSession=new NativeRealSession(); // Load/verify C before JavaFX starts.
        try { Application.launch(LinuxPreviewApplication.class); }
        finally { if (nativeSession!=null) nativeSession.close(); }
    }

    static boolean realMode() { return realMode; }
    static boolean nativeMode() { return nativeMode; }
    static DemoSession nativeSession() {
        if (nativeSession==null) throw LinuxNativeCodec.failure();
        return nativeSession;
    }

    private static String decimal(com.mace.domain.model.MetricReading value) {
        return value.state() + (value.isValid() ? "=" + String.format(Locale.ROOT, "%.2f", value.value()) : "");
    }

    private static String integer(com.mace.domain.model.LongMetricReading value) {
        return value.state() + (value.isValid() ? "=" + value.value() : "");
    }

    private static void checkReal() throws Exception {
        try (var sensors = new LinuxSensorsAdapter()) {
            com.mace.domain.model.HardwareSnapshot last = null;
            for (int i = 0; i < 3; i++) {
                if (i > 0) Thread.sleep(1000);
                last = sensors.fetchHardwareSnapshot();
                System.out.println("SAMPLE n=" + (i + 1) + " cpu_usage=" + decimal(last.cpu().usagePercent())
                        + " cpu_C=" + decimal(last.cpu().temperatureCelsius()) + " cpu_W=" + decimal(last.cpu().powerWatts())
                        + " ram_total_bytes=" + integer(last.memory().totalBytes()) + " ram_available_bytes=" + integer(last.memory().availableBytes()));
                for (var gpu : last.gpus()) {
                    System.out.println("GPU index=" + gpu.adapter().adapterIndex() + " vendor=" + gpu.adapter().vendor()
                            + " temp_C=" + decimal(gpu.temperatureCelsius()) + " usage=" + decimal(gpu.usagePercent())
                            + " watts=" + decimal(gpu.powerWatts()) + " fan_percent=" + integer(gpu.fanPercent())
                            + " fan_rpm=" + integer(gpu.fanRpm()) + " vram_used_bytes=" + integer(gpu.videoMemoryUsedBytes())
                            + " vram_total_bytes=" + integer(gpu.videoMemoryTotalBytes()));
                }
            }
            boolean cpu = last != null && last.cpu().usagePercent().isValid() && last.cpu().temperatureCelsius().isValid()
                    && last.memory().totalBytes().isValid() && last.memory().availableBytes().isValid();
            boolean nvidia = last != null && last.gpus().stream().anyMatch(gpu -> gpu.adapter().vendorId() == 0x10de
                    && gpu.temperatureCelsius().isValid() && gpu.videoMemoryTotalBytes().isValid());
            if (!cpu || (Boolean.getBoolean("mace.linux.requireNvidia") && !nvidia)) {
                throw new IllegalStateException("NO VERIFICADO: faltan lecturas obligatorias; ver estados anteriores.");
            }
            System.out.println("PASS real_cpu_ram=1 nvidia_temp_vram=" + (nvidia ? 1 : 0) + " cpu_power_required=0 gui_tested=0");
        }
    }

    static MockScenario scenario() {
        return MockScenario.valueOf(System.getProperty(MockScenario.PROPERTY, "DUAL_GPU")
                .trim().toUpperCase(Locale.ROOT));
    }

    static long seed() {
        return Long.parseLong(System.getProperty(MockScenario.SEED_PROPERTY, "42"));
    }

    private static void checkPreview() {
        if (!NativeLoadProfile.isDevelopment()) throw new IllegalStateException("Falta perfil development Linux.");
        for (String resource : Arrays.asList("/fxml/MainDashboard.fxml", "/styles/hud.css", "/styles/dark-theme.css")) {
            if (LinuxDemoLauncher.class.getResource(resource) == null) {
                throw new IllegalStateException("Falta recurso UI: " + resource);
            }
        }
        try (var session = new PreviewSession(scenario(), seed())) {
            for (int i = 1; i <= 4; i++) {
                var snapshot = session.monitoring.tick();
                if (snapshot.sequence() != i || snapshot.hardwareSequence() != i
                        || !snapshot.hardware().memory().totalBytes().isValid()
                        || !snapshot.hardware().cpu().usagePercent().isValid()
                        || snapshot.processes().isEmpty() || snapshot.blackbox().enabled()) {
                    throw new IllegalStateException("Fallo del flujo Preview compartido.");
                }
                if (scenario() == MockScenario.DUAL_GPU && snapshot.hardware().gpus().size() != 2) {
                    throw new IllegalStateException("DUAL_GPU no entrego dos GPU simuladas.");
                }
            }
        }
        System.out.println("PASS preview_pipeline=4 simulated=1 resources=3 development=1 gui_tested=0 sensors_tested=0");
    }
}
