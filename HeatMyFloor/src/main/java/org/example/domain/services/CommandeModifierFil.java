package org.example.domain.services;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.grille.NoeudGrille;

import java.util.ArrayList;
import java.util.List;

/**
 * Commande pour modifier le fil chauffant (Undo / Redo).
 */
public class CommandeModifierFil implements Commande {

    private final ControleurHeatMyFloor controleur;
    private final List<NoeudGrille> ancienChemin;
    private final List<NoeudGrille> nouveauChemin;

    public CommandeModifierFil(ControleurHeatMyFloor controleur,
                               List<NoeudGrille> ancienChemin,
                               List<NoeudGrille> nouveauChemin) {
        this.controleur = controleur;
        // Créer des copies pour éviter les modifications externes
        this.ancienChemin = (ancienChemin == null || ancienChemin.isEmpty()) 
            ? null 
            : new ArrayList<>(ancienChemin);
        this.nouveauChemin = (nouveauChemin == null || nouveauChemin.isEmpty()) 
            ? null 
            : new ArrayList<>(nouveauChemin);
    }

    @Override
    public void annuler() {
        if (ancienChemin == null) {
            controleur.supprimerFil();
        } else {
            controleur.definirFilDepuisChemin(ancienChemin);
        }
    }

    @Override
    public void refaire() {
        if (nouveauChemin == null) {
            controleur.supprimerFil();
        } else {
            controleur.definirFilDepuisChemin(nouveauChemin);
        }
    }
}
