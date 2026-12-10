package com.mace.presentation.view.component;

import com.mace.presentation.viewmodel.MetricDisplay;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.scene.control.ProgressBar;

/**
 * Barra de un porcentaje [0, 100]. Una lectura no válida la deja vacía y atenuada: nunca se
 * presenta como un 0 % medido. Sin lectura, la barra queda invisible pero conserva su sitio.
 */
final class UsageMeter extends ProgressBar implements AutoCloseable {

    private static final PseudoClass UNAVAILABLE = PseudoClass.getPseudoClass("unavailable");

    private final ObservableValue<MetricDisplay> reading;
    private final ChangeListener<MetricDisplay> listener;

    UsageMeter(ObservableValue<MetricDisplay> reading) {
        super(0);
        getStyleClass().add("metric-meter");
        setMaxWidth(Double.MAX_VALUE);
        this.reading = reading;
        if (reading == null) {
            setVisible(false);
            listener = null;
        } else {
            listener = (obs, previous, next) -> show(next);
            reading.addListener(listener);
            show(reading.getValue());
        }
    }

    private void show(MetricDisplay display) {
        boolean valid = display != null && display.isValid();
        setProgress(valid ? Math.clamp(display.value().getAsDouble() / 100.0, 0.0, 1.0) : 0.0);
        pseudoClassStateChanged(UNAVAILABLE, !valid);
    }

    @Override
    public void close() {
        if (reading != null) reading.removeListener(listener);
    }
}
