package org.example.domain.models.meubles;

import org.example.domain.vue.IVueMeuble;
import java.util.Collections;
import java.util.List;

public abstract class Meuble implements IVueMeuble {
    private double x;
    private double y;
    private double largeur;
    private double longueur;
    private Direction direction;

    public Meuble(double x, double y, double largeur, double longueur, Direction direction) {
        this.x = x;
        this.y = y;
        this.largeur = largeur;
        this.longueur = longueur;
        this.direction = direction;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getLargeur() {
        return largeur;
    }

    public double getLongueur() {
        return longueur;
    }

    public Direction getDirection() {
        return direction;
    }

    public void setX(double x) {
        this.x = x;
    }

    public void setY(double y) {
        this.y = y;
    }

    public void setLargeur(double largeur) {
        this.largeur = largeur;
    }

    public void setLongueur(double longueur) {
        this.longueur = longueur;
    }

    public void setDirection(Direction direction) {
        this.direction = direction;
    }

    public boolean contientPoint(double px, double py) {
        return px >= x && px <= x + largeur && py >= y && py <= y + longueur;
    }

    /**
     * Vérifie si un point est à l'intérieur du meuble ou dans la zone étendue (meuble + rayon du drain).
     * Un drain peut être positionné légèrement à l'extérieur du meuble, jusqu'à la distance du rayon du drain.
     * 
     * @param px coordonnée x du point
     * @param py coordonnée y du point
     * @param rayonDrain rayon du drain en pouces (diamètre / 2)
     * @return true si le point est dans la zone valide (meuble + rayon)
     */
    public boolean estDansZoneValideDrain(double px, double py, double rayonDrain) {
        double minX = this.x - rayonDrain;
        double maxX = this.x + this.largeur + rayonDrain;
        double minY = this.y - rayonDrain;
        double maxY = this.y + this.longueur + rayonDrain;
        
        return px >= minX && px <= maxX && py >= minY && py <= maxY;
    }

    /**
     * Vérifie si un point est à l'intérieur du meuble ou sur sa bordure.
     * Un drain peut être positionné à l'extérieur du meuble uniquement s'il est
     * collé le long d'une bordure (aligné avec minX, maxX, minY ou maxY).
     * Permet un petit écart perpendiculaire à la bordure (epsilon).
     * 
     * @param px coordonnée x du point
     * @param py coordonnée y du point
     * @return true si le point est à l'intérieur ou sur la bordure du meuble
     */
    public boolean estSurBordureOuInterieur(double px, double py) {
        double epsilon = 0.1; // Tolérance pour les comparaisons de doubles (augmentée pour permettre un petit écart)
        double minX = this.x;
        double maxX = this.x + this.largeur;
        double minY = this.y;
        double maxY = this.y + this.longueur;
        
        // Si le point est à l'intérieur, c'est valide
        if (px >= minX && px <= maxX && py >= minY && py <= maxY) {
            return true;
        }
        
        // Sinon, vérifier si le point est collé à une bordure
        // Bord gauche ou droite: x proche de minX ou maxX (avec tolérance perpendiculaire), 
        // et y dans la plage (avec petite tolérance)
        boolean surBordVertical = (Math.abs(px - minX) <= epsilon || Math.abs(px - maxX) <= epsilon) 
                && py >= minY - epsilon && py <= maxY + epsilon;
        
        // Bord haut ou bas: y proche de minY ou maxY (avec tolérance perpendiculaire), 
        // et x dans la plage (avec petite tolérance)
        boolean surBordHorizontal = (Math.abs(py - minY) <= epsilon || Math.abs(py - maxY) <= epsilon) 
                && px >= minX - epsilon && px <= maxX + epsilon;
        
        return surBordVertical || surBordHorizontal;
    }

    /**
     * Projette un point dans la zone valide (meuble + rayon du drain).
     * Si le point est dans la zone étendue, il est gardé tel quel.
     * Si le point est en dehors, il est contraint à la zone étendue.
     * 
     * @param px coordonnée x du point à projeter
     * @param py coordonnée y du point à projeter
     * @param rayonDrain rayon du drain en pouces (diamètre / 2)
     * @return un tableau de 2 doubles [xProjete, yProjete]
     */
    public double[] projeterDansZoneValideDrain(double px, double py, double rayonDrain) {
        double minX = this.x;
        double maxX = this.x + this.largeur;
        double minY = this.y;
        double maxY = this.y + this.longueur;
        
        // Zone étendue (meuble + rayon)
        double zoneMinX = minX - rayonDrain;
        double zoneMaxX = maxX + rayonDrain;
        double zoneMinY = minY - rayonDrain;
        double zoneMaxY = maxY + rayonDrain;
        
        // Si le point est dans la zone étendue, le garder tel quel
        if (px >= zoneMinX && px <= zoneMaxX && py >= zoneMinY && py <= zoneMaxY) {
            return new double[]{px, py};
        }
        
        // Sinon, contraindre à la zone étendue
        double xProjete = Math.max(zoneMinX, Math.min(zoneMaxX, px));
        double yProjete = Math.max(zoneMinY, Math.min(zoneMaxY, py));
        
        return new double[]{xProjete, yProjete};
    }

    /**
     * Projette un point sur la bordure la plus proche du meuble ou le garde à l'intérieur.
     * Utilisé pour positionner un drain qui doit être sur la bordure ou à l'intérieur.
     * Le point est projeté sur le point le plus proche le long d'une bordure (pas seulement les coins).
     * 
     * @param px coordonnée x du point à projeter
     * @param py coordonnée y du point à projeter
     * @return un tableau de 2 doubles [xProjete, yProjete]
     */
    public double[] projeterSurBordureOuInterieur(double px, double py) {
        double epsilon = 0.01; // Tolérance pour les comparaisons
        double minX = this.x;
        double maxX = this.x + this.largeur;
        double minY = this.y;
        double maxY = this.y + this.longueur;
        
        // Si le point est déjà valide, le retourner tel quel
        if (estSurBordureOuInterieur(px, py)) {
            return new double[]{px, py};
        }
        
        // Calculer les distances perpendiculaires aux bordures
        // Pour chaque bordure, on projette le point sur cette bordure et on calcule la distance
        
        // Bord gauche: x = minX, y = clamp(py, minY, maxY)
        double yGauche = Math.max(minY, Math.min(maxY, py));
        double distGauche = Math.sqrt(Math.pow(px - minX, 2) + Math.pow(py - yGauche, 2));
        
        // Bord droit: x = maxX, y = clamp(py, minY, maxY)
        double yDroite = Math.max(minY, Math.min(maxY, py));
        double distDroite = Math.sqrt(Math.pow(px - maxX, 2) + Math.pow(py - yDroite, 2));
        
        // Bord haut: y = minY, x = clamp(px, minX, maxX)
        double xHaut = Math.max(minX, Math.min(maxX, px));
        double distHaut = Math.sqrt(Math.pow(px - xHaut, 2) + Math.pow(py - minY, 2));
        
        // Bord bas: y = maxY, x = clamp(px, minX, maxX)
        double xBas = Math.max(minX, Math.min(maxX, px));
        double distBas = Math.sqrt(Math.pow(px - xBas, 2) + Math.pow(py - maxY, 2));
        
        // Trouver la bordure la plus proche
        double distMin = Math.min(Math.min(distGauche, distDroite), Math.min(distHaut, distBas));
        
        double xProjete, yProjete;
        
        // Projeter sur la bordure la plus proche
        if (Math.abs(distMin - distGauche) <= epsilon) {
            // Projeter sur le bord gauche: x = minX, y reste dans la plage
            xProjete = minX;
            yProjete = yGauche;
        } else if (Math.abs(distMin - distDroite) <= epsilon) {
            // Projeter sur le bord droit: x = maxX, y reste dans la plage
            xProjete = maxX;
            yProjete = yDroite;
        } else if (Math.abs(distMin - distHaut) <= epsilon) {
            // Projeter sur le bord haut: y = minY, x reste dans la plage
            yProjete = minY;
            xProjete = xHaut;
        } else {
            // Projeter sur le bord bas: y = maxY, x reste dans la plage
            yProjete = maxY;
            xProjete = xBas;
        }
        
        return new double[]{xProjete, yProjete};
    }

    public boolean chevauche(Meuble autre) {
        return !(x + largeur < autre.x || autre.x + autre.largeur < x ||
                 y + longueur < autre.y || autre.y + autre.longueur < y);
    }

    @Override
    public String getType() {
        return this.getClass().getSimpleName();
    }

    @Override
    public boolean aDesDrains() {
        return false;
    }

    @Override
    public List<org.example.domain.models.meubles.Drain> getDrains() {
        return Collections.emptyList();
    }
}

 