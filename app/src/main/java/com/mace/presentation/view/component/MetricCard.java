package com.mace.presentation.view.component;

import com.mace.presentation.viewmodel.MetricDisplay;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.VBox;

import java.util.Objects;

/** Tarjeta que muestra el valor V2 o el motivo exacto por el que no está disponible. */
public final class MetricCard extends VBox implements AutoCloseable {

    private final Label title;
    private final Label value = new Label();
    private final Label caption = new Label();
    private final Label explanation = new Label();
    private final Tooltip detail = new Tooltip();
    private final UsageMeter meter;

    public MetricCard(String title, ObservableValue<MetricDisplay> reading) {
        this(title, reading, null);
    }

    public MetricCard(String title, ObservableValue<MetricDisplay> reading,
                      ObservableValue<String> captionText) {
        this(title, reading, captionText, null);
    }

    /**
     * @param meterReading porcentaje [0, 100] que se dibuja como barra bajo el valor, o {@code null}
     *                     sin barra. La fila de la barra siempre reserva su sitio, así que las
     *                     tarjetas con barra y sin ella miden lo mismo.
     */
    public MetricCard(String title, ObservableValue<MetricDisplay> reading,
                      ObservableValue<String> captionText, ObservableValue<MetricDisplay> meterReading) {
        Objects.requireNonNull(title, "title no puede ser null");
        Objects.requireNonNull(reading, "reading no puede ser null");
        getStyleClass().add("metric-card");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(6);
        setMinWidth(190);
        setPrefWidth(210);
        Chamfer.topRight(this, 14);

        this.title = new Label(title);
        this.title.getStyleClass().add("metric-card-title");
        value.getStyleClass().add("metric-card-value");
        value.setWrapText(true);
        value.setMinHeight(56); // Stable value region for one/two-line absence labels.
        value.textProperty().bind(Bindings.createStringBinding(
                () -> reading.getValue() == null || !reading.getValue().isValid() ? "N/D" : reading.getValue().text(), reading));
        meter = new UsageMeter(meterReading);
        getChildren().addAll(this.title, value, meter);
        if (captionText != null) {
            caption.getStyleClass().add("metric-card-caption");
            caption.setWrapText(true);
            caption.textProperty().bind(captionText);
            getChildren().add(caption);
        }
        explanation.getStyleClass().addAll("metric-card-caption", "metric-card-explanation");
        explanation.setWrapText(true);
        // Reserve space even when empty: changing state never adds/removes layout nodes.
        explanation.setMinHeight(92); explanation.setPrefHeight(92); explanation.setMaxHeight(92);
        explanation.textProperty().bind(Bindings.createStringBinding(
                () -> reading.getValue() == null ? "" : reading.getValue().message(), reading));
        detail.textProperty().bind(explanation.textProperty());
        Tooltip.install(this, detail);
        getChildren().add(explanation);
    }

    /** Icono junto al título; devuelve la misma tarjeta para encadenar la construcción. */
    public MetricCard withIcon(Node icon) {
        title.setGraphic(Objects.requireNonNull(icon, "icon no puede ser null"));
        title.setGraphicTextGap(8);
        return this;
    }

    @Override
    public void close() {
        value.textProperty().unbind();
        caption.textProperty().unbind();
        explanation.textProperty().unbind(); detail.textProperty().unbind(); Tooltip.uninstall(this, detail);
        meter.close();
    }
}
