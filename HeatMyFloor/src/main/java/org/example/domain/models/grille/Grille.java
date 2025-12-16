//package org.example.domain.models.grille;
//
//import org.example.domain.models.piece.FormePiece;
//import org.example.domain.models.piece.Piece;
//
//import java.util.*;
//
///**
// * Graphe orthogonal reliant les intersections.
// */
//public final class Grille {
//    private final Membrane membrane;
//    private final double longueurXPouces;
//    private final double largeurYPouces;
//
//    private final Map<String, NoeudGrille> noeuds = new HashMap<>();
//    private final Map<NoeudGrille, List<NoeudGrille>> adj = new HashMap<>();
//
//    private final Piece piece;
//    private NoeudThermostat noeudThermostat;
//
//
//    public Grille(Membrane membrane, double longueurXPouces, double largeurYPouces) {
//        this.membrane = Objects.requireNonNull(membrane);
//        this.longueurXPouces = longueurXPouces;
//        this.largeurYPouces = largeurYPouces;
//        this.piece = null;
//        construire();
//    }
//
//    public Grille(Membrane membrane, Piece piece) {
//        this.membrane = Objects.requireNonNull(membrane);
//        this.piece = Objects.requireNonNull(piece);
//        this.longueurXPouces = 0;
//        this.largeurYPouces = 0;
//        //construire();
//        construireDepuisPiece();
//    }
//
//    public Grille(Membrane membrane, Piece piece, double largeurBB, double hauteurBB) {
//        this.membrane = Objects.requireNonNull(membrane);
//        this.piece = Objects.requireNonNull(piece);
//        this.longueurXPouces = largeurBB;
//        this.largeurYPouces = hauteurBB;
//        construireFiltrePiece();
//    }
//
//
//    private void construireDepuisPiece() {
//        // 1) bounding box de la pièce (min/max à partir des sommets si irrégulière)
//        double minX = 0, minY = 0, maxX = piece.getLongueur(), maxY = piece.getLargeur();
//
//        if (piece.getForme() == FormePiece.IRREGULIERE) {
//            var sommets = piece.getSommets();
//            minX = Double.POSITIVE_INFINITY; minY = Double.POSITIVE_INFINITY;
//            maxX = Double.NEGATIVE_INFINITY; maxY = Double.NEGATIVE_INFINITY;
//
//            for (var s : sommets) {
//                minX = Math.min(minX, s.getX());
//                minY = Math.min(minY, s.getY());
//                maxX = Math.max(maxX, s.getX());
//                maxY = Math.max(maxY, s.getY());
//            }
//        }
//
//        double largeurBB = maxX - minX;
//        double hauteurBB = maxY - minY;
//
//        // 2) noeuds sur bounding box
//        List<NoeudGrille> all = membrane.genererNoeuds(largeurBB, hauteurBB);
//
//        // 3) filtre : garder seulement ceux DANS la pièce (contient)
//        for (NoeudGrille n : all) {
//            double x = n.getXPouces();
//            double y = n.getYPouces();
//            if (!piece.contient(new org.example.domain.models.piece.Point(x, y))) continue;
//
//            noeuds.put(n.id(), n);
//        }
//
//        // 4) adjacency uniquement entre noeuds gardés
//        for (NoeudGrille n : noeuds.values()) {
//            List<NoeudGrille> voisins = new ArrayList<>();
//            addIfExists(voisins, n.getCol(), n.getRow() - 1);
//            addIfExists(voisins, n.getCol() + 1, n.getRow());
//            addIfExists(voisins, n.getCol(), n.getRow() + 1);
//            addIfExists(voisins, n.getCol() - 1, n.getRow());
//            adj.put(n, voisins);
//        }
//    }
//
//    private void construireFiltrePiece() {
//        List<NoeudGrille> all = membrane.genererNoeuds(longueurXPouces, largeurYPouces);
//
//        for (NoeudGrille n : all) {
//            double x = n.getXPouces();
//            double y = n.getYPouces();
//
//            if (!piece.contient(new org.example.domain.models.piece.Point(x, y))) continue;
//
//            noeuds.put(n.id(), n);
//        }
//
//        for (NoeudGrille n : noeuds.values()) {
//            List<NoeudGrille> voisins = new ArrayList<>();
//            addIfExists(voisins, n.getCol(), n.getRow() - 1);
//            addIfExists(voisins, n.getCol() + 1, n.getRow());
//            addIfExists(voisins, n.getCol(), n.getRow() + 1);
//            addIfExists(voisins, n.getCol() - 1, n.getRow());
//            adj.put(n, voisins);
//        }
//    }
//
//    private void construire() {
//        List<NoeudGrille> all = membrane.genererNoeuds(longueurXPouces, largeurYPouces);
//        for (NoeudGrille n : all) noeuds.put(n.id(), n);
//
//        for (NoeudGrille n : all) {
//            List<NoeudGrille> voisins = new ArrayList<>();
//            addIfExists(voisins, n.getCol(), n.getRow() - 1);
//            addIfExists(voisins, n.getCol() + 1, n.getRow());
//            addIfExists(voisins, n.getCol(), n.getRow() + 1);
//            addIfExists(voisins, n.getCol() - 1, n.getRow());
//            adj.put(n, voisins);
//        }
//    }
//
////    private void construire() {
////        // 1) On détermine les dimensions à utiliser pour générer une grille "brute"
////        double Lx = (piece != null) ? piece.getLongueur() : longueurXPouces;
////        double Ly = (piece != null) ? piece.getLargeur()  : largeurYPouces;
////
////        // 2) Génère tous les noeuds sur la bounding box (0..Lx, 0..Ly)
////        List<NoeudGrille> all = membrane.genererNoeuds(Lx, Ly);
////
////        // 3) Filtre: on garde uniquement ceux qui sont DANS la pièce (irreg ou rect)
////        for (NoeudGrille n : all) {
////            if (piece == null) {
////                noeuds.put(n.id(), n);
////            } else {
////                // IMPORTANT: utiliser ton Point du domaine (pas java.awt.Point)
////                org.example.domain.models.piece.Point pt =
////                        new org.example.domain.models.piece.Point(n.getXPouces(), n.getYPouces());
////
////                if (piece.contient(pt)) {
////                    noeuds.put(n.id(), n);
////                }
////            }
////        }
////
////        // 4) Construire l’adjacence seulement entre noeuds conservés
////        for (NoeudGrille n : noeuds.values()) {
////            List<NoeudGrille> voisins = new ArrayList<>();
////            addIfExists(voisins, n.getCol(), n.getRow() - 1);
////            addIfExists(voisins, n.getCol() + 1, n.getRow());
////            addIfExists(voisins, n.getCol(), n.getRow() + 1);
////            addIfExists(voisins, n.getCol() - 1, n.getRow());
////            adj.put(n, voisins);
////        }
////    }
//
//
//    private void addIfExists(List<NoeudGrille> voisins, int c, int r) {
//        NoeudGrille v = noeuds.get(c + ":" + r);
//        if (v != null) voisins.add(v);
//    }
//
//    public Collection<NoeudGrille> getNoeuds() {
//        return Collections.unmodifiableCollection(noeuds.values());
//    }
//
//    public List<NoeudGrille> voisins(NoeudGrille n) {
//        List<NoeudGrille> v = adj.get(n);
//        return v != null ? v : java.util.Collections.<NoeudGrille>emptyList();
//    }
//
//    public Membrane getMembrane() {
//        return membrane;
//    }
//
//
//}




