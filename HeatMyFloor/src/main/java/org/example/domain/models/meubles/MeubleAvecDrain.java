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
        if (drain == null) {
            throw new IllegalArgumentException("Le drain ne peut pas être null.");
        }
        drains.add(new Drain(drain));
    }

    public void retirerDrainParIndex(int index) {
        if (index < 0 || index >= drains.size()) {
            throw new IndexOutOfBoundsException("Index de drain invalide: " + index);
        }
        drains.remove(index);
    }

    public void modifierDrainParIndex(int index, Drain nouveauDrain) {
        if (index < 0 || index >= drains.size()) {
            throw new IndexOutOfBoundsException("Index de drain invalide: " + index);
        }
        if (nouveauDrain == null) {
            throw new IllegalArgumentException("Le drain ne peut pas être null.");
        }
        drains.set(index, new Drain(nouveauDrain));
    }

    public Drain obtenirDrainParIndex(int index) {
        if (index < 0 || index >= drains.size()) {
            throw new IndexOutOfBoundsException("Index de drain invalide: " + index);
        }
        return new Drain(drains.get(index));
    }

    public void changerDiametreDrainParIndex(int indexDrain, double diametrePouces) {
        if (indexDrain < 0 || indexDrain >= drains.size()) {
            throw new IllegalArgumentException("Index de drain invalide");
        }
        drains.get(indexDrain).setDiametrePouces(diametrePouces);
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

