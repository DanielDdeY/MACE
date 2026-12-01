package com.mace.presentation.view.component;

import com.mace.domain.service.ThermalAlertEvaluator;
import com.mace.presentation.view.MotionPreference;
import com.mace.presentation.viewmodel.MetricDisplay;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.util.Duration;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.DoubleFunction;
import java.util.regex.Pattern;

/**
 * Indicador circular de tres cuartos de vuelta para una lectura entre 0 y {@code max}. Una lectura
 * no válida deja el anillo vacío y muestra «N/D»: nunca se dibuja un cero como si fuera un dato.
 */
public final class RingGauge extends StackPane implements AutoCloseable {

    /** Empieza abajo a la izquierda y recorre 270° en sentido horario. */
    private static final double START_ANGLE = 225;
    private static final double SWEEP = 270;
    private static final List<String> LEVELS = List.of("ring-warning", "ring-critical");
    private static final PseudoClass UNAVAILABLE = PseudoClass.getPseudoClass("unavailable");
    private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");

    private final Arc value;
    private final Label number = new Label("N/D");
    private final Label unit = new Label();
    private final ObservableValue<MetricDisplay> reading;
    private final ChangeListener<MetricDisplay> listener;
    private final double max;
    private final DoubleFunction<String> level;
    private Timeline animation;
    private double fraction;
    /** Valor que muestra el número mientras cuenta hasta la lectura nueva. */
    private final DoubleProperty shown = new SimpleDoubleProperty();
    private boolean counting;
    private boolean shownValid;
    private int decimals;

    /**
     * @param level clase de estilo para un valor válido ({@code ring-warning}, {@code ring-critical})
     *              o {@code null}; p. ej. {@link #temperatureLevel(double)}
     */
    public RingGauge(ObservableValue<MetricDisplay> reading, double max, double radius,
                     DoubleFunction<String> level) {
        this.reading = Objects.requireNonNull(reading, "reading no puede ser null");
        if (!(max > 0)) throw new IllegalArgumentException("max debe ser positivo");
        this.max = max;
        this.level = level;
        getStyleClass().add("ring-gauge");
        double stroke = Math.max(6, Math.round(radius * 0.18));
        double size = 2 * (radius + stroke);
        Arc track = arc(size, radius, stroke, "ring-track");
        track.setLength(-SWEEP);
        value = arc(size, radius, stroke, "ring-value");
        // Un Pane no recoloca a sus hijos: los dos arcos comparten centro aunque el valor sea parcial.
        Pane dial = new Pane(track, value);
        dial.setMinSize(size, size);
        dial.setPrefSize(size, size);
        dial.setMaxSize(size, size);
        number.getStyleClass().add("ring-number");
        unit.getStyleClass().add("ring-unit");
        VBox center = new VBox(-2, number, unit);
        center.setAlignment(Pos.CENTER);
        center.setMouseTransparent(true);
        getChildren().addAll(dial, center);
        shown.addListener((obs, previous, next) -> {
            if (counting) number.setText(String.format(Locale.ROOT, "%." + decimals + "f", next.doubleValue()));
        });
        listener = (obs, previous, next) -> show(next, true);
        reading.addListener(listener);
        show(reading.getValue(), false);
    }

    /** Niveles de temperatura con los mismos umbrales que las alertas del dominio. */
    public static String temperatureLevel(double celsius) {
        if (celsius > ThermalAlertEvaluator.CRITICAL_THRESHOLD_CELSIUS) return "ring-critical";
        if (celsius > ThermalAlertEvaluator.WARNING_THRESHOLD_CELSIUS) return "ring-warning";
        return null;
    }

    /** Fracción del anillo [0, 1] que representa la lectura actual; 0 si no es válida. */
    double fraction() {
        return fraction;
    }

    String numberText() {
        return number.getText();
    }

    private static Arc arc(double size, double radius, double stroke, String styleClass) {
        Arc arc = new Arc(size / 2, size / 2, radius, radius, START_ANGLE, 0);
        arc.setType(ArcType.OPEN);
        arc.setFill(null);
        arc.setStrokeWidth(stroke);
        arc.setStrokeLineCap(StrokeLineCap.ROUND);
        arc.getStyleClass().add(styleClass);
        return arc;
    }

    private void show(MetricDisplay display, boolean animated) {
        if (animation != null) animation.stop();
        counting = false;
        getStyleClass().removeAll(LEVELS);
        boolean valid = display != null && display.isValid();
        boolean wasValid = shownValid;
        shownValid = valid;
        fraction = 0;
        String finalNumber = "N/D";
        if (valid) {
            double reading = display.value().getAsDouble();
            fraction = Math.clamp(reading / max, 0.0, 1.0);
            String text = display.text();
            int space = text.lastIndexOf(' ');
            finalNumber = space < 0 ? text : text.substring(0, space);
            unit.setText(space < 0 ? "" : text.substring(space + 1));
            String levelClass = level == null ? null : level.apply(reading);
            if (levelClass != null) getStyleClass().add(levelClass);
            int dot = finalNumber.indexOf('.');
            decimals = dot < 0 ? 0 : finalNumber.length() - dot - 1;
            // Solo se cuenta entre dos lecturas válidas: desde N/D no hay un valor anterior que mostrar.
            counting = animated && wasValid && MotionPreference.enabled() && NUMBER.matcher(finalNumber).matches();
            if (!counting) shown.set(reading);
        } else {
            unit.setText("");
        }
        pseudoClassStateChanged(UNAVAILABLE, !valid);
        if (!counting) number.setText(finalNumber);
        double target = -SWEEP * fraction;
        if (animated && MotionPreference.enabled()) {
            String settled = finalNumber;
            animation = new Timeline(new KeyFrame(Duration.millis(350),
                    new KeyValue(value.lengthProperty(), target, Interpolator.EASE_OUT),
                    new KeyValue(shown, valid ? display.value().getAsDouble() : shown.get(), Interpolator.EASE_OUT)));
            animation.setOnFinished(event -> {
                counting = false;
                number.setText(settled);
            });
            animation.play();
        } else {
            value.setLength(target);
        }
    }

    @Override
    public void close() {
        reading.removeListener(listener);
        if (animation != null) animation.stop();
    }
}