package org.example.domain.models.grille;

import org.example.domain.models.piece.FormePiece;
import org.example.domain.models.piece.Piece;

import java.util.*;

/**
 * Graphe orthogonal reliant les intersections.
 */
public final class Grille {
    private final Membrane membrane;
    private final double longueurXPouces;
    private final double largeurYPouces;

    private final Map<String, NoeudGrille> noeuds = new HashMap<>();
    private final Map<NoeudGrille, List<NoeudGrille>> adj = new HashMap<>();

    private final Piece piece; // peut être null si mode rect simple
    private NoeudThermostat noeudThermostat; // <-- nouveau

    // constructeur "rect simple"
    public Grille(Membrane membrane, double longueurXPouces, double largeurYPouces) {
        this.membrane = Objects.requireNonNull(membrane);
        this.longueurXPouces = longueurXPouces;
        this.largeurYPouces = largeurYPouces;
        this.piece = null;
        construireRect();
    }

    // constructeur "piece" (rect ou irrégulière)
    public Grille(Membrane membrane, Piece piece) {
        this.membrane = Objects.requireNonNull(membrane);
        this.piece = Objects.requireNonNull(piece);

        // bounding box
        double minX = 0, minY = 0, maxX = piece.getLongueur(), maxY = piece.getLargeur();
        if (piece.getForme() == FormePiece.IRREGULIERE) {
            var sommets = piece.getSommets();
            minX = Double.POSITIVE_INFINITY; minY = Double.POSITIVE_INFINITY;
            maxX = Double.NEGATIVE_INFINITY; maxY = Double.NEGATIVE_INFINITY;

            for (var s : sommets) {
                minX = Math.min(minX, s.getX());
                minY = Math.min(minY, s.getY());
                maxX = Math.max(maxX, s.getX());
                maxY = Math.max(maxY, s.getY());
            }
        }
        this.longueurXPouces = (maxX - minX);
        this.largeurYPouces  = (maxY - minY);

        construireFiltrePiece();
    }

