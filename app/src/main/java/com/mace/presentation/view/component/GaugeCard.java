package com.mace.presentation.view.component;

import com.mace.presentation.viewmodel.MetricDisplay;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Objects;

/**
 * Tarjeta de Inicio: indicador circular a la izquierda; título, dato secundario, barra y motivo de
 * un N/D a la derecha. Como en {@link MetricCard}, ningún cambio de estado añade o quita nodos.
 */
public final class GaugeCard extends HBox implements AutoCloseable {

    private final RingGauge gauge;
    private final UsageMeter meter;
    private final Label caption = new Label();
    private final Label explanation = new Label();
    private final Tooltip detail = new Tooltip();

    /**
     * @param reading      lectura del anillo; su motivo de N/D (o su nota) se muestra a la derecha
     * @param meterReading porcentaje secundario como barra, o {@code null}
     */
    public GaugeCard(String title, Node icon, RingGauge gauge, ObservableValue<MetricDisplay> reading,
                     ObservableValue<String> captionText, ObservableValue<MetricDisplay> meterReading) {
        Objects.requireNonNull(title, "title no puede ser null");
        Objects.requireNonNull(reading, "reading no puede ser null");
        this.gauge = Objects.requireNonNull(gauge, "gauge no puede ser null");
        getStyleClass().addAll("metric-card", "gauge-card");
        setSpacing(16);
        setAlignment(Pos.CENTER_LEFT);
        setMinWidth(260);
        setPrefWidth(386);
        Chamfer.topRight(this, 16);

        StackPane dial = new StackPane(gauge);
        dial.getStyleClass().add("gauge-dial");
        Label name = new Label(title, icon);
        name.getStyleClass().add("metric-card-title");
        name.setGraphicTextGap(8);
        meter = new UsageMeter(meterReading);
        caption.getStyleClass().add("gauge-caption");
        caption.setWrapText(true);
        if (captionText != null) caption.textProperty().bind(captionText);
        explanation.getStyleClass().addAll("metric-card-caption", "metric-card-explanation");
        explanation.setWrapText(true);
        // Cuatro líneas: cabe el motivo más largo con el ancho de esta columna.
        explanation.setMinHeight(64); explanation.setPrefHeight(64); explanation.setMaxHeight(64);
        explanation.textProperty().bind(Bindings.createStringBinding(
                () -> reading.getValue() == null ? "" : reading.getValue().message(), reading));
        detail.textProperty().bind(explanation.textProperty());
        Tooltip.install(this, detail);
        VBox info = new VBox(6, name, caption, meter, explanation);
        info.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(info, Priority.ALWAYS);
        getChildren().addAll(dial, info);
    }

    @Override
    public void close() {
        gauge.close();
        meter.close();
        caption.textProperty().unbind();
        explanation.textProperty().unbind();
        detail.textProperty().unbind();
        Tooltip.uninstall(this, detail);
    }
}
