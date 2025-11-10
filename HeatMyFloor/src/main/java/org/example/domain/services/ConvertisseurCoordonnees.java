package org.example.domain.services;

import java.awt.Point;
import java.awt.geom.Point2D;

public final class ConvertisseurCoordonnees {
    private ConvertisseurCoordonnees() {}

    /** 1 pouce = 20 pixels à zoom = 1. Ajuste si besoin. */
    public static final double PIXELS_PAR_POUCE = 20.0;

    public static Point mondeVersEcran(double xPouces, double yPouces, Point2D originePixels, double zoom) {
        int x = (int) Math.round(originePixels.getX() + xPouces * PIXELS_PAR_POUCE * zoom);
        int y = (int) Math.round(originePixels.getY() + yPouces * PIXELS_PAR_POUCE * zoom);
        return new Point(x, y);
    }

    public static Point2D ecranVersMonde(Point pEcran, Point2D originePixels, double zoom) {
        double xPouces = (pEcran.x - originePixels.getX()) / (PIXELS_PAR_POUCE * Math.max(zoom, 1e-6));
        double yPouces = (pEcran.y - originePixels.getY()) / (PIXELS_PAR_POUCE * Math.max(zoom, 1e-6));
        return new Point2D.Double(xPouces, yPouces);
    }
}
