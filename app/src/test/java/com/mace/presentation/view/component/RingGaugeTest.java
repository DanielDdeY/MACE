package com.mace.presentation.view.component;

import com.mace.domain.model.MetricReading;
import com.mace.domain.model.MetricState;
import com.mace.presentation.viewmodel.MetricDisplay;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.css.PseudoClass;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.Path;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RingGaugeTest {

    private static final PseudoClass UNAVAILABLE = PseudoClass.getPseudoClass("unavailable");

    @Test
    void elAnilloSigueLaLecturaYNuncaDibujaUnCeroInventado() throws Exception {
        onFxThread(() -> {
            var temperature = new ReadOnlyObjectWrapper<>(MetricDisplay.decimal(MetricReading.valid(52.9), "°C", 1));
            try (var gauge = new RingGauge(temperature, 100, 50, RingGauge::temperatureLevel)) {
                assertEquals(0.529, gauge.fraction(), 1e-9);
                assertEquals("52.9", gauge.numberText());
                assertFalse(gauge.getStyleClass().contains("ring-warning"));

                temperature.set(MetricDisplay.decimal(MetricReading.valid(89.2), "°C", 1));
                assertTrue(gauge.getStyleClass().contains("ring-critical"));

                temperature.set(MetricDisplay.decimal(MetricReading.unavailable(MetricState.PAWNIO_MISSING), "°C", 1));
                assertEquals(0.0, gauge.fraction());
                assertEquals("N/D", gauge.numberText());
                assertFalse(gauge.getStyleClass().contains("ring-critical"));
                assertTrue(gauge.getPseudoClassStates().contains(UNAVAILABLE));
            }
        });
    }

    @Test
    void losNivelesUsanLosUmbralesDeLasAlertas() {
        assertNull(RingGauge.temperatureLevel(75.0), "75 °C aún no es advertencia: el dominio usa «mayor que»");
        assertEquals("ring-warning", RingGauge.temperatureLevel(75.1));
        assertEquals("ring-warning", RingGauge.temperatureLevel(85.0));
        assertEquals("ring-critical", RingGauge.temperatureLevel(85.1));
    }

    @Test
    void elCorteDeEsquinaMideLoMismoEnCualquierPanel() {
        Path wide = Chamfer.path(800, 120, 16, false);
        LineTo toCorner = (LineTo) wide.getElements().get(1);
        LineTo downCut = (LineTo) wide.getElements().get(2);
        assertEquals(784, toCorner.getX());
        assertEquals(16, downCut.getY(), "45°: el corte baja lo mismo que avanza");
        Path tiny = Chamfer.path(20, 10, 16, true);
        assertEquals(15, ((LineTo) tiny.getElements().get(1)).getX(), "el corte no supera la mitad del lado menor");
    }

    private interface FxCheck { void run() throws Exception; }

    private static void onFxThread(FxCheck check) throws Exception {
        try { Platform.startup(() -> { }); } catch (IllegalStateException alreadyRunning) { }
        var done = new CompletableFuture<Void>();
        Platform.runLater(() -> {
            try {
                Platform.setImplicitExit(false);
                check.run();
                done.complete(null);
            } catch (Throwable error) {
                done.completeExceptionally(error);
            }
        });
        done.get(15, TimeUnit.SECONDS);
    }
}
