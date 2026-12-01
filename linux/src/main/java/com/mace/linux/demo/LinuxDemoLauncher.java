package com.mace.linux.demo;

import com.mace.infrastructure.mock.MockScenario;
import com.mace.infrastructure.nativebridge.NativeLoadProfile;
import javafx.application.Application;

import java.util.Arrays;
import java.util.Locale;

/** Classpath launcher. Step 1 deliberately supports Preview only. */
public final class LinuxDemoLauncher {
    private LinuxDemoLauncher() { }

    public static void main(String[] args) {
        boolean check = args.length == 1 && "--check-preview".equals(args[0]);
        if (!check && !(args.length == 1 && "--preview".equals(args[0]))) {
            throw new IllegalArgumentException("Usa --preview o --check-preview. Sensores reales: Paso 2 pendiente.");
        }
        // Validate before the toolkit starts; unknown scenarios must not silently fall back.
        scenario();
        seed();
        if (check) {
            checkPreview();
            return;
        }
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).equals("linux")) {
            throw new IllegalStateException("La ventana de esta demo es solo para Linux; --check-preview es portable.");
        }
        System.out.println("MACE_LINUX mode=PREVIEW simulated=1 windows_native_loaded=0 blackbox_persistence=0");
        Application.launch(LinuxPreviewApplication.class);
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
