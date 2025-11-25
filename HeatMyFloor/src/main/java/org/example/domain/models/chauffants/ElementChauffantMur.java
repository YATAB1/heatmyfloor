package org.example.domain.models.chauffants;

import org.example.domain.models.piece.Mur;
import org.example.domain.models.piece.Piece;
import org.example.domain.models.piece.Point;

public class ElementChauffantMur {
    /** Index du mur dans Piece.getMurs() (0..n-1) */
    private int indexMur;
    /** Distance depuis le début du mur (en pouces) */
    private double offset;
    /** Longueur le long du mur (en pouces) */
    private double longueurMurale;
    /** Profondeur vers l’intérieur de la pièce (en pouces) */
    private double profondeur;

    public ElementChauffantMur(int indexMur, double offsetPouces,
                               double longueurPouces, double profondeurPouces,
                               Piece pieceRef) {
        if (pieceRef == null) throw new IllegalArgumentException("pieceRef null");
        if (indexMur < 0 || indexMur >= pieceRef.getMurs().size())
            throw new IllegalArgumentException("indexMur invalide: " + indexMur);
        if (longueurPouces <= 0 || profondeurPouces <= 0)
            throw new IllegalArgumentException("Dimensions invalides");
        this.indexMur = indexMur;
        this.offset = offsetPouces;
        this.longueurMurale = longueurPouces;
        this.profondeur = profondeurPouces;
        contraindreDansMur(pieceRef);
    }

    public int getIndexMur() { return indexMur; }
    public double getOffset() { return offset; }
    public double getLongueurMurale() { return longueurMurale; }
    public double getProfondeur() { return profondeur; }

    /** Change le mur sur lequel se trouve l’élément chauffant. */
    public void setIndexMur(int nouvelIndexMur, Piece pieceRef) {
        if (pieceRef == null) throw new IllegalArgumentException("pieceRef null");
        if (nouvelIndexMur < 0 || nouvelIndexMur >= pieceRef.getMurs().size())
            throw new IllegalArgumentException("indexMur invalide: " + nouvelIndexMur);
        this.indexMur = nouvelIndexMur;
        contraindreDansMur(pieceRef);
    }

    /** Déplace le radiateur le long du mur. */
    public void setOffset(double nouvelOffset, Piece pieceRef) {
        this.offset = nouvelOffset;
        contraindreDansMur(pieceRef);
    }

    /** Redimensionne (longueur sur le mur). */
    public void setLongueurMurale(double nouvelleLongueur, Piece pieceRef) {
        if (nouvelleLongueur <= 0) throw new IllegalArgumentException("longueur<=0");
        this.longueurMurale = nouvelleLongueur;
        contraindreDansMur(pieceRef);
    }

    /** Modifie la profondeur (épaisseur vers l’intérieur). */
    public void setProfondeur(double nouvelleProfondeur) {
        if (nouvelleProfondeur <= 0) throw new IllegalArgumentException("profondeur<=0");
        this.profondeur = nouvelleProfondeur;
    }

    /** Contraint offset et longueur pour rester entièrement sur le mur. */
    private void contraindreDansMur(Piece pieceRef) {
        Mur m = pieceRef.getMurs().get(indexMur);
        double L = m.longueur();
        if (longueurMurale > L) longueurMurale = L;
        if (offset < 0) offset = 0;
        if (offset + longueurMurale > L) offset = Math.max(0, L - longueurMurale);
    }

    // -------------------- Géométrie pour l’affichage (pièce rectangulaire) --------------------

    public double getX(Piece pieceRef) {
        Mur m = pieceRef.getMurs().get(indexMur);
        Point a = m.getDebut(), b = m.getFin();
        double minX = Math.min(a.getX(), b.getX());
        double minY = Math.min(a.getY(), b.getY());
        double maxX = Math.max(a.getX(), b.getX());
        double maxY = Math.max(a.getY(), b.getY());

        boolean horizontal = a.getY() == b.getY();
        if (horizontal) {
            // mur du haut (y==0) ou du bas (y==Hauteur)
            double baseX = minX + offset;
            if (minY == 0) {
                // haut : profondeur vers +y
                return baseX;
            } else if (maxY == pieceRef.getLargeur()) {
                // bas : profondeur vers -y
                return baseX;
            } else {
                return baseX; // mur horizontal interne (cas irrégulier simplifié)
            }
        } else {
            // vertical : mur de gauche (x==0) ou de droite (x==Longueur)
            if (minX == 0) {
                // gauche : profondeur vers +x
                return 0;
            } else if (maxX == pieceRef.getLongueur()) {
                // droite : profondeur vers -x
                return pieceRef.getLongueur() - profondeur;
            } else {
                // vertical interne (cas irrégulier simplifié)
                return Math.min(a.getX(), b.getX()) - profondeur / 2.0;
            }
        }
    }

    public double getY(Piece pieceRef) {
        Mur m = pieceRef.getMurs().get(indexMur);
        Point a = m.getDebut(), b = m.getFin();
        double minX = Math.min(a.getX(), b.getX());
        double minY = Math.min(a.getY(), b.getY());
        double maxX = Math.max(a.getX(), b.getX());
        double maxY = Math.max(a.getY(), b.getY());
        boolean horizontal = a.getY() == b.getY();

        if (horizontal) {
            // y==0 (haut) -> profondeur vers +y ; y==H (bas) -> profondeur vers -y
            if (minY == 0) {
                return 0;
            } else if (maxY == pieceRef.getLargeur()) {
                return pieceRef.getLargeur() - profondeur;
            } else {
                return Math.min(a.getY(), b.getY()) - profondeur / 2.0;
            }
        } else {
            // vertical : avancer le long du mur sur Y
            double baseY = minY + offset;
            return baseY;
        }
    }

    public double getLargeur(Piece pieceRef) {
        Mur m = pieceRef.getMurs().get(indexMur);
        boolean horizontal = m.getDebut().getY() == m.getFin().getY();
        return horizontal ? longueurMurale : profondeur;
    }

    public double getLongueur(Piece pieceRef) {
        Mur m = pieceRef.getMurs().get(indexMur);
        boolean horizontal = m.getDebut().getY() == m.getFin().getY();
        return horizontal ? profondeur : longueurMurale;
    }

    /** Test simple pour la sélection (point dans le rectangle) */
    public boolean contient(double x, double y, Piece pieceRef) {
        double rx = getX(pieceRef);
        double ry = getY(pieceRef);
        double rw = getLargeur(pieceRef);
        double rh = getLongueur(pieceRef);
        return (x >= rx && x <= rx + rw && y >= ry && y <= ry + rh);
    }
}
