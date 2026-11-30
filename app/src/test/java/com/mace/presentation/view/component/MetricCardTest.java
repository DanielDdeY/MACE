package com.mace.presentation.view.component;

import atlantafx.base.theme.PrimerLight;
import com.mace.domain.model.MetricReading;
import com.mace.domain.model.MetricState;
import com.mace.domain.model.SensorProvider;
import com.mace.presentation.viewmodel.MetricDisplay;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MetricCardTest {

    private static final PseudoClass UNAVAILABLE = PseudoClass.getPseudoClass("unavailable");

    @Test
    void laBarraMuestraElPorcentajeYNuncaUnCeroInventado() throws Exception {
        onFxThread(() -> {
            var usage = new ReadOnlyObjectWrapper<>(MetricDisplay.decimal(MetricReading.valid(41.2), "%", 1));
            try (var withMeter = new MetricCard("Uso", usage, null, usage);
                 var withoutMeter = new MetricCard("Temperatura", usage)) {
                var root = new HBox(withMeter, withoutMeter);
                var scene = new Scene(root, 500, 400);
                scene.getStylesheets().add(getClass().getResource("/styles/mace.css").toExternalForm());
                root.applyCss();
                root.layout();
                ProgressBar meter = (ProgressBar) withMeter.getChildren().get(2);
                assertEquals(0.412, meter.getProgress(), 1e-9);
                assertFalse(meter.getPseudoClassStates().contains(UNAVAILABLE));
                assertFalse(withoutMeter.getChildren().get(2).isVisible());
                assertEquals(withMeter.prefHeight(210), withoutMeter.prefHeight(210), 0.1,
                        "Con o sin barra, las tarjetas deben medir lo mismo");

                usage.set(MetricDisplay.decimal(MetricReading.unavailable(MetricState.READ_FAILED), "%", 1));
                assertEquals(0.0, meter.getProgress());
                assertTrue(meter.getPseudoClassStates().contains(UNAVAILABLE));
            }
        });
    }

    @Test
    void elProveedorSeNombraEnLenguajeLlano() {
        assertEquals("AMD, sensores de LibreHardwareMonitor",
                GpuCard.providerText("AMD", SensorProvider.LHM.label()));
        assertEquals("Intel, sin proveedor de sensores", GpuCard.providerText("Intel", SensorProvider.NONE.label()));
    }

    private interface FxCheck { void run() throws Exception; }

    private static void onFxThread(FxCheck check) throws Exception {
        try { Platform.startup(() -> { }); } catch (IllegalStateException alreadyRunning) { }
        var done = new CompletableFuture<Void>();
        Platform.runLater(() -> {
            try {
                Platform.setImplicitExit(false);
                javafx.application.Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
                check.run();
                done.complete(null);
            } catch (Throwable error) {
                done.completeExceptionally(error);
            }
        });
        done.get(15, TimeUnit.SECONDS);
    }
}
