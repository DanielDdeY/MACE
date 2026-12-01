package com.mace.linux.demo;

import atlantafx.base.theme.PrimerDark;
import com.mace.presentation.view.MainDashboardController;
import com.mace.presentation.viewmodel.MainDashboardViewModel;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

/** Linux composition; does not enter the Windows MaceApplication lifecycle. */
public final class LinuxPreviewApplication extends Application {
    private final AtomicBoolean closing = new AtomicBoolean();
    private DemoSession session;
    private MainDashboardViewModel model;
    private MainDashboardController controller;

    @Override public void start(Stage stage) throws Exception {
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        boolean real = LinuxDemoLauncher.realMode();
        boolean nativeMode=LinuxDemoLauncher.nativeMode();
        session = nativeMode ? LinuxDemoLauncher.nativeSession()
                : real ? new RealSession() : new PreviewSession(LinuxDemoLauncher.scenario(), LinuxDemoLauncher.seed());
        model = new MainDashboardViewModel(session.monitoring(), session.termination(), session.publisher(),
                nativeMode ? "Datos reales C Linux - CPU y RAM; sensores pendientes de parte 3"
                : real ? "Datos reales Linux - /proc, hwmon, NVML opcional"
                     : "PREVIEW Linux - DATOS SIMULADOS - " + LinuxDemoLauncher.scenario().name(),
                "sin persistencia en la demo Linux");
        Path history = Path.of(System.getProperty("user.home"), ".mace", "linux-demo", "preview-history");
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainDashboard.fxml"));
        loader.setControllerFactory(type -> {
            if (type != MainDashboardController.class) {
                throw new IllegalStateException("Controlador inesperado en el FXML de la demo.");
            }
            controller = new MainDashboardController(model, history);
            return controller;
        });
        Parent dashboard = loader.load();
        if (real) {
            Label provider = (Label) loader.getNamespace().get("cpuProviderLabel");
            provider.textProperty().unbind();
            provider.setText(nativeMode ? "Proveedor: C Linux /proc (CPU y RAM)"
                    : "Proveedor: Linux /proc + hwmon + powercap (si esta disponible)");
            // Query-only processes: no misleading Windows responsiveness or termination action.
            ((TableColumn<?, ?>) loader.getNamespace().get("procAccionColumn")).setVisible(false);
            ((TableColumn<?, ?>) loader.getNamespace().get("procResponseColumn")).setVisible(false);
        }
        Label banner = new Label(nativeMode
                ? "DATOS REALES C Linux: CPU y RAM. Temperatura, potencia y sensores GPU pendientes de parte 3. Procesos: Java, solo consulta."
                : real
                ? "DATOS REALES Linux. N/D = sin soporte, sensor o permisos. Procesos: solo consulta; caja negra sin persistencia."
                : "PREVIEW: CPU, RAM, GPU y procesos SIMULADOS. No son lecturas de este equipo.");
        banner.setWrapText(true);
        banner.setMaxWidth(Double.MAX_VALUE);
        banner.setStyle("-fx-background-color: #49351a; -fx-text-fill: #ffdf91; -fx-padding: 10 16; -fx-font-weight: bold;");
        BorderPane root = new BorderPane(dashboard);
        root.setTop(banner);
        stage.setScene(new Scene(root, 1100, 740));
        stage.setTitle(nativeMode ? "MACE Linux - C NATIVO CPU/RAM"
                : real ? "MACE Linux - DATOS REALES" : "MACE Linux - PREVIEW - DATOS SIMULADOS");
        stage.setMinWidth(900);
        stage.setMinHeight(640);
        Platform.setImplicitExit(false);
        stage.setOnCloseRequest(event -> {
            event.consume();
            closeAsync(true);
            stage.hide();
        });
        stage.show();
    }

    @Override public void stop() { closeAsync(false); }

    private void closeAsync(boolean exitAfterCleanup) {
        if (!closing.compareAndSet(false, true)) return;
        try { if (controller != null) controller.close(); }
        catch (RuntimeException failure) { System.err.println("MACE Linux: error al cerrar la vista."); }
        try { if (model != null) model.close(); }
        catch (RuntimeException failure) { System.err.println("MACE Linux: error al cancelar la suscripcion."); }
        Thread cleanup = new Thread(() -> {
            try { if (session != null) session.close(); }
            catch (RuntimeException failure) { System.err.println("MACE Linux: error al cerrar el monitor."); }
            finally {
                if (exitAfterCleanup) {
                    try { Platform.runLater(Platform::exit); }
                    catch (IllegalStateException stopped) { /* Toolkit already closed. */ }
                }
            }
        }, "mace-linux-preview-close");
        cleanup.setDaemon(false);
        cleanup.start();
    }
}
