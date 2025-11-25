package org.example.domain.services;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.vue.IVueMeuble;

import java.util.List;

/**
 * Commande représentant l'ajout d'un meuble.
 * - annuler() : supprime ce meuble
 * - refaire() : le recrée aux mêmes coordonnées et dimensions
 */
public class CommandeAjouterMeuble implements Commande {

    private final ControleurHeatMyFloor controleur;
    private final String type;
    private final double x;
    private final double y;
    private final double largeur;
    private final double longueur;

    // Référence vers la vue du meuble (si encore présente)
    private IVueMeuble reference;

    public CommandeAjouterMeuble(ControleurHeatMyFloor controleur, IVueMeuble meubleCree) {
        this.controleur = controleur;
        this.reference = meubleCree;

        this.type = meubleCree.getType();
        this.x = meubleCree.getX();
        this.y = meubleCree.getY();
        this.largeur = meubleCree.getLargeur();
        this.longueur = meubleCree.getLongueur();
    }

    @Override
    public void annuler() {
        // On supprime le meuble correspondant (si encore présent)
        List<IVueMeuble> meubles = controleur.listerMeubles();
        int index = meubles.indexOf(reference);
        if (index >= 0) {
            controleur.supprimerMeuble(index);
            reference = null;
        }
    }

    @Override
    public void refaire() {
        // On recrée le meuble au centre, puis on le repositionne + redimensionne
        controleur.ajouterMeubleCentre(type);
        List<IVueMeuble> meubles = controleur.listerMeubles();
        if (meubles.isEmpty()) return;

        IVueMeuble nouveau = meubles.get(meubles.size() - 1);
        int index = meubles.indexOf(nouveau);

        // le ramener là où il était
        controleur.deplacerMeuble(index, x, y);
        controleur.redimensionnerMeuble(index, largeur, longueur);

        reference = nouveau;
    }
}
