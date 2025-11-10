package org.example.domain.models.fil;

import org.example.domain.models.grille.NoeudGrille;

/**
 * Segment reliant deux noeuds de la grille.
 */
public final class SegmentFil {
    private final NoeudGrille depart;
    private final NoeudGrille arrivee;

    public SegmentFil(NoeudGrille depart, NoeudGrille arrivee) {
        this.depart = depart;
        this.arrivee = arrivee;
    }

    public double longueurPouces() {
        double dx = Math.abs(arrivee.getXPouces() - depart.getXPouces());
        double dy = Math.abs(arrivee.getYPouces() - depart.getYPouces());
        return dx + dy;
    }

    public NoeudGrille getDepart() { return depart; }
    public NoeudGrille getArrivee() { return arrivee; }
}
