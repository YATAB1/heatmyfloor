package org.example.domain.models.grille;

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

    public Grille(Membrane membrane, double longueurXPouces, double largeurYPouces) {
        this.membrane = Objects.requireNonNull(membrane);
        this.longueurXPouces = longueurXPouces;
        this.largeurYPouces = largeurYPouces;
        construire();
    }

    private void construire() {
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

    private void addIfExists(List<NoeudGrille> voisins, int c, int r) {
        NoeudGrille v = noeuds.get(c + ":" + r);
        if (v != null) voisins.add(v);
    }

    public Collection<NoeudGrille> getNoeuds() {
        return Collections.unmodifiableCollection(noeuds.values());
    }

    public List<NoeudGrille> voisins(NoeudGrille n) {
        List<NoeudGrille> v = adj.get(n);
        return v != null ? v : java.util.Collections.<NoeudGrille>emptyList();
    }
}
