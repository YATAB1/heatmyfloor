package org.example.domain.controleur;

import org.example.domain.models.meubles.Direction;
import org.example.domain.models.meubles.Meuble;
import org.example.domain.models.piece.Piece;
import org.example.domain.models.projet.Projet;
import org.example.domain.vue.IVueMeuble;
import org.example.domain.vue.IVuePiece;
import org.example.domain.models.meubles.Armoire;
import org.example.domain.models.meubles.Douche;
import org.example.domain.models.meubles.Toilette;
import org.example.domain.models.meubles.Bain;
import org.example.domain.models.meubles.Vanite;
import org.example.domain.models.chauffants.ElementChauffantMur;
import org.example.domain.models.piece.Unite;
import static org.example.domain.models.piece.ConvertisseurImperial.*;
import org.example.domain.vue.IVueElementChauffant;



import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ControleurHeatMyFloor {

    private Projet projet;

    public ControleurHeatMyFloor() {
        // Pièce par défaut : 12 ft x 8 ft = 144 x 96 pouces
        this.projet = new Projet(new Piece(144, 96));
    }

    /**
     * Charge un projet dans le contrôleur.
     * @param projet le projet à charger
     */
    public void chargerProjet(Projet projet) {
        if (projet == null) {
            throw new IllegalArgumentException("Le projet ne peut pas être null.");
        }
        this.projet = projet;
    }

    /**
     * Retourne le projet actuel (pour la sauvegarde).
     * @return le projet actuel
     */
    public Projet obtenirProjet() {
        return projet;
    }

    // --------- PIÈCE (lecture/écriture via interfaces ou primitives) ---------

    public IVuePiece getPiece() {
        Piece p = projet.getPiece();
        if (p == null) return null;
        return new VuePiece(p.getLargeur(), p.getLongueur());
    }

    public void definirPiece(double longueur, double largeur) {
        if (longueur <= 0 || largeur <= 0)
            throw new IllegalArgumentException("Dimensions de pièce invalides.");
        // on recrée une pièce rectangulaire avec les nouvelles dimensions
        projet.setPiece(new Piece(longueur, largeur));
        // on s’assure aussi que les meubles existants restent dans la nouvelle pièce
        recadrerTousLesMeublesDansLaPiece();
    }

    // --------- MEUBLES (création, lecture, move/resize, suppression) ---------

    public IVueMeuble ajouterMeubleSansDrain(double x, double y,
                                             double largeur, double longueur,
                                             Direction direction) {
        Piece p = requirePiece();
        if (largeur <= 0 || longueur <= 0)
            throw new IllegalArgumentException("Dimensions de meuble invalides.");

        double nx = clamp(x, 0, Math.max(0, p.getLongueur() - largeur));
        double ny = clamp(y, 0, Math.max(0, p.getLargeur() - longueur));

        Meuble m = new Armoire(nx, ny, largeur, longueur, direction);
        projet.addMeuble(m);
        return toVue(m);
    }

    public IVueMeuble ajouterMeubleParType(String type, double x, double y,
                                           double largeur, double longueur,
                                           Direction direction) {
        Piece p = requirePiece();
        if (largeur <= 0 || longueur <= 0)
            throw new IllegalArgumentException("Dimensions de meuble invalides.");

        double nx = clamp(x, 0, Math.max(0, p.getLongueur() - largeur));
        double ny = clamp(y, 0, Math.max(0, p.getLargeur() - longueur));

        Meuble m = creerMeubleParType(type, nx, ny, largeur, longueur, direction);
        if (m == null)
            throw new IllegalArgumentException("Type de meuble invalide: " + type);

        projet.addMeuble(m);
        return toVue(m);
    }

    public IVueMeuble ajouterMeubleCentre(String type) {
        Piece p = requirePiece();
        double[] dims = org.example.GUI.FormulaireAjoutMeuble.getDimensionsParDefaut(type);
        double largeur = dims[0];
        double longueur = dims[1];

        double x = clamp((p.getLongueur() - largeur) / 2.0, 0, Math.max(0, p.getLongueur() - largeur));
        double y = clamp((p.getLargeur() - longueur) / 2.0, 0, Math.max(0, p.getLargeur() - longueur));

        return ajouterMeubleParType(type, x, y, largeur, longueur, Direction.Haut);
    }

    public List<IVueMeuble> listerMeubles() {
        List<IVueMeuble> out = new ArrayList<>();
        for (Meuble m : projet.getMeubles()) out.add(toVue(m));
        return Collections.unmodifiableList(out);
    }

    public void deplacerMeuble(int index, double nouveauX, double nouveauY) {
        Piece p = requirePiece();
        Meuble m = requireMeuble(index);

        double ancienX = m.getX();
        double ancienY = m.getY();

        double maxX = Math.max(0, p.getLongueur() - m.getLargeur());
        double maxY = Math.max(0, p.getLargeur() - m.getLongueur());

        double xFinal = clamp(nouveauX, 0, maxX);
        double yFinal = clamp(nouveauY, 0, maxY);

        m.setX(xFinal);
        m.setY(yFinal);

        // Déplacer les drains avec le meuble
        if (m instanceof org.example.domain.models.meubles.MeubleAvecDrain) {
            org.example.domain.models.meubles.MeubleAvecDrain mDrain = 
                (org.example.domain.models.meubles.MeubleAvecDrain) m;
            double deltaX = xFinal - ancienX;
            double deltaY = yFinal - ancienY;
            
            if ((deltaX != 0 || deltaY != 0) && mDrain.aDesDrains()) {
                List<org.example.domain.models.meubles.Drain> drains = mDrain.getDrains();
                int nbDrains = drains.size();
                for (int i = 0; i < nbDrains; i++) {
                    org.example.domain.models.meubles.Drain d = mDrain.obtenirDrainParIndex(i);
                    double nouveauXDrain = d.getX() + deltaX;
                    double nouveauYDrain = d.getY() + deltaY;
                    // Vérifier que le drain reste dans les limites du meuble
                    if (m.contientPoint(nouveauXDrain, nouveauYDrain)) {
                        mDrain.modifierDrainParIndex(i, 
                            new org.example.domain.models.meubles.Drain(nouveauXDrain, nouveauYDrain));
                    }
                }
            }
        }
    }

    public void redimensionnerMeuble(int index, double nouvelleLargeur, double nouvelleLongueur) {
        Piece p = requirePiece();
        Meuble m = requireMeuble(index);

        if (nouvelleLargeur <= 0 || nouvelleLongueur <= 0)
            throw new IllegalArgumentException("Dimensions de meuble invalides.");

        // On garde le coin haut-gauche et on contraint la taille pour rester dans la pièce
        double maxLargeur  = Math.max(0, p.getLongueur() - m.getX());
        double maxLongueur = Math.max(0, p.getLargeur()  - m.getY());

        m.setLargeur(clamp(nouvelleLargeur, 1, maxLargeur));
        m.setLongueur(clamp(nouvelleLongueur, 1, maxLongueur));
    }

    public void supprimerMeuble(int index) {
        Meuble m = requireMeuble(index);
        // Vérifier si le meuble a des drains - si oui, on ne peut pas le supprimer
        if (m.aDesDrains()) {
            throw new IllegalStateException("Impossible de supprimer un meuble qui possède des drains.");
        }
        projet.removeMeuble(index);
    }

    public int trouverMeubleAu(double xPouces, double yPouces) {
        return projet.indexOfMeubleAu(xPouces, yPouces);
    }

    public IVueMeuble obtenirVueMeuble(int index) {
        Meuble m = requireMeuble(index);
        return toVue(m);
    }

    // --------- DRAINS (gestion des drains des meubles) ---------

    /**
     * Retourne la liste des drains d'un meuble.
     * @param indexMeuble index du meuble
     * @return liste des drains (copie défensive)
     */
    public List<org.example.domain.models.meubles.Drain> obtenirDrainsMeuble(int indexMeuble) {
        Meuble m = requireMeuble(indexMeuble);
        if (!m.aDesDrains()) {
            return Collections.emptyList();
        }
        List<org.example.domain.models.meubles.Drain> drains = m.getDrains();
        // Retourner une copie défensive
        List<org.example.domain.models.meubles.Drain> copie = new ArrayList<>();
        for (org.example.domain.models.meubles.Drain d : drains) {
            copie.add(new org.example.domain.models.meubles.Drain(d));
        }
        return copie;
    }

    /**
     * Ajoute un drain à un meuble.
     * Le drain doit être dans les limites du meuble.
     * @param indexMeuble index du meuble
     * @param x coordonnée x en pouces (absolue dans la pièce)
     * @param y coordonnée y en pouces (absolue dans la pièce)
     */
    public void ajouterDrainMeuble(int indexMeuble, double x, double y) {
        Meuble m = requireMeuble(indexMeuble);
        if (!(m instanceof org.example.domain.models.meubles.MeubleAvecDrain)) {
            throw new IllegalArgumentException("Ce meuble ne peut pas avoir de drains.");
        }
        
        // Vérifier que le drain est dans les limites du meuble
        if (!m.contientPoint(x, y)) {
            throw new IllegalArgumentException("Le drain doit être dans les limites du meuble.");
        }
        
        org.example.domain.models.meubles.MeubleAvecDrain mDrain = 
            (org.example.domain.models.meubles.MeubleAvecDrain) m;
        mDrain.ajouterDrain(new org.example.domain.models.meubles.Drain(x, y));
    }

    /**
     * Supprime un drain d'un meuble.
     * @param indexMeuble index du meuble
     * @param indexDrain index du drain dans la liste des drains du meuble
     */
    public void supprimerDrainMeuble(int indexMeuble, int indexDrain) {
        Meuble m = requireMeuble(indexMeuble);
        if (!(m instanceof org.example.domain.models.meubles.MeubleAvecDrain)) {
            throw new IllegalArgumentException("Ce meuble ne peut pas avoir de drains.");
        }
        
        org.example.domain.models.meubles.MeubleAvecDrain mDrain = 
            (org.example.domain.models.meubles.MeubleAvecDrain) m;
        List<org.example.domain.models.meubles.Drain> drains = mDrain.getDrains();
        
        if (indexDrain < 0 || indexDrain >= drains.size()) {
            throw new IndexOutOfBoundsException("Index de drain invalide: " + indexDrain);
        }
        
        mDrain.retirerDrainParIndex(indexDrain);
    }

    /**
     * Déplace un drain d'un meuble.
     * Le drain doit rester dans les limites du meuble.
     * @param indexMeuble index du meuble
     * @param indexDrain index du drain
     * @param nouveauX nouvelle coordonnée x en pouces (absolue)
     * @param nouveauY nouvelle coordonnée y en pouces (absolue)
     */
    public void deplacerDrainMeuble(int indexMeuble, int indexDrain, double nouveauX, double nouveauY) {
        Meuble m = requireMeuble(indexMeuble);
        if (!(m instanceof org.example.domain.models.meubles.MeubleAvecDrain)) {
            throw new IllegalArgumentException("Ce meuble ne peut pas avoir de drains.");
        }
        
        // Vérifier que le drain reste dans les limites du meuble
        if (!m.contientPoint(nouveauX, nouveauY)) {
            throw new IllegalArgumentException("Le drain doit rester dans les limites du meuble.");
        }
        
        org.example.domain.models.meubles.MeubleAvecDrain mDrain = 
            (org.example.domain.models.meubles.MeubleAvecDrain) m;
        
        // Utiliser la nouvelle méthode pour modifier directement
        mDrain.modifierDrainParIndex(indexDrain, 
            new org.example.domain.models.meubles.Drain(nouveauX, nouveauY));
    }

    /**
     * Trouve le drain à une position donnée.
     * @param xPouces coordonnée x en pouces
     * @param yPouces coordonnée y en pouces
     * @param rayon rayon de sélection en pouces
     * @return un objet contenant l'index du meuble et l'index du drain, ou null si aucun drain trouvé
     */
    public ResultatRechercheDrain trouverDrainAu(double xPouces, double yPouces, double rayon) {
        List<Meuble> meubles = projet.getMeubles();
        for (int i = 0; i < meubles.size(); i++) {
            Meuble m = meubles.get(i);
            if (m.aDesDrains()) {
                List<org.example.domain.models.meubles.Drain> drains = m.getDrains();
                for (int j = 0; j < drains.size(); j++) {
                    org.example.domain.models.meubles.Drain d = drains.get(j);
                    if (d.contientPoint(xPouces, yPouces, rayon)) {
                        return new ResultatRechercheDrain(i, j);
                    }
                }
            }
        }
        return null;
    }

    /**
     * Classe interne pour retourner le résultat de la recherche d'un drain.
     */
    public static class ResultatRechercheDrain {
        public final int indexMeuble;
        public final int indexDrain;
        
        public ResultatRechercheDrain(int indexMeuble, int indexDrain) {
            this.indexMeuble = indexMeuble;
            this.indexDrain = indexDrain;
        }
    }

    // -------------------------- Helpers privés -------------------------------

    private Piece requirePiece() {
        Piece p = projet.getPiece();
        if (p == null) throw new IllegalStateException("Aucune pièce n’est définie.");
        return p;
    }

    private Meuble requireMeuble(int index) {
        List<Meuble> ms = projet.getMeubles();
        if (index < 0 || index >= ms.size())
            throw new IndexOutOfBoundsException("Meuble introuvable (index " + index + ").");
        return ms.get(index);
    }

    private void recadrerTousLesMeublesDansLaPiece() {
        Piece p = requirePiece();
        for (Meuble m : projet.getMeubles()) {
            double maxX = Math.max(0, p.getLongueur() - m.getLargeur());
            double maxY = Math.max(0, p.getLargeur()  - m.getLongueur());
            m.setX(clamp(m.getX(), 0, maxX));
            m.setY(clamp(m.getY(), 0, maxY));
        }
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static Meuble creerMeubleParType(String type, double x, double y,
                                             double largeur, double longueur,
                                             Direction direction) {
        switch (type) {
            case "Armoire":
                return new Armoire(x, y, largeur, longueur, direction);
            case "Douche":
                return new Douche(x, y, largeur, longueur, direction);
            case "Toilette":
                return new Toilette(x, y, largeur, longueur, direction);
            case "Bain":
                return new Bain(x, y, largeur, longueur, direction);
            case "Vanite":
                return new Vanite(x, y, largeur, longueur, direction);
            default:
                return null;
        }
    }

    // ----- Adapters de lecture compatibles Java 11 (pas de "record") -----

    private static final class VuePiece implements IVuePiece {
        private final double largeur;
        private final double longueur;

        VuePiece(double largeur, double longueur) {
            this.largeur = largeur;
            this.longueur = longueur;
        }

        @Override public double getLargeur()  { return largeur; }
        @Override public double getLongueur() { return longueur; }
    }

    private static IVueMeuble toVue(final Meuble m) {
        return new IVueMeuble() {
            @Override public double getX()        { return m.getX(); }
            @Override public double getY()        { return m.getY(); }
            @Override public double getLargeur()  { return m.getLargeur(); }
            @Override public double getLongueur() { return m.getLongueur(); }
            @Override public Direction getDirection() { return m.getDirection(); }
            @Override public String getType()     { return m.getType(); }
            @Override public boolean aDesDrains() { return m.aDesDrains(); }
            @Override public List<org.example.domain.models.meubles.Drain> getDrains() {
                return m.getDrains(); // Retourne les drains réels du meuble
            }
        };
    }
    // ================== ÉLÉMENTS CHAUFFANTS MURAUX ==================

    /** Ajout en pouces (unités internes) */
    public IVueElementChauffant ajouterElementChauffantPouces(int indexMur,
                                                              double offsetPouces, double longueurPouces, double profondeurPouces) {
        Piece p = requirePiece();
        ElementChauffantMur e = new ElementChauffantMur(indexMur, offsetPouces, longueurPouces, profondeurPouces, p);
        projet.addElementChauffant(e);
        return toVue(e, p);
    }

    /** Ajout avec unités (pouces/pieds/cm) */
    public IVueElementChauffant ajouterElementChauffant(int indexMur,
                                                        double offset, Unite uOffset,
                                                        double longueur, Unite uLongueur,
                                                        double profondeur, Unite uProfondeur) {
        return ajouterElementChauffantPouces(
                indexMur,
                toPouces(offset, uOffset),
                toPouces(longueur, uLongueur),
                toPouces(profondeur, uProfondeur)
        );
    }

    public java.util.List<IVueElementChauffant> listerElementsChauffants() {
        Piece p = requirePiece();
        java.util.List<IVueElementChauffant> out = new java.util.ArrayList<>();
        for (ElementChauffantMur e : projet.getElementsChauffants()) out.add(toVue(e, p));
        return java.util.Collections.unmodifiableList(out);
    }

    public void deplacerElementChauffant(int index, double nouvelOffsetPouces) {
        Piece p = requirePiece();
        ElementChauffantMur e = requireElement(index);
        e.setOffset(nouvelOffsetPouces, p);
    }

    public void redimensionnerElementChauffant(int index, double nouvelleLongueurPouces, double nouvelleProfondeurPouces) {
        Piece p = requirePiece();
        ElementChauffantMur e = requireElement(index);
        e.setLongueurMurale(nouvelleLongueurPouces, p);
        e.setProfondeur(nouvelleProfondeurPouces);
    }

    public void supprimerElementChauffant(int index) {
        if (!projet.removeElementChauffant(index))
            throw new IndexOutOfBoundsException("Élément chauffant introuvable: " + index);
    }

    /** Trouve l’élément sous la souris (x,y en pouces) */
    public int trouverElementChauffantAu(double xPouces, double yPouces) {
        return projet.indexOfElementChauffantAu(xPouces, yPouces, requirePiece());
    }

    // ---- helpers ----
    private ElementChauffantMur requireElement(int index) {
        return projet.getElementChauffant(index);
    }

    /** Adapter read-only vers la vue */
    private IVueElementChauffant toVue(final ElementChauffantMur e, final Piece p) {
        return new IVueElementChauffant() {
            public double getX() { return e.getX(p); }
            public double getY() { return e.getY(p); }
            public double getLargeur() { return e.getLargeur(p); }
            public double getLongueur() { return e.getLongueur(p); }
            public int getIndexMur() { return e.getIndexMur(); }
            public double getOffset() { return e.getOffset(); }
            public double getLongueurMurale() { return e.getLongueurMurale(); }
            public double getProfondeur() { return e.getProfondeur(); }
        };
    }

    // Conversion conviviale
    private static double toPouces(double v, Unite u) {
        switch (u) {
            case POUCE: return v;
            case PIED:  return feetInchesToInches((int) v, (v - (int) v) * 12.0); // autorise 2.5 -> 2 pieds + 6"
            case CM:    return cmVersPouces(v);
            default:    return v;
        }
    }

}