    private void construireRect() {
        List<NoeudGrille> all = membrane.genererNoeuds(longueurXPouces, largeurYPouces);
        for (NoeudGrille n : all) noeuds.put(n.id(), n);

        for (NoeudGrille n : all) {
            List<NoeudGrille> voisins = new ArrayList<>();
            addIfExists(voisins, n.getCol(), n.getRow() - 1);
            addIfExists(voisins, n.getCol() + 1, n.getRow());
            addIfExists(voisins, n.getCol(), n.getRow() + 1);
            addIfExists(voisins, n.getCol() - 1, n.getRow());
            adj.put(n, voisins);
        }
    }

    private void construireFiltrePiece() {
        List<NoeudGrille> all = membrane.genererNoeuds(longueurXPouces, largeurYPouces);

        for (NoeudGrille n : all) {
            double x = n.getXPouces();
            double y = n.getYPouces();
            if (!piece.contient(new org.example.domain.models.piece.Point(x, y))) continue;
            noeuds.put(n.id(), n);
        }

        for (NoeudGrille n : noeuds.values()) {
            List<NoeudGrille> voisins = new ArrayList<>();
            addIfExists(voisins, n.getCol(), n.getRow() - 1);
            addIfExists(voisins, n.getCol() + 1, n.getRow());
            addIfExists(voisins, n.getCol(), n.getRow() + 1);
            addIfExists(voisins, n.getCol() - 1, n.getRow());
            adj.put(n, voisins);
        }
    }

    private void addIfExists(List<NoeudGrille> voisins, int c, int r) {
        NoeudGrille v = noeuds.get(c + ":" + r);
        if (v != null) voisins.add(v);
    }

    public Collection<NoeudGrille> getNoeuds() {
        return Collections.unmodifiableCollection(noeuds.values());
    }

    public List<NoeudGrille> voisins(NoeudGrille n) {
        List<NoeudGrille> v = adj.get(n);
        return v != null ? v : Collections.emptyList();
    }

    public Membrane getMembrane() { return membrane; }

    // ============================
    // THERMOSTAT NODE SUPPORT
    // ============================

    public NoeudThermostat getNoeudThermostat() {
        return noeudThermostat;
    }

    /**
     * Injecte un noeud thermostat dans le graphe et le connecte au noeud de grille le plus proche.
     * Le noeud thermostat devient un vrai noeud de départ du fil.
     */
    public void setThermostatNode(double xPouces, double yPouces) {
        // supprime ancien
        if (noeudThermostat != null) {
            noeuds.remove(noeudThermostat.id());
            adj.remove(noeudThermostat);
        }

        noeudThermostat = new NoeudThermostat(xPouces, yPouces);
        noeuds.put(noeudThermostat.id(), noeudThermostat);

        // Connecter thermostat au noeud le plus proche (dans noeuds filtrés)
        NoeudGrille proche = trouverNoeudPlusProcheDansGrille(xPouces, yPouces);
        List<NoeudGrille> voisins = new ArrayList<>();
        if (proche != null) {
            voisins.add(proche);

            // aussi: ajouter thermostat comme voisin du noeud proche (bidirectionnel)
            adj.computeIfAbsent(proche, k -> new ArrayList<>());
            if (!adj.get(proche).contains(noeudThermostat)) adj.get(proche).add(noeudThermostat);
        }
        adj.put(noeudThermostat, voisins);
    }

    private NoeudGrille trouverNoeudPlusProcheDansGrille(double xPouces, double yPouces) {
        NoeudGrille best = null;
        double bestD2 = Double.POSITIVE_INFINITY;

        for (NoeudGrille n : noeuds.values()) {
            if (n instanceof NoeudThermostat) continue;
            double dx = n.getXPouces() - xPouces;
            double dy = n.getYPouces() - yPouces;
            double d2 = dx * dx + dy * dy;
            if (d2 < bestD2) {
                bestD2 = d2;
                best = n;
            }
        }
        return best;
    }
}

