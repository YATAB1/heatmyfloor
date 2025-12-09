package org.example.domain.models.fil;
import org.example.domain.models.fil.Fil;
import org.example.domain.models.fil.SegmentFil;
import org.example.domain.models.grille.NoeudGrille;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Représente le fil chauffant comme une suite d'intersections de la grille.
 */
public final class Fil {

    private final List<NoeudGrille> chemin = new ArrayList<>();
    private final List<SegmentFil> segments = new ArrayList<>();

    private double longueurTotalePouces = 0.0;
    private boolean valide = true;

    public Fil(List<NoeudGrille> cheminInitial) {
        if (cheminInitial != null) {
            definirChemin(cheminInitial);
        }
    }

    public void definirChemin(List<NoeudGrille> nouveauChemin) {
        chemin.clear();
        segments.clear();
        longueurTotalePouces = 0.0;
        valide = true;

        if (nouveauChemin == null || nouveauChemin.isEmpty()) {
            valide = false;
            return;
        }

        // On accepte 1, 2, 3... nœuds
        chemin.addAll(nouveauChemin);

        // On ne crée des segments que s'il y a au moins 2 nœuds
        if (chemin.size() >= 2) {
            NoeudGrille prev = chemin.get(0);
            for (int i = 1; i < chemin.size(); i++) {
                NoeudGrille cur = chemin.get(i);
                segments.add(new SegmentFil(prev, cur));
                longueurTotalePouces += segmentLength(prev, cur);
                prev = cur;
            }
        }
    }


    private double segmentLength(NoeudGrille a, NoeudGrille b) {
        double dx = Math.abs(b.getXPouces() - a.getXPouces());
        double dy = Math.abs(b.getYPouces() - a.getYPouces());
        return dx + dy;
    }

    public List<NoeudGrille> getChemin() {
        return Collections.unmodifiableList(chemin);
    }

    public List<SegmentFil> getSegments() {
        return Collections.unmodifiableList(segments);
    }

    public double getLongueurTotalePouces() {
        return longueurTotalePouces;
    }

    public boolean estValide() {
        // valide seulement si au moins 2 points
        return valide && chemin.size() >= 2;
    }


    public void setValide(boolean valide) {
        this.valide = valide;
    }
    public void etendre(NoeudGrille prochain) {
        if (prochain == null) return;

        // Premier point du fil
        if (chemin.isEmpty()) {
            chemin.add(prochain);
            System.out.println("Fil : premier noeud = (" +
                    prochain.getXPouces() + ", " + prochain.getYPouces() + ")");
            return;
        }

        // Sinon on ajoute un segment depuis le dernier noeud
        NoeudGrille dernier = chemin.get(chemin.size() - 1);

        chemin.add(prochain);
        segments.add(new SegmentFil(dernier, prochain));
        longueurTotalePouces += segmentLength(dernier, prochain);

        System.out.println("Fil : segment ajouté de (" +
                dernier.getXPouces() + ", " + dernier.getYPouces() + ") à (" +
                prochain.getXPouces() + ", " + prochain.getYPouces() + ")");
    }


    public NoeudGrille getDernier() {
        if (chemin.isEmpty()) return null;
        return chemin.get(chemin.size() - 1);
    }


}
