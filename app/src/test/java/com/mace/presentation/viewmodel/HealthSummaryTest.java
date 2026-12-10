package com.mace.presentation.viewmodel;

import com.mace.domain.model.AlertLevel;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthSummaryTest {

    @Test
    void antesDelPrimerSondeoEspera() {
        assertEquals(HealthSummary.Level.WAITING, HealthSummary.from(List.of(), false).level());
    }

    @Test
    void sinAlertasTodoEnOrden() {
        HealthSummary summary = HealthSummary.from(List.of(), true);
        assertEquals(HealthSummary.Level.OK, summary.level());
        assertEquals("Todo en orden", summary.headline());
    }

    @Test
    void resumeLosTiposDeAvisoSinRepetirlos() {
        HealthSummary summary = HealthSummary.from(List.of(thermal(AlertLevel.WARNING), thermal(AlertLevel.WARNING),
                alert(AlertItemViewModel.Kind.HUNG_PROCESS)), true);
        assertEquals(HealthSummary.Level.WARNING, summary.level());
        assertEquals("3 alertas activas", summary.headline());
        assertEquals("Temperatura alta y ventana sin respuesta.", summary.detail());
    }

    @Test
    void unaTemperaturaCriticaTienePrioridad() {
        HealthSummary summary = HealthSummary.from(List.of(alert(AlertItemViewModel.Kind.MEMORY_LEAK),
                thermal(AlertLevel.CRITICAL)), true);
        assertEquals(HealthSummary.Level.CRITICAL, summary.level());
        assertEquals("Temperatura crítica", summary.headline());
        assertEquals("2 alertas activas. Revisa las alertas.", summary.detail());
    }

    private static AlertItemViewModel thermal(AlertLevel level) {
        return new AlertItemViewModel(AlertItemViewModel.Kind.THERMAL, "CPU", "80.0 °C", Instant.EPOCH,
                Optional.of(level), Optional.empty(), Optional.empty());
    }

    private static AlertItemViewModel alert(AlertItemViewModel.Kind kind) {
        return new AlertItemViewModel(kind, "app.exe", "detalle", Instant.EPOCH,
                Optional.empty(), Optional.empty(), Optional.empty());
    }
}
