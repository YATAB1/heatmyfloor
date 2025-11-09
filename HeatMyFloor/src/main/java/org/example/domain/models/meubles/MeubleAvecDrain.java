package org.example.domain.models.meubles;

import java.util.ArrayList;
import java.util.List;

public abstract class MeubleAvecDrain extends Meuble {
    private List<Drain> drains;

    public MeubleAvecDrain(double x, double y, double largeur, double longueur, Direction direction) {
        super(x, y, largeur, longueur, direction);
        this.drains = new ArrayList<>();
    }

    public void ajouterDrain(Drain drain) {
        drains.add(drain);
    }

    public void retirerDrain(Drain drain) {
        drains.remove(drain);
    }

    @Override
    public boolean aDesDrains() {
        return !drains.isEmpty();
    }

    @Override
    public List<Drain> getDrains() {
        return new ArrayList<>(drains);
    }
}

