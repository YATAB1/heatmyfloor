package org.example.domain.services;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.piece.Point;

/**
 * Commande pour modifier un sommet d'une pièce irrégulière (Undo / Redo).
 */
public class CommandeModifierSommet implements Commande {

    private final ControleurHeatMyFloor controleur;
    private final int index;
    private final Point ancienPoint;
    private final Point nouveauPoint;

    public CommandeModifierSommet(ControleurHeatMyFloor controleur,
                                  int index,
                                  Point ancienPoint,
                                  Point nouveauPoint) {
        this.controleur = controleur;
        this.index = index;
        this.ancienPoint = new Point(ancienPoint);
        this.nouveauPoint = new Point(nouveauPoint);
    }

    @Override
    public void annuler() {
        controleur.modifierSommetPiece(index, ancienPoint);
    }

    @Override
    public void refaire() {
        controleur.modifierSommetPiece(index, nouveauPoint);
    }
}
