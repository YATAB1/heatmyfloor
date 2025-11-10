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
}
