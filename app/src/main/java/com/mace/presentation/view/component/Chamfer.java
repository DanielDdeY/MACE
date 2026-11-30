package com.mace.presentation.view.component;

import javafx.scene.layout.Region;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;

/**
 * Esquinas cortadas a 45° de los paneles (estilo «NEON SIGNAL» de Yair). Se recalcula con el
 * tamaño del panel, así que el corte mide siempre lo mismo; con {@code -fx-shape} relativo se
 * deformaba en los paneles anchos. El fondo, el borde y la sombra siguen el contorno.
 */
public final class Chamfer {

    private Chamfer() {
    }

    /** Corta solo la esquina superior derecha. */
    public static void topRight(Region region, double cut) {
        install(region, cut, false);
    }

    /** Corta la esquina superior derecha y la inferior izquierda. */
    public static void opposite(Region region, double cut) {
        install(region, cut, true);
    }

    private static void install(Region region, double cut, boolean bottomLeft) {
        region.setScaleShape(false);
        region.setCenterShape(false);
        Runnable update = () -> region.setShape(path(region.getWidth(), region.getHeight(), cut, bottomLeft));
        region.widthProperty().addListener((obs, previous, next) -> update.run());
        region.heightProperty().addListener((obs, previous, next) -> update.run());
        update.run();
    }

    static Path path(double width, double height, double cut, boolean bottomLeft) {
        double c = Math.max(0, Math.min(cut, Math.min(width, height) / 2));
        Path path = new Path(new MoveTo(0, 0), new LineTo(width - c, 0), new LineTo(width, c),
                new LineTo(width, height));
        if (bottomLeft) {
            path.getElements().addAll(new LineTo(c, height), new LineTo(0, height - c));
        } else {
            path.getElements().add(new LineTo(0, height));
        }
        path.getElements().add(new ClosePath());
        return path;
    }
}
