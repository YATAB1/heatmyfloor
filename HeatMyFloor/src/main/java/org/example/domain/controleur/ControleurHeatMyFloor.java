package org.example.domain.controleur;

import org.example.domain.models.meubles.Direction;
import org.example.domain.models.meubles.Meuble;
import org.example.domain.models.meubles.MeubleSansDrain;
import org.example.domain.models.piece.Piece;
import org.example.domain.models.projet.Projet;
import org.example.domain.vue.IVueMeuble;
import org.example.domain.vue.IVuePiece;
import org.example.domain.models.meubles.Armoire;
import org.example.domain.models.meubles.Douche;
import org.example.domain.models.meubles.Toilette;
import org.example.domain.models.meubles.Bain;
import org.example.domain.models.meubles.Vanite;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ControleurHeatMyFloor {

    private final Projet projet;

    public ControleurHeatMyFloor() {
        // Pièce par défaut : 12 ft x 8 ft = 144 x 96 pouces
        this.projet = new Projet(new Piece(144, 96));
    }

    // --------- PIÈCE (lecture/écriture via interfaces ou primitives) ---------

    public IVuePiece getPiece() {
        Piece p = projet.getPiece();
        if (p == null) return null;
        return new VuePiece(p.getLargeur(), p.getLongueur());
    }

    public void definirPiece(double longueur, double largeur) {
        if (longueur <= 0 || largeur <= 0)
            throw new IllegalArgumentException("Dimensions de pièce invalides.");
        // on recrée une pièce rectangulaire avec les nouvelles dimensions
        projet.setPiece(new Piece(longueur, largeur));
        // on s’assure aussi que les meubles existants restent dans la nouvelle pièce
        recadrerTousLesMeublesDansLaPiece();
    }

    // --------- MEUBLES (création, lecture, move/resize, suppression) ---------

    public IVueMeuble ajouterMeubleSansDrain(double x, double y,
                                             double largeur, double longueur,
                                             Direction direction) {
        Piece p = requirePiece();
        if (largeur <= 0 || longueur <= 0)
            throw new IllegalArgumentException("Dimensions de meuble invalides.");

        double nx = clamp(x, 0, Math.max(0, p.getLongueur() - largeur));
        double ny = clamp(y, 0, Math.max(0, p.getLargeur() - longueur));

        Meuble m = new Armoire(nx, ny, largeur, longueur, direction);
        projet.addMeuble(m);
        return toVue(m);
    }

    public IVueMeuble ajouterMeubleParType(String type, double x, double y,
                                           double largeur, double longueur,
                                           Direction direction) {
        Piece p = requirePiece();
        if (largeur <= 0 || longueur <= 0)
            throw new IllegalArgumentException("Dimensions de meuble invalides.");

        double nx = clamp(x, 0, Math.max(0, p.getLongueur() - largeur));
        double ny = clamp(y, 0, Math.max(0, p.getLargeur() - longueur));

        Meuble m = creerMeubleParType(type, nx, ny, largeur, longueur, direction);
        if (m == null)
            throw new IllegalArgumentException("Type de meuble invalide: " + type);

        projet.addMeuble(m);
        return toVue(m);
    }

    public IVueMeuble ajouterMeubleCentré(String type) {
        Piece p = requirePiece();
        double[] dims = org.example.GUI.FormulaireAjoutMeuble.getDimensionsParDefaut(type);
        double largeur = dims[0];
        double longueur = dims[1];

        double x = clamp((p.getLongueur() - largeur) / 2.0, 0, Math.max(0, p.getLongueur() - largeur));
        double y = clamp((p.getLargeur() - longueur) / 2.0, 0, Math.max(0, p.getLargeur() - longueur));

        return ajouterMeubleParType(type, x, y, largeur, longueur, Direction.Haut);
    }

    public List<IVueMeuble> listerMeubles() {
        List<IVueMeuble> out = new ArrayList<>();
        for (Meuble m : projet.getMeubles()) out.add(toVue(m));
        return Collections.unmodifiableList(out);
    }

    public void deplacerMeuble(int index, double nouveauX, double nouveauY) {
        Piece p = requirePiece();
        Meuble m = requireMeuble(index);

        double maxX = Math.max(0, p.getLongueur() - m.getLargeur());
        double maxY = Math.max(0, p.getLargeur() - m.getLongueur());

        m.setX(clamp(nouveauX, 0, maxX));
        m.setY(clamp(nouveauY, 0, maxY));
    }

    public void redimensionnerMeuble(int index, double nouvelleLargeur, double nouvelleLongueur) {
        Piece p = requirePiece();
        Meuble m = requireMeuble(index);

        if (nouvelleLargeur <= 0 || nouvelleLongueur <= 0)
            throw new IllegalArgumentException("Dimensions de meuble invalides.");

        // On garde le coin haut-gauche et on contraint la taille pour rester dans la pièce
        double maxLargeur  = Math.max(0, p.getLongueur() - m.getX());
        double maxLongueur = Math.max(0, p.getLargeur()  - m.getY());

        m.setLargeur(clamp(nouvelleLargeur, 1, maxLargeur));
        m.setLongueur(clamp(nouvelleLongueur, 1, maxLongueur));
    }

    public void supprimerMeuble(int index) {
        requireMeuble(index); // pour valider l'index
        projet.removeMeuble(index);
    }

    public int trouverMeubleAu(double xPouces, double yPouces) {
        return projet.indexOfMeubleAu(xPouces, yPouces);
    }

    public IVueMeuble obtenirVueMeuble(int index) {
        Meuble m = requireMeuble(index);
        return toVue(m);
    }

    // -------------------------- Helpers privés -------------------------------

    private Piece requirePiece() {
        Piece p = projet.getPiece();
        if (p == null) throw new IllegalStateException("Aucune pièce n’est définie.");
        return p;
    }

    private Meuble requireMeuble(int index) {
        List<Meuble> ms = projet.getMeubles();
        if (index < 0 || index >= ms.size())
            throw new IndexOutOfBoundsException("Meuble introuvable (index " + index + ").");
        return ms.get(index);
    }

    private void recadrerTousLesMeublesDansLaPiece() {
        Piece p = requirePiece();
        for (Meuble m : projet.getMeubles()) {
            double maxX = Math.max(0, p.getLongueur() - m.getLargeur());
            double maxY = Math.max(0, p.getLargeur()  - m.getLongueur());
            m.setX(clamp(m.getX(), 0, maxX));
            m.setY(clamp(m.getY(), 0, maxY));
        }
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static Meuble creerMeubleParType(String type, double x, double y,
                                             double largeur, double longueur,
                                             Direction direction) {
        switch (type) {
            case "Armoire":
                return new Armoire(x, y, largeur, longueur, direction);
            case "Douche":
                return new Douche(x, y, largeur, longueur, direction);
            case "Toilette":
                return new Toilette(x, y, largeur, longueur, direction);
            case "Bain":
                return new Bain(x, y, largeur, longueur, direction);
            case "Vanite":
                return new Vanite(x, y, largeur, longueur, direction);
            default:
                return null;
        }
    }

    // ----- Adapters de lecture compatibles Java 11 (pas de "record") -----

    private static final class VuePiece implements IVuePiece {
        private final double largeur;
        private final double longueur;

        VuePiece(double largeur, double longueur) {
            this.largeur = largeur;
            this.longueur = longueur;
        }

        @Override public double getLargeur()  { return largeur; }
        @Override public double getLongueur() { return longueur; }
    }

    private static IVueMeuble toVue(final Meuble m) {
        return new IVueMeuble() {
            @Override public double getX()        { return m.getX(); }
            @Override public double getY()        { return m.getY(); }
            @Override public double getLargeur()  { return m.getLargeur(); }
            @Override public double getLongueur() { return m.getLongueur(); }
            @Override public Direction getDirection() { return m.getDirection(); }
            @Override public String getType()     { return m.getType(); }
            @Override public boolean aDesDrains() { return false; }
            @Override public List<org.example.domain.models.meubles.Drain> getDrains() {
                return Collections.emptyList(); // sans drain
            }
        };
    }
}
