package org.example.domain.models.grille;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Gère la génération des intersections (noeuds) de la membrane.
 */
public final class Membrane {
    private final double pasIntersectionsPouces;
    private final double origineTranslationX;
    private final double origineTranslationY;

    public Membrane(double pasIntersectionsPouces,
                    double origineTranslationX,
                    double origineTranslationY) {
        if (pasIntersectionsPouces <= 0)
            throw new IllegalArgumentException("Le pas doit être > 0");
        this.pasIntersectionsPouces = pasIntersectionsPouces;
        this.origineTranslationX = origineTranslationX;
        this.origineTranslationY = origineTranslationY;
    }

    public double getPasIntersectionsPouces() { return pasIntersectionsPouces; }

    public List<NoeudGrille> genererNoeuds(double longueurXPouces, double largeurYPouces) {
        if (longueurXPouces <= 0 || largeurYPouces <= 0) return Collections.emptyList();

        int nbCols = (int) Math.floor(longueurXPouces / pasIntersectionsPouces) + 1;
        int nbRows = (int) Math.floor(largeurYPouces / pasIntersectionsPouces) + 1;

        List<NoeudGrille> noeuds = new ArrayList<>();
        for (int r = 0; r < nbRows; r++) {
            for (int c = 0; c < nbCols; c++) {
                double x = c * pasIntersectionsPouces + origineTranslationX;
                double y = r * pasIntersectionsPouces + origineTranslationY;
                noeuds.add(new NoeudGrille(c, r, x, y));
            }
        }
        return noeuds;
    }

}
