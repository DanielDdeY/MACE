package com.mace.linux.demo;

import com.mace.infrastructure.mock.MockScenario;
import com.mace.infrastructure.nativebridge.NativeLoadProfile;
import javafx.application.Application;
import java.util.Arrays;
import java.util.Locale;

/** One C hardware backend; Preview remains explicit and simulated. */
public final class LinuxDemoLauncher {
    private static boolean realMode;
    private static NativeRealSession nativeSession;
    private LinuxDemoLauncher() { }

    public static void main(String[] args) throws Exception {
        // Abierto desde el menu o el paquete instalado, sin argumentos: datos reales, nunca Preview.
        if (args.length==0) args=new String[]{"--real"};
        if (args.length!=1 || !java.util.Set.of("--preview","--check-preview","--real","--check-real",
                "--native-real","--check-native","--check-native-codec","--check-native-ffi","--check-identity").contains(args[0]))
            throw new IllegalArgumentException("Modo Linux desconocido; consulta run-demo.sh --help.");
        if (args[0].equals("--check-native-codec")) { NativeCpuRamChecks.codec(); return; }
        if (args[0].equals("--check-identity")) { LinuxDeviceIdentity.check(); return; }
        if (args[0].equals("--check-native-ffi")) {
            try { NativeCpuRamChecks.fixture(java.nio.file.Path.of(System.getProperty("mace.linux.native.fixture",""))); }
            catch (RuntimeException | LinkageError error) { throw new IllegalStateException("No se pudo ejecutar el fixture FFM Linux."); }
            return;
        }
        realMode=java.util.Set.of("--real","--native-real","--check-real","--check-native").contains(args[0]);
        if (!realMode) { scenario(); seed(); }
        if (args[0].equals("--check-preview")) { checkPreview(); return; }
        if (!System.getProperty("os.name","").toLowerCase(Locale.ROOT).equals("linux"))
            throw new IllegalStateException("La ventana y los sensores reales requieren Linux.");
        if (args[0].equals("--check-real") || args[0].equals("--check-native")) { NativeCpuRamChecks.real(); return; }
        System.out.println("MACE_LINUX mode="+(realMode ? "REAL simulated=0 backend=C" : "PREVIEW simulated=1 backend=MOCK")
                +" windows_native_loaded=0 blackbox_persistence=0");
        if (realMode) nativeSession=new NativeRealSession(); // Load/verify C before JavaFX starts.
        try { Application.launch(LinuxPreviewApplication.class); }
        finally { if (nativeSession!=null) nativeSession.close(); }
    }
    static boolean realMode() { return realMode; }
    static DemoSession nativeSession() {
        if (nativeSession==null) throw LinuxNativeCodec.failure();
        return nativeSession;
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
        for (String resource : Arrays.asList("/fxml/MainDashboard.fxml", "/styles/hud.css", "/styles/mace.css")) {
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
