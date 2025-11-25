package org.example.domain.services;

import org.example.domain.controleur.ControleurHeatMyFloor;

/**
 * Commande pour déplacer un meuble (Undo / Redo).
 */
public class CommandeDeplacerMeuble implements Commande {

    private final ControleurHeatMyFloor controleur;
    private final int index;
    private final double ancienX;
    private final double ancienY;
    private final double nouveauX;
    private final double nouveauY;

    public CommandeDeplacerMeuble(ControleurHeatMyFloor controleur,
                                  int index,
                                  double ancienX, double ancienY,
                                  double nouveauX, double nouveauY) {
        this.controleur = controleur;
        this.index = index;
        this.ancienX = ancienX;
        this.ancienY = ancienY;
        this.nouveauX = nouveauX;
        this.nouveauY = nouveauY;
    }

    @Override
    public void annuler() {
        controleur.deplacerMeuble(index, ancienX, ancienY);
    }

    @Override
    public void refaire() {
        controleur.deplacerMeuble(index, nouveauX, nouveauY);
    }
}
