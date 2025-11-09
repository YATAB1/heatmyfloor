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

