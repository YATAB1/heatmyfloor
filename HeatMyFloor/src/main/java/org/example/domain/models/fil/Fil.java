package org.example.domain.models.fil;

import org.example.domain.models.grille.NoeudGrille;

import java.util.*;

/**
 * Représente un fil sur la membrane, formé d'une suite de noeuds.
 */
public final class Fil {
    private static final double MAX_DROIT_PIEDS = 10.0;
    private static final double POUCES_PAR_PIED = 12.0;

    private final Deque<NoeudGrille> chemin = new ArrayDeque<>();
    private double longueurTotalePouces = 0.0;

    public Fil(NoeudGrille origine) {
        chemin.add(origine);
    }

    public boolean etendre(NoeudGrille suivant) {
        NoeudGrille actuel = chemin.getLast();
        int dCol = Math.abs(suivant.getCol() - actuel.getCol());
        int dRow = Math.abs(suivant.getRow() - actuel.getRow());
        if (!((dCol == 1 && dRow == 0) || (dCol == 0 && dRow == 1))) return false;

        double distance = Math.abs(suivant.getXPouces() - actuel.getXPouces())
                + Math.abs(suivant.getYPouces() - actuel.getYPouces());

        if (distance > MAX_DROIT_PIEDS * POUCES_PAR_PIED) return false;

        longueurTotalePouces += distance;
        chemin.addLast(suivant);
        return true;
    }

    public List<NoeudGrille> getChemin() {
        return java.util.Collections.unmodifiableList(new java.util.ArrayList<>(chemin));
    }

    public double getLongueurTotalePouces() { return longueurTotalePouces; }
}
