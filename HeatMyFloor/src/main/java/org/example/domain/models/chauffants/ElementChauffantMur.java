package org.example.domain.models.chauffants;

import org.example.domain.models.piece.Mur;
import org.example.domain.models.piece.Piece;
import org.example.domain.models.piece.Point;

import java.util.List;

public class ElementChauffantMur {
    /** Index du mur dans Piece.getMurs() (0..n-1) */
    private int indexMur;
    /** Distance depuis le début du mur (en pouces) */
    private double offset;
    /** Longueur le long du mur (en pouces) */
    private double longueurMurale;
    /** Profondeur vers l’intérieur de la pièce (en pouces) */
    private double profondeur;

    public ElementChauffantMur(int indexMur, double offsetPouces,
                               double longueurPouces, double profondeurPouces,
                               Piece pieceRef) {
        if (pieceRef == null) throw new IllegalArgumentException("pieceRef null");
        if (indexMur < 0 || indexMur >= pieceRef.getMurs().size())
            throw new IllegalArgumentException("indexMur invalide: " + indexMur);
        if (longueurPouces <= 0 || profondeurPouces <= 0)
            throw new IllegalArgumentException("Dimensions invalides");
        this.indexMur = indexMur;
        this.offset = offsetPouces;
        this.longueurMurale = longueurPouces;
        this.profondeur = profondeurPouces;
        contraindreDansMur(pieceRef);
    }

    public int getIndexMur() { return indexMur; }
    public double getOffset() { return offset; }
    public double getLongueurMurale() { return longueurMurale; }
    public double getProfondeur() { return profondeur; }

    /** Change le mur sur lequel se trouve l’élément chauffant. */
    public void setIndexMur(int nouvelIndexMur, Piece pieceRef) {
        if (pieceRef == null) throw new IllegalArgumentException("pieceRef null");
        if (nouvelIndexMur < 0 || nouvelIndexMur >= pieceRef.getMurs().size())
            throw new IllegalArgumentException("indexMur invalide: " + nouvelIndexMur);
        this.indexMur = nouvelIndexMur;
        contraindreDansMur(pieceRef);
    }

    /** Déplace le radiateur le long du mur. */
    public void setOffset(double nouvelOffset, Piece pieceRef) {
        this.offset = nouvelOffset;
        contraindreDansMur(pieceRef);
    }

    /** Redimensionne (longueur sur le mur). */
    public void setLongueurMurale(double nouvelleLongueur, Piece pieceRef) {
        if (nouvelleLongueur <= 0) throw new IllegalArgumentException("longueur<=0");
        this.longueurMurale = nouvelleLongueur;
        contraindreDansMur(pieceRef);
    }

    /** Modifie la profondeur (épaisseur vers l’intérieur). */
    public void setProfondeur(double nouvelleProfondeur) {
        if (nouvelleProfondeur <= 0) throw new IllegalArgumentException("profondeur<=0");
        this.profondeur = nouvelleProfondeur;
    }

    /** Contraint offset et longueur pour rester entièrement sur le mur. */
    private void contraindreDansMur(Piece pieceRef) {
        Mur m = pieceRef.getMurs().get(indexMur);
        double L = m.longueur();
        if (longueurMurale > L) longueurMurale = L;
        if (offset < 0) offset = 0;
        if (offset + longueurMurale > L) offset = Math.max(0, L - longueurMurale);
    }

    // -------------------- Géométrie GENERIQUE (rectangulaire + irrégulière) --------------------

