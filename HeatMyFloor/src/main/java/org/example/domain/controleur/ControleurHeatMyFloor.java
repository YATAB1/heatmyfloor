package org.example.domain.controleur;

import org.example.domain.models.meubles.Armoire;
import org.example.domain.models.meubles.Direction;
import org.example.domain.models.meubles.Meuble;
import org.example.domain.models.projet.Projet;
import org.example.domain.models.projet.SelectionCourante;
import org.example.domain.services.ConvertisseurCoordonnees;
import org.example.domain.vue.IVueMeuble;
import org.example.domain.vue.IVueSelection;

import java.awt.Point;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

public class ControleurHeatMyFloor {

    private final Projet projet;
    private final SelectionCourante selection = new SelectionCourante();

    public ControleurHeatMyFloor(Projet projet) {
        this.projet = projet;
    }

    // -------- Lecture vers la vue (interfaces read-only) --------

    public List<IVueMeuble> getVuesMeubles() {
        // copie typée sur l'interface pour éviter d'exposer la liste interne
        return List.copyOf(new ArrayList<>(projet.getMeubles()));
    }

    public IVueSelection getVueSelection() {
        return selection;
    }

    // -------------- Commandes depuis la vue ---------------------

    public int ajouterMeubleSansDrain(double xPouces, double yPouces,
                                      double largeurPouces, double longueurPouces,
                                      Direction direction) {
        Meuble m = new Armoire(xPouces, yPouces, largeurPouces, longueurPouces, direction);
        return projet.addMeuble(m);
    }

    public void supprimerMeuble(int index) {
        if (projet.removeMeuble(index) && selection.getIndex() == index) {
            selection.clear();
        }
    }

    public void selectionnerAu(double xPouces, double yPouces) {
        int idx = projet.indexOfMeubleAu(xPouces, yPouces);
        selection.setIndex(idx);
    }

    public void deplacerSelection(double dxPouces, double dyPouces) {
        if (!selection.hasSelection()) return;
        Meuble m = projet.getMeuble(selection.getIndex());
        m.setX(m.getX() + dxPouces);
        m.setY(m.getY() + dyPouces);
    }

    public void redimensionnerSelection(double nouvelleLargeur, double nouvelleLongueur) {
        if (!selection.hasSelection()) return;
        Meuble m = projet.getMeuble(selection.getIndex());
        m.setLargeur(nouvelleLargeur);
        m.setLongueur(nouvelleLongueur);
    }

    // --------- Utilitaire de conversion pour la vue -------------

    public Point2D convertirClicEcranEnPouces(Point pEcran, Point2D originePixels, double zoom) {
        return ConvertisseurCoordonnees.ecranVersMonde(pEcran, originePixels, zoom);
    }
}
