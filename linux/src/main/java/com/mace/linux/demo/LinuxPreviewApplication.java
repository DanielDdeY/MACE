package com.mace.linux.demo;

import atlantafx.base.theme.PrimerDark;
import com.mace.domain.model.DeviceIdentity;
import com.mace.presentation.view.MainDashboardController;
import com.mace.presentation.viewmodel.MainDashboardViewModel;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.image.Image;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Ventana de MACE en Linux: la misma interfaz MACE Neon que en Windows (FXML, estilos, iconos,
 * identidad del equipo y animación de entrada), sin pasar por el ciclo de MaceApplication.
 * En modo real todo sale de los sensores; Preview es explícito y lleva un aviso permanente.
 */
public final class LinuxPreviewApplication extends Application {
    /** Mismo formato «título · detalle» que usa la fuente de datos en Windows. */
    private static final String REAL_SOURCE = "Datos reales · Linux: /proc, hwmon, RAPL y NVML";
    private static final String LINUX_SENSORS = "Linux: /proc, hwmon, RAPL y NVML";

    private final AtomicBoolean closing = new AtomicBoolean();
    private DemoSession session;
    private MainDashboardViewModel model;
    private MainDashboardController controller;

    @Override public void start(Stage stage) throws Exception {
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        boolean real = LinuxDemoLauncher.realMode();
        session = real ? LinuxDemoLauncher.nativeSession() : new PreviewSession(LinuxDemoLauncher.scenario(), LinuxDemoLauncher.seed());
        model = new MainDashboardViewModel(session.monitoring(), session.termination(), session.publisher(),
                real ? REAL_SOURCE : "Datos simulados · " + LinuxDemoLauncher.scenario().name(),
                "En Linux la caja negra no guarda historial en disco.");
        // Preview nunca muestra el equipo real junto a datos simulados.
        DeviceIdentity identity = real ? LinuxDeviceIdentity.read()
                : new DeviceIdentity("", "Equipo simulado", "", System.getProperty("os.name", "Linux"));
        Path history = Path.of(System.getProperty("user.home"), ".mace", "linux", "blackbox");
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainDashboard.fxml"));
        loader.setControllerFactory(type -> {
            if (type != MainDashboardController.class) {
                throw new IllegalStateException("Controlador inesperado en el FXML de MACE.");
            }
            // Sin botón de PawnIO: es un controlador de Windows.
            controller = new MainDashboardController(model, history, Optional.empty(), identity);
            return controller;
        });
        // La raíz del FXML tiene que ser la raíz de la escena: mace.css define sus colores en .root
        // y el tema claro se aplica sobre ese mismo nodo. Envolverla deja la interfaz sin colores.
        BorderPane dashboard = loader.load();
        if (real) {
            adaptToLinux(loader);
        } else {
            // El FXML no usa la zona superior: ahí va el aviso permanente de datos simulados.
            Label banner = new Label("Vista previa: CPU, RAM, GPU y procesos SIMULADOS. No son lecturas de este equipo.");
            banner.setWrapText(true);
            banner.setMaxWidth(Double.MAX_VALUE);
            banner.setStyle("-fx-background-color: #49351a; -fx-text-fill: #ffdf91; -fx-padding: 10 16; -fx-font-weight: bold;");
            dashboard.setTop(banner);
        }
        stage.setScene(new Scene(dashboard, 1100, 700));
        stage.setTitle(real ? "MACE" : "MACE - vista previa con datos simulados");
        for (int size : new int[] {16, 32, 48, 64, 128, 256}) {
            var icon = getClass().getResource("/images/mace-icon-" + size + ".png");
            if (icon != null) stage.getIcons().add(new Image(icon.toExternalForm()));
        }
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        Platform.setImplicitExit(false);
        stage.setOnCloseRequest(event -> {
            event.consume();
            closeAsync(true);
            stage.hide();
        });
        stage.show();
        if (controller != null) controller.playEntrance();
    }

    /**
     * Textos que en Windows describen otra cosa. Los procesos son de solo consulta en Linux: sin
     * columnas de respuesta de ventana ni botón para finalizar.
     */
    private static void adaptToLinux(FXMLLoader loader) {
        var names = loader.getNamespace();
        Label provider = (Label) names.get("cpuProviderLabel");
        provider.textProperty().unbind();
        provider.setText("Proveedor: " + LINUX_SENSORS);
        Label heroSensors = (Label) names.get("heroSensorsLabel");
        heroSensors.textProperty().unbind();
        heroSensors.setText(LINUX_SENSORS);
        Label processes = (Label) names.get("processesSubtitle");
        if (processes != null) {
            processes.setText("Busca un programa y revisa cuánta memoria usa. En Linux la lista es solo de consulta.");
        }
        ((TableColumn<?, ?>) names.get("procMemoriaColumn")).setText("Memoria residente");
        ((TableColumn<?, ?>) names.get("procAccionColumn")).setVisible(false);
        ((TableColumn<?, ?>) names.get("procResponseColumn")).setVisible(false);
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
        }, "mace-linux-close");
        cleanup.setDaemon(false);
        cleanup.start();
    }
}
