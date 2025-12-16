package org.example.domain.services;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.piece.Point;

import java.util.ArrayList;
import java.util.List;

/**
 * Commande pour redimensionner une pièce (absolu ou proportionnel) (Undo / Redo).
 * Sauvegarde l'état complet de la pièce avant et après le redimensionnement.
 */
public class CommandeRedimensionnerPiece implements Commande {

    private final ControleurHeatMyFloor controleur;
    
    // Pour pièce rectangulaire : dimensions
    private final double ancienneLongueur;
    private final double ancienneLargeur;
    private final double nouvelleLongueur;
    private final double nouvelleLargeur;
    
    // Pour pièce irrégulière : sommets
    private final List<Point> anciensSommets;
    private final List<Point> nouveauxSommets;

    /**
     * Constructeur pour redimensionnement de pièce rectangulaire.
     */
    public CommandeRedimensionnerPiece(ControleurHeatMyFloor controleur,
                                       double ancienneLongueur, double ancienneLargeur,
                                       double nouvelleLongueur, double nouvelleLargeur) {
        this.controleur = controleur;
        this.ancienneLongueur = ancienneLongueur;
        this.ancienneLargeur = ancienneLargeur;
        this.nouvelleLongueur = nouvelleLongueur;
        this.nouvelleLargeur = nouvelleLargeur;
        this.anciensSommets = null;
        this.nouveauxSommets = null;
    }

    /**
     * Constructeur pour redimensionnement de pièce irrégulière.
     */
    public CommandeRedimensionnerPiece(ControleurHeatMyFloor controleur,
                                       List<Point> anciensSommets, List<Point> nouveauxSommets) {
        this.controleur = controleur;
        this.ancienneLongueur = 0;
        this.ancienneLargeur = 0;
        this.nouvelleLongueur = 0;
        this.nouvelleLargeur = 0;
        
        // Créer des copies pour éviter les modifications externes
        if (anciensSommets != null) {
            this.anciensSommets = new ArrayList<>();
            for (Point p : anciensSommets) {
                this.anciensSommets.add(new Point(p));
            }
        } else {
            this.anciensSommets = null;
        }
        
        if (nouveauxSommets != null) {
            this.nouveauxSommets = new ArrayList<>();
            for (Point p : nouveauxSommets) {
                this.nouveauxSommets.add(new Point(p));
            }
        } else {
            this.nouveauxSommets = null;
        }
    }

    @Override
    public void annuler() {
        if (anciensSommets != null) {
            // Pièce irrégulière : restaurer les anciens sommets
            controleur.modifierSommetsPiece(anciensSommets);
        } else {
            // Pièce rectangulaire : restaurer les anciennes dimensions
            controleur.definirPiece(ancienneLongueur, ancienneLargeur);
        }
    }

    @Override
    public void refaire() {
        if (nouveauxSommets != null) {
            // Pièce irrégulière : restaurer les nouveaux sommets
            controleur.modifierSommetsPiece(nouveauxSommets);
        } else {
            // Pièce rectangulaire : restaurer les nouvelles dimensions
            controleur.definirPiece(nouvelleLongueur, nouvelleLargeur);
        }
    }
}
