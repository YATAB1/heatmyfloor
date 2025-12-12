package org.example.domain.models.fil;

import org.example.domain.models.grille.NoeudGrille;

public final class SegmentFil {

    private final NoeudGrille depart;
    private final NoeudGrille arrivee;

    public SegmentFil(NoeudGrille depart, NoeudGrille arrivee) {
        this.depart = depart;
        this.arrivee = arrivee;
    }

    public NoeudGrille getDepart() {
        return depart;
    }

    public NoeudGrille getArrivee() {
        return arrivee;
    }

    // alias pratique pour l’UI
    public NoeudGrille getFin() {
        return arrivee;
    }

    /** Longueur du segment en pouces (Manhattan) */
    public double longueurPouces() {
        double dx = Math.abs(arrivee.getXPouces() - depart.getXPouces());
        double dy = Math.abs(arrivee.getYPouces() - depart.getYPouces());
        return dx + dy;
    }

}
