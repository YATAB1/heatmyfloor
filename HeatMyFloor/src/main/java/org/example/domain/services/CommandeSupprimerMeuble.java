package org.example.domain.services;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.vue.IVueMeuble;

import java.util.List;

/**
 * Commande représentant la suppression d'un meuble.
 * - annuler() : recrée le meuble supprimé
 * - refaire() : le supprime à nouveau
 */
public class CommandeSupprimerMeuble implements Commande {

    private final ControleurHeatMyFloor controleur;
    private final String type;
    private final double x;
    private final double y;
    private final double largeur;
    private final double longueur;

    // Référence après recréation
    private IVueMeuble reference;

    public CommandeSupprimerMeuble(ControleurHeatMyFloor controleur, IVueMeuble meubleSupprime) {
        this.controleur = controleur;
        this.type = meubleSupprime.getType();
        this.x = meubleSupprime.getX();
        this.y = meubleSupprime.getY();
        this.largeur = meubleSupprime.getLargeur();
        this.longueur = meubleSupprime.getLongueur();
    }

    @Override
    public void annuler() {
        // Recréer le meuble
        controleur.ajouterMeubleCentre(type);
        List<IVueMeuble> meubles = controleur.listerMeubles();
        if (meubles.isEmpty()) return;

        IVueMeuble nouveau = meubles.get(meubles.size() - 1);
        int index = meubles.indexOf(nouveau);

        controleur.deplacerMeuble(index, x, y);
        controleur.redimensionnerMeuble(index, largeur, longueur);

        reference = nouveau;
    }

    @Override
    public void refaire() {
        if (reference == null) {
            // essayer de retrouver le meuble équivalent (même type et coords)
            List<IVueMeuble> meubles = controleur.listerMeubles();
            for (IVueMeuble m : meubles) {
                if (m.getType().equals(type)
                        && m.getX() == x && m.getY() == y
                        && m.getLargeur() == largeur && m.getLongueur() == longueur) {
                    reference = m;
                    break;
                }
            }
        }

        if (reference != null) {
            List<IVueMeuble> meubles = controleur.listerMeubles();
            int index = meubles.indexOf(reference);
            if (index >= 0) {
                controleur.supprimerMeuble(index);
                reference = null;
            }
        }
    }
}
