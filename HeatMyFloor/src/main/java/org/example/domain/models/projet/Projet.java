package org.example.domain.models.projet;

import org.example.domain.models.meubles.Meuble;
import org.example.domain.models.piece.Piece;

import java.util.*;

public class Projet {
    private Piece piece;
    private final List<Meuble> meubles = new ArrayList<>();

    public Projet() {}
    public Projet(Piece piece) { this.piece = piece; }

    public Piece getPiece() { return piece; }
    public void setPiece(Piece piece) { this.piece = piece; }

    /** Vue non modifiable pour l'affichage */
    public List<Meuble> getMeubles() { return Collections.unmodifiableList(meubles); }

    /** Ajoute et retourne l'index du meuble ajouté */
    public int addMeuble(Meuble m) {
        meubles.add(m);
        return meubles.size() - 1;
    }

    public boolean removeMeuble(int index) {
        if (index < 0 || index >= meubles.size()) return false;
        meubles.remove(index);
        return true;
    }

    public Meuble getMeuble(int index) {
        if (index < 0 || index >= meubles.size()) throw new IndexOutOfBoundsException("index=" + index);
        return meubles.get(index);
    }

    public int indexOf(Meuble m) { return meubles.indexOf(m); }

    /** Renvoie l'index du meuble sous (x,y) en pouces, ou -1 si aucun */
    public int indexOfMeubleAu(double xPouces, double yPouces) {
        // parcours inverse pour prendre celui "au-dessus"
        for (int i = meubles.size() - 1; i >= 0; i--) {
            Meuble m = meubles.get(i);
            if (m.contientPoint(xPouces, yPouces)) return i;
        }
        return -1;
    }
    // --- Éléments chauffants muraux ---
    private final java.util.List<org.example.domain.models.chauffants.ElementChauffantMur> elements = new java.util.ArrayList<>();

    public java.util.List<org.example.domain.models.chauffants.ElementChauffantMur> getElementsChauffants() {
        return java.util.Collections.unmodifiableList(elements);
    }
    public int addElementChauffant(org.example.domain.models.chauffants.ElementChauffantMur e) {
        elements.add(e);
        return elements.size() - 1;
    }
    public boolean removeElementChauffant(int index) {
        if (index < 0 || index >= elements.size()) return false;
        elements.remove(index);
        return true;
    }
    public org.example.domain.models.chauffants.ElementChauffantMur getElementChauffant(int index) {
        if (index < 0 || index >= elements.size()) throw new IndexOutOfBoundsException("index=" + index);
        return elements.get(index);
    }

    /** Renvoie l’index de l’élément sous (x,y) en pouces, ou -1 si aucun. */
    public int indexOfElementChauffantAu(double x, double y, org.example.domain.models.piece.Piece piece) {
        for (int i = elements.size() - 1; i >= 0; i--) {
            if (elements.get(i).contient(x, y, piece)) return i;
        }
        return -1;
    }

}
