package org.example.domain.models.meubles;

public abstract class MeubleSansDrain extends Meuble {
    
    public MeubleSansDrain(double x, double y, double largeur, double longueur, Direction direction) {
        super(x, y, largeur, longueur, direction);
    }
}

