package org.example.domain.models.fil;

import org.example.domain.models.piece.Point;

/**
 * Représente une intersection (un point de la grille / membrane)
 * où le fil peut passer.
 *
 * Pour l’instant on a seulement besoin de la position,
 * ça suffit pour que le fil trouve l’intersection la plus proche
 * du thermostat.
 */
public class Intersection {

    private final Point position;

    public Intersection(Point position) {
        if (position == null) {
            throw new IllegalArgumentException("La position de l'intersection ne peut pas être null.");
        }
        // on fait une copie pour protéger l'objet interne
        this.position = new Point(position);
    }

    public Point getPosition() {
        // on renvoie une copie pour éviter les modifications externes
        return new Point(position);
    }
}