    /**
     * Calcule la bounding box axis-alignée de l’élément chauffant
     * à partir du mur et de la géométrie réelle (collée au mur, vers l’intérieur).
     * Retourne [x, y, largeur, longueur] en pouces.
     */
    private double[] calculerBoundingBox(Piece pieceRef) {
        if (pieceRef == null) {
            throw new IllegalArgumentException("pieceRef null");
        }

        // On récupère les sommets dans l’ordre de la pièce
        List<Point> sommets = pieceRef.getSommets();
        int n = sommets.size();
        if (n < 2) {
            return new double[]{0, 0, 0, 0};
        }
        if (indexMur < 0 || indexMur >= n) {
            throw new IllegalStateException("indexMur hors bornes par rapport aux sommets");
        }

        // Mur = segment entre sommet i et sommet (i+1)%n
        Point a = sommets.get(indexMur);
        Point b = sommets.get((indexMur + 1) % n);

        double ax = a.getX();
        double ay = a.getY();
        double bx = b.getX();
        double by = b.getY();

        double dx = bx - ax;
        double dy = by - ay;
        double L = Math.hypot(dx, dy);

        if (L == 0) {
            // Mur dégénéré : on ne peut pas vraiment placer l’élément
            return new double[]{ax, ay, 0, 0};
        }

        // Vecteur unitaire le long du mur
        double ux = dx / L;
        double uy = dy / L;

        // On re-clamp au cas où (sécurité supplémentaire)
        double effOffset = Math.max(0, Math.min(offset, L));
        double effLongueur = Math.max(0, Math.min(longueurMurale, L - effOffset));

        // Points sur le mur (côté "bord" de l’élément chauffant)
        double p0x = ax + ux * effOffset;
        double p0y = ay + uy * effOffset;
        double p1x = ax + ux * (effOffset + effLongueur);
        double p1y = ay + uy * (effOffset + effLongueur);

        // Vecteur normal unitaire (à gauche de (ux,uy))
        double nx = -uy;
        double ny = ux;

        // On doit savoir de quel côté se trouve l’intérieur de la pièce.
        // On teste un petit point légèrement à l’intérieur.
        double mx = (p0x + p1x) / 2.0;
        double my = (p0y + p1y) / 2.0;
        double eps = 0.1; // petit déplacement vers la normale

        Point test1 = new Point(mx + nx * eps, my + ny * eps);
        boolean inside1 = pieceRef.contient(test1);

        if (!inside1) {
            // On essaie de l’autre côté
            Point test2 = new Point(mx - nx * eps, my - ny * eps);
            boolean inside2 = pieceRef.contient(test2);
            if (inside2) {
                nx = -nx;
                ny = -ny;
            }
            // Si ni test1 ni test2 ne sont dedans, on garde la normale initiale.
            // (cas pathologique : pièce extrêmement fine, etc.)
        }

        // Deux autres coins en poussant vers l’intérieur de la pièce
        double p2x = p1x + nx * profondeur;
        double p2y = p1y + ny * profondeur;
        double p3x = p0x + nx * profondeur;
        double p3y = p0y + ny * profondeur;

        // Bounding box axis-alignée
        double minX = Math.min(Math.min(p0x, p1x), Math.min(p2x, p3x));
        double maxX = Math.max(Math.max(p0x, p1x), Math.max(p2x, p3x));
        double minY = Math.min(Math.min(p0y, p1y), Math.min(p2y, p3y));
        double maxY = Math.max(Math.max(p0y, p1y), Math.max(p2y, p3y));

        return new double[]{
                minX,
                minY,
                Math.max(0, maxX - minX),
                Math.max(0, maxY - minY)
        };
    }

    public double getX(Piece pieceRef) {
        return calculerBoundingBox(pieceRef)[0];
    }

    public double getY(Piece pieceRef) {
        return calculerBoundingBox(pieceRef)[1];
    }

    public double getLargeur(Piece pieceRef) {
        return calculerBoundingBox(pieceRef)[2];
    }

    public double getLongueur(Piece pieceRef) {
        return calculerBoundingBox(pieceRef)[3];
    }

    /** Test simple pour la sélection (point dans le rectangle axis-aligné) */
    public boolean contient(double x, double y, Piece pieceRef) {
        double[] box = calculerBoundingBox(pieceRef);
        double rx = box[0];
        double ry = box[1];
        double rw = box[2];
        double rh = box[3];
        return (x >= rx && x <= rx + rw && y >= ry && y <= ry + rh);
    }
}
