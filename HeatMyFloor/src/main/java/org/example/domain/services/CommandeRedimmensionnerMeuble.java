package org.example.domain.services;

import org.example.domain.controleur.ControleurHeatMyFloor;

/**
 * Commande pour redimensionner un meuble (Undo / Redo).
 */
public class CommandeRedimmensionnerMeuble implements Commande {

    private final ControleurHeatMyFloor controleur;
    private final int index;
    private final double ancienneLargeur;
    private final double ancienneLongueur;
    private final double nouvelleLargeur;
    private final double nouvelleLongueur;

    public CommandeRedimmensionnerMeuble(ControleurHeatMyFloor controleur,
                                         int index,
                                         double ancienneLargeur, double ancienneLongueur,
                                         double nouvelleLargeur, double nouvelleLongueur) {
        this.controleur = controleur;
        this.index = index;
        this.ancienneLargeur = ancienneLargeur;
        this.ancienneLongueur = ancienneLongueur;
        this.nouvelleLargeur = nouvelleLargeur;
        this.nouvelleLongueur = nouvelleLongueur;
    }

    @Override
    public void annuler() {
        controleur.redimensionnerMeuble(index, ancienneLargeur, ancienneLongueur);
    }

    @Override
    public void refaire() {
        controleur.redimensionnerMeuble(index, nouvelleLargeur, nouvelleLongueur);
    }
}
