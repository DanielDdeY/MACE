package com.mace.presentation.viewmodel;

import com.mace.domain.model.AlertLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Resumen de salud para la cabecera de Inicio. Solo resume las alertas que ya evaluó el
 * dominio; no añade umbrales propios ni decide acciones.
 */
public record HealthSummary(Level level, String headline, String detail) {

    public enum Level { WAITING, OK, WARNING, CRITICAL }

    public HealthSummary {
        Objects.requireNonNull(level, "level no puede ser null");
        Objects.requireNonNull(headline, "headline no puede ser null");
        Objects.requireNonNull(detail, "detail no puede ser null");
    }

    /**
     * @param alerts       alertas activas del último sondeo
     * @param receivedData {@code false} hasta que llega el primer sondeo
     */
    public static HealthSummary from(List<AlertItemViewModel> alerts, boolean receivedData) {
        Objects.requireNonNull(alerts, "alerts no puede ser null");
        if (!receivedData) {
            return new HealthSummary(Level.WAITING, "Revisando el equipo", "Esperando la primera lectura.");
        }
        if (alerts.isEmpty()) {
            return new HealthSummary(Level.OK, "Todo en orden", "Sin alertas activas.");
        }
        String count = alerts.size() == 1 ? "1 alerta activa" : alerts.size() + " alertas activas";
        boolean critical = alerts.stream()
                .anyMatch(alert -> alert.thermalLevel().filter(AlertLevel.CRITICAL::equals).isPresent());
        if (critical) {
            return new HealthSummary(Level.CRITICAL, "Temperatura crítica", count + ". Revisa las alertas.");
        }
        return new HealthSummary(Level.WARNING, count, describe(alerts));
    }

    private static String describe(List<AlertItemViewModel> alerts) {
        List<String> kinds = new ArrayList<>();
        for (AlertItemViewModel.Kind kind : AlertItemViewModel.Kind.values()) {
            if (alerts.stream().noneMatch(alert -> alert.kind() == kind)) continue;
            kinds.add(switch (kind) {
                case THERMAL -> "temperatura alta";
                case MEMORY_LEAK -> "posible fuga de memoria";
                case HUNG_PROCESS -> "ventana sin respuesta";
            });
        }
        String joined = kinds.size() == 1 ? kinds.getFirst()
                : String.join(", ", kinds.subList(0, kinds.size() - 1)) + " y " + kinds.getLast();
        return Character.toUpperCase(joined.charAt(0)) + joined.substring(1) + ".";
    }
}
