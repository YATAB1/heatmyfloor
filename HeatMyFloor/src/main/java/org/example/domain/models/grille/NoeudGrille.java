package org.example.domain.models.grille;

import java.util.Objects;

/**
 * Représente une intersection de la membrane (grille orthogonale).
 */
public final class NoeudGrille {
    private final int col;
    private final int row;
    private final double xPouces;
    private final double yPouces;

    public NoeudGrille(int col, int row, double xPouces, double yPouces) {
        this.col = col;
        this.row = row;
        this.xPouces = xPouces;
        this.yPouces = yPouces;
    }

    public int getCol() { return col; }
    public int getRow() { return row; }
    public double getXPouces() { return xPouces; }
    public double getYPouces() { return yPouces; }

    public String id() { return col + ":" + row; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NoeudGrille)) return false;
        NoeudGrille that = (NoeudGrille) o;
        return col == that.col && row == that.row;
    }

    @Override
    public int hashCode() { return Objects.hash(col, row); }

    @Override
    public String toString() {
        return "Noeud[" + id() + " @(" + xPouces + "," + yPouces + ")\"]";
    }
}
