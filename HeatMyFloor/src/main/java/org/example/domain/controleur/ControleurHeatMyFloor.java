package org.example.domain.controleur;

import org.example.domain.models.meubles.*;

import org.example.domain.models.fil.Fil;
import org.example.domain.models.fil.SegmentFil;
import org.example.domain.models.grille.NoeudGrille;
import org.example.domain.models.grille.Grille;
import org.example.domain.models.grille.Membrane;

import org.example.domain.models.meubles.Direction;
import org.example.domain.models.meubles.Meuble;
import org.example.domain.models.piece.Piece;
import org.example.domain.models.projet.Projet;
import org.example.domain.vue.IVueMeuble;
import org.example.domain.vue.IVuePiece;
import org.example.domain.models.chauffants.ElementChauffantMur;
import org.example.domain.models.piece.Unite;
import static org.example.domain.models.piece.ConvertisseurImperial.*;
import org.example.domain.vue.IVueElementChauffant;

import org.example.domain.models.piece.Mur;
import org.example.domain.models.piece.Thermostat;
import org.example.domain.models.piece.Point;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class ControleurHeatMyFloor {

    private Projet projet;
    private Fil filActuel;
    private Grille grille;

    private String derniereErreurFil = null;

    private Double thermostatX = null;
    private Double thermostatY = null;
    // Mémorise la longueur "nominale" des éléments chauffants
// pour pouvoir la restaurer lorsqu'on les remet sur un mur plus long.
    private final Map<ElementChauffantMur, Double> longueursNominalesElements = new HashMap<>();



    public ControleurHeatMyFloor() {
        this.projet = new Projet(new Piece(144, 96));
        genererGrille();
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

    /**
     * Obtient la forme de la pièce (RECTANGULAIRE ou IRREGULIERE).
     * @return la forme de la pièce, ou null si aucune pièce n'existe
     */
    public org.example.domain.models.piece.FormePiece getFormePiece() {
        Piece p = projet.getPiece();
        if (p == null) return null;
        return p.getForme();
    }

    /**
     * Obtient les sommets de la pièce (pour les pièces irrégulières).
     * @return la liste des sommets, ou null si aucune pièce n'existe
     */
    public java.util.List<org.example.domain.models.piece.Point> getSommetsPiece() {
        Piece p = projet.getPiece();
        if (p == null) return null;
        return p.getSommets();
    }

    /**
     * Obtient tous les murs de la pièce (rectangulaire ou irrégulière).
     * @return une liste de murs, ou une liste vide si aucune pièce n'existe
     */
    public java.util.List<org.example.domain.models.piece.Mur> listerMurs() {
        Piece p = projet.getPiece();
        if (p == null) return new java.util.ArrayList<>();
        return p.getMurs();
    }

    public void definirPiece(double longueur, double largeur) {
        if (longueur <= 0 || largeur <= 0)
            throw new IllegalArgumentException("Dimensions de pièce invalides.");
        projet.setPiece(new Piece(longueur, largeur));
        recadrerTousLesMeublesDansLaPiece();
    }

    /**
     * Définit une pièce irrégulière à partir d'une liste de sommets.
     * @param sommets la liste des sommets de la pièce (minimum 3)
     */
    public void definirPieceIrreguliere(java.util.List<org.example.domain.models.piece.Point> sommets) {
        if (sommets == null || sommets.size() < 3)
            throw new IllegalArgumentException("Une pièce irrégulière doit avoir au moins 3 sommets.");
        projet.setPiece(new Piece(sommets));
        recadrerTousLesMeublesDansLaPiece();
    }
    
    /**
     * Modifie les sommets d'une pièce irrégulière.
     * @param nouveauxSommets la nouvelle liste de sommets (doit contenir au moins 3 points)
     * @throws UnsupportedOperationException si la pièce est rectangulaire
     */
    public void modifierSommetsPiece(java.util.List<org.example.domain.models.piece.Point> nouveauxSommets) {
        Piece p = requirePiece();
        p.modifierSommets(nouveauxSommets);
        recadrerTousLesMeublesDansLaPiece();
    }
    
    /**
     * Modifie un sommet spécifique d'une pièce irrégulière.
     * @param index l'index du sommet à modifier (0-based)
     * @param nouveauPoint le nouveau point
     * @throws UnsupportedOperationException si la pièce est rectangulaire
     */
    public void modifierSommetPiece(int index, org.example.domain.models.piece.Point nouveauPoint) {
        Piece p = requirePiece();
        p.modifierSommet(index, nouveauPoint);
        recadrerTousLesMeublesDansLaPiece();
    }
    
    /**
     * Redimensionne proportionnellement une pièce irrégulière.
     * Multiplie les coordonnées de tous les sommets par les facteurs donnés.
     * @param facteurX facteur de multiplication pour les coordonnées X (ex: 2.0 pour doubler)
     * @param facteurY facteur de multiplication pour les coordonnées Y (ex: 1.5 pour multiplier par 1.5)
     * @throws UnsupportedOperationException si la pièce est rectangulaire
     */
    public void redimensionnerPieceProportionnellement(double facteurX, double facteurY) {
        Piece p = requirePiece();
        if (p.getForme() == org.example.domain.models.piece.FormePiece.RECTANGULAIRE) {
            // Pour les pièces rectangulaires, utiliser redimensionner()
            double nouvelleLongueur = p.getLongueur() * facteurX;
            double nouvelleLargeur = p.getLargeur() * facteurY;
            p.redimensionner(nouvelleLongueur, nouvelleLargeur);
        } else {
            // Pour les pièces irrégulières, utiliser redimensionnerProportionnellement()
            p.redimensionnerProportionnellement(facteurX, facteurY);
        }
        recadrerTousLesMeublesDansLaPiece();
    }

    // --------- MEUBLES (création, lecture, move/resize, suppression) ---------

    public IVueMeuble ajouterMeubleSansDrain(double x, double y,
                                             double largeur, double longueur,
                                             Direction direction) {
        Piece p = requirePiece();
        if (largeur <= 0 || longueur <= 0)
            throw new IllegalArgumentException("Dimensions de meuble invalides.");

        // Utiliser la méthode de Piece pour contraindre le rectangle
        double[] pos = p.contraindreRectangle(x, y, largeur, longueur);
        double nx = pos[0];
        double ny = pos[1];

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

        // Utiliser la méthode de Piece pour contraindre le rectangle
        double[] pos = p.contraindreRectangle(x, y, largeur, longueur);
        double nx = pos[0];
        double ny = pos[1];

        Meuble m = creerMeubleParType(type, nx, ny, largeur, longueur, direction);
        if (m == null)
            throw new IllegalArgumentException("Type de meuble invalide: " + type);

        projet.addMeuble(m);
        
        TypeMeuble typeEnum = TypeMeuble.fromString(type);
        if (m instanceof org.example.domain.models.meubles.MeubleAvecDrain && 
            typeEnum != null && typeEnum.aDesDrains()) {
            org.example.domain.models.meubles.MeubleAvecDrain mDrain = 
                (org.example.domain.models.meubles.MeubleAvecDrain) m;
            double centreX = nx + largeur / 2.0;
            double centreY = ny + longueur / 2.0;
            // Vérifier que le drain est dans la pièce avant de l'ajouter
            if (p.contient(new org.example.domain.models.piece.Point(centreX, centreY))) {
                mDrain.ajouterDrain(new org.example.domain.models.meubles.Drain(centreX, centreY));
            }
        }

        return toVue(m);
    }

    public IVueMeuble ajouterMeubleCentre(String type) {
        Piece p = requirePiece();
        TypeMeuble typeEnum = TypeMeuble.fromString(type);
        double[] dims = typeEnum != null 
            ? org.example.GUI.FormulaireAjoutMeuble.getDimensionsParDefaut(typeEnum)
            : new double[]{24, 24};
        double largeur = dims[0];
        double longueur = dims[1];

        // Pour les pièces irrégulières, calculer le centre du bounding box
        double x, y;
        if (p.getForme() == org.example.domain.models.piece.FormePiece.IRREGULIERE) {
            java.util.List<org.example.domain.models.piece.Point> sommets = p.getSommets();
            if (sommets != null && !sommets.isEmpty()) {
                double minX = sommets.get(0).getX();
                double maxX = sommets.get(0).getX();
                double minY = sommets.get(0).getY();
                double maxY = sommets.get(0).getY();
                for (org.example.domain.models.piece.Point pt : sommets) {
                    minX = Math.min(minX, pt.getX());
                    maxX = Math.max(maxX, pt.getX());
                    minY = Math.min(minY, pt.getY());
                    maxY = Math.max(maxY, pt.getY());
                }
                x = (minX + maxX - largeur) / 2.0;
                y = (minY + maxY - longueur) / 2.0;
            } else {
                x = 0;
                y = 0;
            }
        } else {
            x = (p.getLongueur() - largeur) / 2.0;
            y = (p.getLargeur() - longueur) / 2.0;
        }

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

        // Utiliser la méthode de Piece pour contraindre le rectangle
        double[] pos = p.contraindreRectangle(nouveauX, nouveauY, m.getLargeur(), m.getLongueur());
        double xFinal = pos[0];
        double yFinal = pos[1];

        m.setX(xFinal);
        m.setY(yFinal);

        if (m instanceof org.example.domain.models.meubles.MeubleAvecDrain) {
            org.example.domain.models.meubles.MeubleAvecDrain mDrain = 
                (org.example.domain.models.meubles.MeubleAvecDrain) m;
            double deltaX = xFinal - ancienX;
            double deltaY = yFinal - ancienY;
            
            if ((deltaX != 0 || deltaY != 0) && mDrain.aDesDrains()) {
                List<org.example.domain.models.meubles.Drain> drains = mDrain.getDrains();
                int nbDrains = drains.size();
//                for (int i = 0; i < nbDrains; i++) {
//                    org.example.domain.models.meubles.Drain d = mDrain.obtenirDrainParIndex(i);
//                    double nouveauXDrain = d.getX() + deltaX;
//                    double nouveauYDrain = d.getY() + deltaY;
//                    if (m.contientPoint(nouveauXDrain, nouveauYDrain)) {
//                        mDrain.modifierDrainParIndex(i,
//                            new org.example.domain.models.meubles.Drain(nouveauXDrain, nouveauYDrain));
//                    }
//                }
                for (int i = 0; i < nbDrains; i++) {
                    org.example.domain.models.meubles.Drain d = mDrain.obtenirDrainParIndex(i);

                    double nouveauXDrain = d.getX() + deltaX;
                    double nouveauYDrain = d.getY() + deltaY;

                    // Projeter le drain dans la zone valide (meuble + rayon du drain)
                    double rayonDrain = d.getDiametrePouces() / 2.0;
                    double[] positionProjetee = m.projeterDansZoneValideDrain(nouveauXDrain, nouveauYDrain, rayonDrain);
                    double xDrainFinal = positionProjetee[0];
                    double yDrainFinal = positionProjetee[1];

                    // Option B (alternative) utiliser modifierDrainParIndex :
                    double diam = d.getDiametrePouces();
                    org.example.domain.models.meubles.Drain nouveau =
                            new org.example.domain.models.meubles.Drain(
                                    xDrainFinal, yDrainFinal, diam);
                    mDrain.modifierDrainParIndex(i, nouveau);
                }

            }
        }
    }

    public void redimensionnerMeuble(int index, double nouvelleLargeur, double nouvelleLongueur) {
        Piece p = requirePiece();
        Meuble m = requireMeuble(index);

        if (nouvelleLargeur <= 0 || nouvelleLongueur <= 0)
            throw new IllegalArgumentException("Dimensions de meuble invalides.");

        // Pour les pièces rectangulaires, utiliser la logique simple
        if (p.getForme() == org.example.domain.models.piece.FormePiece.RECTANGULAIRE) {
            double maxLargeur  = Math.max(0, p.getLongueur() - m.getX());
            double maxLongueur = Math.max(0, p.getLargeur()  - m.getY());
            double largeurFinale = clamp(nouvelleLargeur, 1, maxLargeur);
            double longueurFinale = clamp(nouvelleLongueur, 1, maxLongueur);
            m.setLargeur(largeurFinale);
            m.setLongueur(longueurFinale);

            // Recontraindre la position après redimensionnement
            double[] pos = p.contraindreRectangle(m.getX(), m.getY(), largeurFinale, longueurFinale);
            m.setX(pos[0]);
            m.setY(pos[1]);
        } else {
            // Pour les pièces irrégulières, essayer différentes tailles et trouver la plus grande valide
            double largeurFinale = nouvelleLargeur;
            double longueurFinale = nouvelleLongueur;

            // Réduire progressivement si nécessaire jusqu'à trouver une taille valide
            double step = Math.min(nouvelleLargeur, nouvelleLongueur) / 20.0;
            while (!p.contientRectangle(m.getX(), m.getY(), largeurFinale, longueurFinale) &&
                   (largeurFinale > 1 || longueurFinale > 1)) {
                if (largeurFinale > nouvelleLargeur * 0.5) {
                    largeurFinale = Math.max(1, largeurFinale - step);
                }
                if (longueurFinale > nouvelleLongueur * 0.5) {
                    longueurFinale = Math.max(1, longueurFinale - step);
                }
                if (largeurFinale <= nouvelleLargeur * 0.5 && longueurFinale <= nouvelleLongueur * 0.5) {
                    break;
                }
            }

            // Si toujours invalide, contraindre la position aussi
            if (!p.contientRectangle(m.getX(), m.getY(), largeurFinale, longueurFinale)) {
                double[] pos = p.contraindreRectangle(m.getX(), m.getY(), largeurFinale, longueurFinale);
                m.setX(pos[0]);
                m.setY(pos[1]);
            }

            m.setLargeur(largeurFinale);
            m.setLongueur(longueurFinale);
        }
    }

    public void supprimerMeuble(int index) {
        Meuble m = requireMeuble(index);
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

    public List<org.example.domain.models.meubles.Drain> obtenirDrainsMeuble(int indexMeuble) {
        Meuble m = requireMeuble(indexMeuble);
        if (!m.aDesDrains()) {
            return Collections.emptyList();
        }
        List<org.example.domain.models.meubles.Drain> drains = m.getDrains();
        List<org.example.domain.models.meubles.Drain> copie = new ArrayList<>();
        for (org.example.domain.models.meubles.Drain d : drains) {
            copie.add(new org.example.domain.models.meubles.Drain(d));
        }
        return copie;
    }

    public void ajouterDrainMeuble(int indexMeuble, double x, double y) {
        Meuble m = requireMeuble(indexMeuble);
        if (!(m instanceof org.example.domain.models.meubles.MeubleAvecDrain)) {
            throw new IllegalArgumentException("Ce meuble ne peut pas avoir de drains.");
        }
        
        // Créer un drain temporaire pour obtenir le diamètre par défaut
        org.example.domain.models.meubles.Drain drainTemp = new org.example.domain.models.meubles.Drain(x, y);
        double rayonDrain = drainTemp.getDiametrePouces() / 2.0;

        if (!m.estDansZoneValideDrain(x, y, rayonDrain)) {
            throw new IllegalArgumentException("Le drain doit être dans la zone valide du meuble (meuble + rayon du drain).");
        }
        
        org.example.domain.models.meubles.MeubleAvecDrain mDrain = 
            (org.example.domain.models.meubles.MeubleAvecDrain) m;
        mDrain.ajouterDrain(drainTemp);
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

//    public void deplacerDrainMeuble(int indexMeuble, int indexDrain, double nouveauX, double nouveauY) {
//        Meuble m = requireMeuble(indexMeuble);
//        if (!(m instanceof org.example.domain.models.meubles.MeubleAvecDrain)) {
//            throw new IllegalArgumentException("Ce meuble ne peut pas avoir de drains.");
//        }
//
//        double minX = m.getX();
//        double maxX = m.getX() + m.getLargeur();
//        double minY = m.getY();
//        double maxY = m.getY() + m.getLongueur();
//
//        double xFinal = clamp(nouveauX, minX, maxX);
//        double yFinal = clamp(nouveauY, minY, maxY);
//
//        org.example.domain.models.meubles.MeubleAvecDrain mDrain =
//            (org.example.domain.models.meubles.MeubleAvecDrain) m;
//
//        mDrain.modifierDrainParIndex(indexDrain,
//            new org.example.domain.models.meubles.Drain(xFinal, yFinal));
//    }

//    public void deplacerDrainMeuble(int indexMeuble, int indexDrain, double nouveauX, double nouveauY) {
//        Meuble m = requireMeuble(indexMeuble);
//        if (!(m instanceof org.example.domain.models.meubles.MeubleAvecDrain)) {
//            throw new IllegalArgumentException("Ce meuble ne peut pas avoir de drains.");
//        }
//
//        double minX = m.getX();
//        double maxX = m.getX() + m.getLargeur();
//        double minY = m.getY();
//        double maxY = m.getY() + m.getLongueur();
//
//        double xFinal = clamp(nouveauX, minX, maxX);
//        double yFinal = clamp(nouveauY, minY, maxY);
//
//        org.example.domain.models.meubles.MeubleAvecDrain mDrain =
//                (org.example.domain.models.meubles.MeubleAvecDrain) m;
//
//        org.example.domain.models.meubles.Drain ancien =
//                mDrain.getDrains().get(indexDrain);
//
//        org.example.domain.models.meubles.Drain nouveau =
//                new org.example.domain.models.meubles.Drain(
//                        xFinal,
//                        yFinal,
//                        ancien.getDiametrePouces()
//                );
//
//        mDrain.modifierDrainParIndex(indexDrain, nouveau);
//    }

// Dans ton service domaine (PlanService / Domaine / etc.)

    public void deplacerDrainMeuble(int indexMeuble,
                                    int indexDrain,
                                    double nouveauX,
                                    double nouveauY) {

        Meuble m = requireMeuble(indexMeuble);
        if (!(m instanceof MeubleAvecDrain meubleAvecDrain)) {
            throw new IllegalArgumentException("Ce meuble ne peut pas avoir de drains.");
        }

        // Vérif de l’index
        java.util.List<Drain> drains = meubleAvecDrain.getDrains();
        if (indexDrain < 0 || indexDrain >= drains.size()) {
            throw new IllegalArgumentException("Index de drain invalide");
        }

        // Bornes à l’intérieur du meuble
        Drain ancien = drains.get(indexDrain);
        double rayonDrain = ancien.getDiametrePouces() / 2.0;

        // Projeter le point dans la zone valide (meuble + rayon du drain)
        double[] positionProjetee = m.projeterDansZoneValideDrain(nouveauX, nouveauY, rayonDrain);
        double xFinal = positionProjetee[0];
        double yFinal = positionProjetee[1];

        // On garde le diamètre existant
        Drain nouveau = new Drain(
                xFinal,
                yFinal,
                ancien.getDiametrePouces()
        );

        meubleAvecDrain.modifierDrainParIndex(indexDrain, nouveau);
    }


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

//    public void changerDiametreDrainMeuble(int indexMeuble, int indexDrain, double diametrePouces) {
//        // Récupérer le meuble comme dans deplacerDrainMeuble
//        Meuble m = requireMeuble(indexMeuble);
//
//        // Vérifier qu'il supporte les drains
//        if (!(m instanceof org.example.domain.models.meubles.MeubleAvecDrain)) {
//            throw new IllegalArgumentException("Ce meuble ne peut pas avoir de drains.");
//        }
//
//        org.example.domain.models.meubles.MeubleAvecDrain mDrain =
//                (org.example.domain.models.meubles.MeubleAvecDrain) m;
//
//        // Déléguer au meuble : changement de diamètre pour ce drain
//        mDrain.changerDiametreDrainParIndex(indexDrain, diametrePouces);
//    }

    public void changerDiametreDrainMeuble(int indexMeuble, int indexDrain, double diametrePouces) {
        Meuble m = requireMeuble(indexMeuble); // ou l'équivalent chez toi

        if (!(m instanceof MeubleAvecDrain meubleAvecDrain)) {
            throw new IllegalArgumentException("Ce meuble ne peut pas avoir de drains.");
        }

        java.util.List<Drain> drains = meubleAvecDrain.getDrains();

        if (indexDrain < 0 || indexDrain >= drains.size()) {
            throw new IllegalArgumentException("Index de drain invalide");
        }

        drains.get(indexDrain).setDiametrePouces(diametrePouces);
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
            // Utiliser la méthode de Piece pour contraindre le rectangle
            double[] pos = p.contraindreRectangle(m.getX(), m.getY(), m.getLargeur(), m.getLongueur());
            m.setX(pos[0]);
            m.setY(pos[1]);
        }
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static Meuble creerMeubleParType(String type, double x, double y,
                                             double largeur, double longueur,
                                             Direction direction) {
        TypeMeuble typeEnum = TypeMeuble.fromString(type);
        if (typeEnum == null) {
            return null;
        }
        
        switch (typeEnum) {
            case Armoire:
                return new Armoire(x, y, largeur, longueur, direction);
            case Placard:
                return new Placard(x, y, largeur, longueur, direction);
            case Douche:
                return new Douche(x, y, largeur, longueur, direction);
            case Toilette:
                return new Toilette(x, y, largeur, longueur, direction);
            case Bain:
                return new Bain(x, y, largeur, longueur, direction);
            case Vanite:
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
        final boolean estMeubleAvecDrain = m instanceof org.example.domain.models.meubles.MeubleAvecDrain;
        final org.example.domain.models.meubles.MeubleAvecDrain mDrain = 
            estMeubleAvecDrain ? (org.example.domain.models.meubles.MeubleAvecDrain) m : null;
        
        return new IVueMeuble() {
            @Override public double getX()        { return m.getX(); }
            @Override public double getY()        { return m.getY(); }
            @Override public double getLargeur()  { return m.getLargeur(); }
            @Override public double getLongueur() { return m.getLongueur(); }
            @Override public Direction getDirection() { return m.getDirection(); }
            @Override public String getType()     { return m.getType(); }
            @Override public boolean aDesDrains() { 
                return estMeubleAvecDrain && mDrain != null && mDrain.aDesDrains(); 
            }
            @Override public List<org.example.domain.models.meubles.Drain> getDrains() {
                if (estMeubleAvecDrain && mDrain != null) {
                    return mDrain.getDrains();
                }
                return java.util.Collections.emptyList();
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
        // La "vraie" longueur souhaitée par l'utilisateur au moment de l'ajout
        longueursNominalesElements.put(e, longueurPouces);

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

        // La nouvelle valeur devient la longueur de référence
        longueursNominalesElements.put(e, e.getLongueurMurale());
    }

    public void changerMurElementChauffant(int index, int nouveauIndexMur) {
        Piece p = requirePiece();
        ElementChauffantMur e = requireElement(index);
        e.setIndexMur(nouveauIndexMur, p);

        // On adapte la longueur à ce nouveau mur
        adapterLongueurElementChauffant(index);
    }



    /**
     * Adapte la longueur de l'élément chauffant au mur courant :
     * - si le mur est plus court que la longueur nominale -> on raccourcit
     * - si le mur est assez long -> on remet la longueur nominale.
     */
    public void adapterLongueurElementChauffant(int index) {
        Piece p = requirePiece();
        ElementChauffantMur e = requireElement(index);

        // Longueur "nominale" : celle choisie par l'utilisateur (ou la valeur actuelle par défaut)
        Double longueurNominale = longueursNominalesElements.get(e);
        if (longueurNominale == null) {
            longueurNominale = e.getLongueurMurale();
            longueursNominalesElements.put(e, longueurNominale);
        }

        java.util.List<Mur> murs = p.getMurs();
        int idxMur = e.getIndexMur();
        if (idxMur < 0 || idxMur >= murs.size()) {
            return; // mur invalide, on ne fait rien
        }

        Mur mur = murs.get(idxMur);
        Point debut = mur.getDebut();
        Point fin   = mur.getFin();

        // Longueur du mur en pouces (distance entre les deux points)
        double dx = fin.getX() - debut.getX();
        double dy = fin.getY() - debut.getY();
        double longueurMur = Math.sqrt(dx * dx + dy * dy);

        // On limite par la longueur du mur
        double longueurSouhaitee = Math.min(longueurNominale, longueurMur);

        e.setLongueurMurale(longueurSouhaitee, p);
    }


    public void supprimerElementChauffant(int index) {
        ElementChauffantMur e = requireElement(index);
        // On enlève sa longueur nominale
        longueursNominalesElements.remove(e);

        if (!projet.removeElementChauffant(index))
            throw new IndexOutOfBoundsException("Élément chauffant introuvable: " + index);
    }


    /** Trouve l’élément sous la souris (x,y en pouces) */
    public int trouverElementChauffantAu(double xPouces, double yPouces) {
        return projet.indexOfElementChauffantAu(xPouces, yPouces, requirePiece());
    }
    // ================== THERMOSTAT ==================

    /** Place le thermostat sur un mur (offset en pouces depuis le début du mur). */
    public void definirThermostatPouces(int indexMur, double offsetPouces) {
        Piece p = requirePiece();
        java.util.List<Mur> murs = p.getMurs();
        if (indexMur < 0 || indexMur >= murs.size()) {
            throw new IllegalArgumentException("Index de mur invalide: " + indexMur);
        }
        Mur mur = murs.get(indexMur);
        p.placerThermostatSurMur(mur, offsetPouces);
    }

    /** Indique s'il existe un thermostat dans la pièce actuelle. */
    public boolean aUnThermostat() {
        Piece p = requirePiece();
        return p.getThermostat() != null;
    }

    /**
     * Renvoie la position du thermostat en pouces (x,y) ou null s'il n'y en a pas.
     */
    public double[] getThermostatPositionPouces() {
        Piece p = requirePiece();
        Thermostat thermo = p.getThermostat();
        if (thermo == null) return null;
        Point pos = thermo.getPosition();
        return new double[]{pos.getX(), pos.getY()};
    }

    public void definirPositionThermostat(double xPouces, double yPouces) {
        this.thermostatX = xPouces;
        this.thermostatY = yPouces;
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
            case PIEDS_POUCES: 
                // Pour pieds et pouces, v devrait être en pouces déjà
                // Cette conversion n'est pas utilisée pour PIEDS_POUCES car c'est un format d'affichage
                return v;
            default:    return v;
        }
    }
    // ===================== FIL CHAUFFANT =====================

    public void definirFilDepuisChemin(List<NoeudGrille> chemin) {
        if (chemin == null || chemin.isEmpty()) {
            filActuel = null;
        } else {
            filActuel = new Fil(chemin);   // on accepte 1, 2, 3... nœuds
        }
    }

    public boolean etendreFil(NoeudGrille nouveauNoeud) {
        //if (nouveauNoeud == null) return false;

        // on reset le message à chaque tentative
        derniereErreurFil = null;

        // 1) Si aucun fil → on accepte le premier noeud sans règle spéciale
//        if (filActuel == null || filActuel.getChemin().isEmpty()) {
//            List<NoeudGrille> debut = new ArrayList<>();
//            debut.add(nouveauNoeud);
//            definirFilDepuisChemin(debut);
//            return true;
//        }

        // 1) Premier noeud du fil : DOIT être le thermostat
        if (filActuel == null || filActuel.getChemin().isEmpty()) {

            // Le thermostat est défini
            if (thermostatX != null && thermostatY != null) {

                // Vérifier que le clic touche le bon noeud
                double dx = nouveauNoeud.getXPouces() - thermostatX;
                double dy = nouveauNoeud.getYPouces() - thermostatY;
                double dist2 = dx*dx + dy*dy;

                if (dist2 > 0.01) { // tolérance (0.1 pouce ≈ 2 mm)
                    derniereErreurFil = "Le fil doit commencer au thermostat.";
                    return false;
                }
            }

            // OK → démarrer officiellement le fil
            List<NoeudGrille> debut = new ArrayList<>();
            debut.add(nouveauNoeud);
            definirFilDepuisChemin(debut);
            return true;
        }

        // 2) Sinon on applique les règles sur le segment (dernier -> nouveau)
        NoeudGrille dernier = filActuel.getDernier();
        if (dernier == null) {
            // sécurité : si jamais
            List<NoeudGrille> debut = new ArrayList<>();
            debut.add(nouveauNoeud);
            definirFilDepuisChemin(debut);
            return true;
        }

        // === RÈGLE 1 : pas de diagonale (même ligne OU même colonne) ===
        boolean memeColonne = dernier.getCol() == nouveauNoeud.getCol();
        boolean memeLigne   = dernier.getRow() == nouveauNoeud.getRow();

        if (!memeColonne && !memeLigne) {
            //System.out.println("Refus : mouvement diagonal interdit.");
            derniereErreurFil = "Impossible : le fil ne peut pas aller en diagonale.";
            return false;
        }

        // === RÈGLE 2 : pas de collision avec les meubles ===
        if (!estSegmentValide(dernier, nouveauNoeud)) {
            //System.out.println("Refus : segment coupe un meuble.");
            derniereErreurFil = "Impossible : le fil ne peut pas passer sous un meuble.";
            if (filActuel != null) filActuel.setValide(false);
            return false;
        }

        // === RÈGLE 3 : ne doit pas se croiser lui-même ===
        if (segmentCroiseFil(dernier, nouveauNoeud)) {
            derniereErreurFil = "Impossible : le fil ne peut pas se croiser lui-même.";
            return false;
        }

        // 3) Tout est OK → on étend le fil
        filActuel.etendre(nouveauNoeud);
        return true;
    }


    /** Retourne le fil actuel (peut être null). */
    public Fil getFil() {
        return filActuel;
    }

    /** Supprime complètement le fil. */
    public void supprimerFil() {
        filActuel = null;
    }
//    public void supprimerFil() {
//        if (modele != null) {
//            modele.supprimerFil();
//        }
//    }

    /** Y a-t-il un fil dans le projet ? */
    public boolean aUnFil() {
        return filActuel != null && !filActuel.getChemin().isEmpty();
    }
//    public boolean aUnFil() {
//        return modele != null && modele.aUnFil();
//    }

    /** Segments du fil, pratique pour l’affichage dans l’EditorPanel. */
    public java.util.List<SegmentFil> getSegmentsFil() {
        if (filActuel == null) {
            return java.util.Collections.emptyList();
        }

        java.util.List<SegmentFil> segments = new java.util.ArrayList<>();
        java.util.List<NoeudGrille> chemin = filActuel.getChemin();
        for (int i = 1; i < chemin.size(); i++) {
            NoeudGrille a = chemin.get(i - 1);
            NoeudGrille b = chemin.get(i);
            segments.add(new SegmentFil(a, b));
        }
        return java.util.Collections.unmodifiableList(segments);
    }

    public void genererGrille() {
        // version par défaut utilisée dans le constructeur
        genererGrille(3.0);
    }

    public void genererGrille(double pasPouce) {
        Piece p = requirePiece();
        // pas = 3 pouces entre intersections (tu peux changer)
        double pas = 3.0;
        Membrane membrane = new Membrane(
                pas,   // espacement entre points
                0,     // origine X
                0      // origine Y
        );
        this.grille = new Grille(membrane, p.getLongueur(), p.getLargeur());
    }


    public Grille getGrille() { return grille; }


    public boolean estSegmentValide(NoeudGrille a, NoeudGrille b) {
        if (a == null || b == null) return false;

        double ax = a.getXPouces();
        double ay = a.getYPouces();
        double bx = b.getXPouces();
        double by = b.getYPouces();

        // On récupère tous les meubles
        for (IVueMeuble vm : listerMeubles()) {
            double x = vm.getX();
            double y = vm.getY();
            double w = vm.getLargeur();
            double h = vm.getLongueur();

            if (segmentIntersecteRectangle(ax, ay, bx, by, x, y, w, h)) {
                System.out.println("Segment refuse : collision avec meuble.");
                return false;
            }
        }

        return true;
    }
    // Vérifie si un segment (A(ax,ay) -> B(bx,by)) coupe le rectangle
    // défini par (rx, ry, rw, rh)
    private boolean segmentIntersecteRectangle(double ax, double ay,
                                               double bx, double by,
                                               double rx, double ry,
                                               double rw, double rh) {
        double rx2 = rx + rw;
        double ry2 = ry + rh;

        // 1) Un des deux points est déjà dans le rectangle
        if (pointDansRectangle(ax, ay, rx, ry, rx2, ry2) ||
                pointDansRectangle(bx, by, rx, ry, rx2, ry2)) {
            return true;
        }

        // 2) Sinon, on teste l'intersection avec chacun des 4 côtés
        //   côté haut    : (rx,ry)   -> (rx2,ry)
        //   côté bas     : (rx,ry2)  -> (rx2,ry2)
        //   côté gauche  : (rx,ry)   -> (rx,ry2)
        //   côté droit   : (rx2,ry)  -> (rx2,ry2)

        if (segmentsIntersectent(ax, ay, bx, by, rx,  ry,  rx2, ry )) return true;
        if (segmentsIntersectent(ax, ay, bx, by, rx,  ry2, rx2, ry2)) return true;
        if (segmentsIntersectent(ax, ay, bx, by, rx,  ry,  rx,  ry2)) return true;
        if (segmentsIntersectent(ax, ay, bx, by, rx2, ry,  rx2, ry2)) return true;

        return false;
    }

    private boolean pointDansRectangle(double px, double py,
                                       double rx1, double ry1,
                                       double rx2, double ry2) {
        return px >= rx1 && px <= rx2 &&
                py >= ry1 && py <= ry2;
    }

    // Test standard d'intersection entre deux segments 2D
    private boolean segmentsIntersectent(double p1x, double p1y, double p2x, double p2y,
                                         double p3x, double p3y, double p4x, double p4y) {
        double d1 = orientation(p3x, p3y, p4x, p4y, p1x, p1y);
        double d2 = orientation(p3x, p3y, p4x, p4y, p2x, p2y);
        double d3 = orientation(p1x, p1y, p2x, p2y, p3x, p3y);
        double d4 = orientation(p1x, p1y, p2x, p2y, p4x, p4y);

        if (((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0)) &&
                ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0))) {
            return true;
        }

        // Cas colinéaires (on autorise l'égalité à 0)
        if (d1 == 0 && surSegment(p3x, p3y, p4x, p4y, p1x, p1y)) return true;
        if (d2 == 0 && surSegment(p3x, p3y, p4x, p4y, p2x, p2y)) return true;
        if (d3 == 0 && surSegment(p1x, p1y, p2x, p2y, p3x, p3y)) return true;
        if (d4 == 0 && surSegment(p1x, p1y, p2x, p2y, p4x, p4y)) return true;

        return false;
    }

    private double orientation(double ax, double ay,
                               double bx, double by,
                               double cx, double cy) {
        // >0 : gauche, <0 : droite, =0 : colinéaire
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
    }

    private boolean surSegment(double ax, double ay, double bx, double by,
                               double px, double py) {
        return px >= Math.min(ax, bx) && px <= Math.max(ax, bx) &&
                py >= Math.min(ay, by) && py <= Math.max(ay, by);
    }



    public void initialiserFil(double pasPouces,
                               double longueurFilPieds,
                               double distMinEntreFilsPouces) {

        // 1) On s'assure qu'il y a bien une pièce
        requirePiece(); // lève une exception si aucune pièce

        // 2) On régénère la grille avec le pas choisi
        genererGrille(pasPouces);

        // 3) On réinitialise le fil actuel (on repart à zéro)
        filActuel = null;

        // 4) Pour l'instant on ne fait rien avec longueurFilPieds et distMinEntreFilsPouces.
        //    On les utilisera plus tard pour les contraintes de chemin.
    }

    public String getDerniereErreurFil() {
        return derniereErreurFil;
    }


    /** Retourne true si le segment [a,b] intersecte un segment existant du fil. */
    private boolean segmentCroiseFil(NoeudGrille a, NoeudGrille b) {
        if (filActuel == null) return false;

        java.util.List<NoeudGrille> chemin = filActuel.getChemin();
        if (chemin.size() < 2) return false;

        double ax = a.getXPouces();
        double ay = a.getYPouces();
        double bx = b.getXPouces();
        double by = b.getYPouces();

        for (int i = 1; i < chemin.size(); i++) {
            NoeudGrille c = chemin.get(i - 1);
            NoeudGrille d = chemin.get(i);

            // on ignore les segments qui touchent le dernier point (c' est normal)
            if (c.equals(a) || d.equals(a)) {
                continue;
            }

            double cx = c.getXPouces();
            double cy = c.getYPouces();
            double dx = d.getXPouces();
            double dy = d.getYPouces();

            if (segmentsIntersectent(ax, ay, bx, by, cx, cy, dx, dy)) {
                return true;
            }
        }
        return false;
    }


    //yassine tabet
public record ThermostatDTO(
        int indexMur,       // ou id du mur
        double distanceDepuisDebut
        ) {}

    /**
     * Retourne les infos du thermostat sous forme de DTO :
     * - index du mur (0=haut,1=droit,2=bas,3=gauche)
     * - distance depuis le début du mur (en pouces)
     * Retourne null s'il n'y a pas de thermostat.
     */
    public ThermostatDTO getThermostatDTO() {
        Piece p = requirePiece();
        Thermostat thermo = p.getThermostat();
        if (thermo == null) {
            return null;
        }

        Mur murThermo = thermo.getMurAssocie();
        java.util.List<Mur> murs = p.getMurs();

        // Chercher l'index du mur
        int idxMur = -1;
        for (int i = 0; i < murs.size(); i++) {
            Mur m = murs.get(i);
            if (pointsEgaux(m.getDebut(), murThermo.getDebut())
                    && pointsEgaux(m.getFin(), murThermo.getFin())) {
                idxMur = i;
                break;
            }
        }
        if (idxMur < 0) {
            idxMur = 0;
        }

        // distance le long du mur (en supposant murs horizontaux/verticaux)
        Point debut = murThermo.getDebut();
        Point fin   = murThermo.getFin();
        Point pos   = thermo.getPosition();

        double dxMur = fin.getX() - debut.getX();
        double dyMur = fin.getY() - debut.getY();

        double distance;
        if (Math.abs(dxMur) >= Math.abs(dyMur)) {
            // mur horizontal : on suit X
            distance = Math.abs(pos.getX() - debut.getX());
        } else {
            // mur vertical : on suit Y
            distance = Math.abs(pos.getY() - debut.getY());
        }

        return new ThermostatDTO(idxMur, distance);
    }

    /** Comparaison de points avec une petite tolérance. */
    private static boolean pointsEgaux(Point a, Point b) {
        if (a == null || b == null) return false;
        double eps = 1e-6;
        return Math.abs(a.getX() - b.getX()) < eps
                && Math.abs(a.getY() - b.getY()) < eps;
    }


}
