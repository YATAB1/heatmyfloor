package org.example.domain.services;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.piece.Point;

import java.util.ArrayList;
import java.util.List;

/**
 * Commande pour modifier tous les sommets d'une pièce irrégulière (Undo / Redo).
 */
public class CommandeModifierSommets implements Commande {

    private final ControleurHeatMyFloor controleur;
    private final List<Point> anciensSommets;
    private final List<Point> nouveauxSommets;

    public CommandeModifierSommets(ControleurHeatMyFloor controleur,
                                   List<Point> anciensSommets,
                                   List<Point> nouveauxSommets) {
        this.controleur = controleur;
        // Créer des copies pour éviter les modifications externes
        this.anciensSommets = new ArrayList<>();
        for (Point p : anciensSommets) {
            this.anciensSommets.add(new Point(p));
        }
        this.nouveauxSommets = new ArrayList<>();
        for (Point p : nouveauxSommets) {
            this.nouveauxSommets.add(new Point(p));
        }
    }

    @Override
    public void annuler() {
        controleur.modifierSommetsPiece(anciensSommets);
    }

    @Override
    public void refaire() {
        controleur.modifierSommetsPiece(nouveauxSommets);
    }
}
