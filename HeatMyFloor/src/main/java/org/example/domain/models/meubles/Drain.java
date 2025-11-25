package org.example.domain.models.meubles;

/**
 * Représente un drain associé à un meuble.
 * Les coordonnées sont en pouces, relatives ou absolues selon le contexte.
 */
public class Drain {
    private double x;
    private double y;

    /**
     * Constructeur principal.
     * @param x coordonnée x en pouces
     * @param y coordonnée y en pouces
     */
    public Drain(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Constructeur de copie.
     * Crée une copie défensive du drain.
     * @param autre le drain à copier
     */
    public Drain(Drain autre) {
        this.x = autre.x;
        this.y = autre.y;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void setX(double x) {
        this.x = x;
    }

    public void setY(double y) {
        this.y = y;
    }

    /**
     * Vérifie si un point est contenu dans le rayon du drain.
     * Utilisé pour la sélection avec la souris.
     * @param px coordonnée x du point à tester
     * @param py coordonnée y du point à tester
     * @param rayon rayon de sélection en pouces (ex: 0.5 pour un drain de 1 pouce de diamètre)
     * @return true si le point est dans le rayon du drain
     */
    public boolean contientPoint(double px, double py, double rayon) {
        double dx = px - x;
        double dy = py - y;
        double distance = Math.sqrt(dx * dx + dy * dy);
        return distance <= rayon;
    }

    /**
     * Calcule la distance entre ce drain et un point donné.
     * @param x coordonnée x du point
     * @param y coordonnée y du point
     * @return la distance en pouces
     */
    public double distanceA(double x, double y) {
        double dx = this.x - x;
        double dy = this.y - y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    /**
     * Calcule la distance entre ce drain et un autre drain.
     * @param autre l'autre drain
     * @return la distance en pouces
     */
    public double distanceA(Drain autre) {
        return distanceA(autre.x, autre.y);
    }

    @Override
    public String toString() {
        return "Drain(" + x + ", " + y + ")";
    }
}

