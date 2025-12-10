package org.example.domain.models.meubles;

/**
 * Représente un drain associé à un meuble.
 * Les coordonnées sont en pouces, relatives ou absolues selon le contexte.
 */
public class Drain {
    private double x;
    private double y;

    private double diametrePouces;

    public Drain(double x, double y, double diametrePouces) {
        this.x = x;
        this.y = y;
        this.diametrePouces = diametrePouces;
    }

    public Drain(double x, double y) {
        this.x = x;
        this.y = y;
        this.diametrePouces = 5.0;
    }

    /**
     * Constructeur de copie.
     * Crée une copie défensive du drain.
     * @param autre le drain à copier
     */
    public Drain(Drain autre) {
        this.x = autre.x;
        this.y = autre.y;
        this.diametrePouces = autre.diametrePouces;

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


    public boolean contientPoint(double px, double py, double rayonSelection) {
        double dx = px - x;
        double dy = py - y;
        double distance = Math.sqrt(dx * dx + dy * dy);

        double rayonDrain = diametrePouces / 2.0;
        double rayonTotal = Math.max(rayonDrain, rayonSelection);
        return distance <= rayonTotal;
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

    public double getDiametrePouces() {
        return diametrePouces;
    }

    public void setDiametrePouces(double diametrePouces) {
        if (diametrePouces <= 0) {
            throw new IllegalArgumentException("Le diamètre du drain doit être > 0");
        }
        this.diametrePouces = diametrePouces;
    }

    @Override
    public String toString() {
        return "Drain(" + x + ", " + y + ", diam=" + diametrePouces + "\")";
    }

}

