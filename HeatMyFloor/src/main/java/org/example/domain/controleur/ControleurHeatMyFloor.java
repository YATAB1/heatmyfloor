package org.example.domain.controleur;

import org.example.domain.models.grille.*;
import org.example.domain.models.meubles.*;

import org.example.domain.models.fil.Fil;
import org.example.domain.models.fil.SegmentFil;

import org.example.domain.models.meubles.Direction;
import org.example.domain.models.meubles.Meuble;
import org.example.domain.models.piece.Piece;

import org.example.domain.models.fil.Fil;
import org.example.domain.models.fil.SegmentFil;
import org.example.domain.models.grille.NoeudGrille;
import org.example.domain.models.grille.Grille;
import org.example.domain.models.grille.Membrane;

import org.example.domain.models.meubles.Direction;
import org.example.domain.models.meubles.Meuble;
import org.example.domain.models.piece.*;
import org.example.domain.models.projet.Projet;
import org.example.domain.vue.IVueMeuble;
import org.example.domain.vue.IVuePiece;
import org.example.domain.models.chauffants.ElementChauffantMur;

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
import java.util.*;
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

    /** Supprime le thermostat de la pièce. */
    public void supprimerThermostat() {
        Piece p = requirePiece();
        p.supprimerThermostat();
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


    private double distanceMinEntreFilsPouces = 3.0;

    public void setDistanceMinEntreFilsPouces(double dist) {
        this.distanceMinEntreFilsPouces = dist;
    }

    public double getDistanceMinEntreFilsPouces() {
        return distanceMinEntreFilsPouces;
    }

    public void genererFilAutomatique(double distanceMaxPouces) {
        derniereErreurFil = null;

        if (distanceMaxPouces <= 0) {
            derniereErreurFil = "Longueur maximale invalide.";
            return;
        }
        if (grille == null) {
            derniereErreurFil = "Impossible : grille non disponible.";
            return;
        }

        // 1) thermostat obligatoire
        double[] posThermo = getThermostatPositionPouces();
        if (posThermo == null) {
            derniereErreurFil = "Impossible : aucun thermostat défini.";
            return;
        }

        // 2) noeud de départ = noeud le plus proche du thermostat, MAIS dans la pièce
        NoeudGrille depart = trouverNoeudLePlusProche(posThermo[0], posThermo[1]);
        if (depart == null) {
            derniereErreurFil = "Impossible : aucun noeud proche du thermostat.";
            return;
        }

        Piece p = requirePiece();
        if (!p.contient(new org.example.domain.models.piece.Point(depart.getXPouces(), depart.getYPouces()))) {
            derniereErreurFil = "Impossible : thermostat hors zone (pas de noeud valide).";
            return;
        }

        // 3) reset fil
        supprimerFil();

        // 4) démarrer le fil (etendreFil applique la règle thermostat)
        if (!etendreFil(depart)) {
            if (derniereErreurFil == null) derniereErreurFil = "Impossible de démarrer le fil.";
            return;
        }

        // -------------------------------------------------------
        // Anti-freeze : limite dure sur le nombre d'étapes
        // -------------------------------------------------------
        final int MAX_STEPS = Math.max(2000, grille.getNoeuds().size() * 8);
        int steps = 0;

        // visit set pour éviter de tourner en rond
        java.util.Set<String> visited = new java.util.HashSet<>();
        visited.add(depart.id());

        // direction serpentin : on essaie de balayer "globalement"
        boolean preferRight = true;
        NoeudGrille courant = depart;

        while (getLongueurFilPouces() < distanceMaxPouces) {
            steps++;
            if (steps > MAX_STEPS) {
                derniereErreurFil = "Auto: arrêt sécurité (boucle trop longue).";
                return;
            }

            // 1) récupérer voisins (graphe officiel)
            java.util.List<NoeudGrille> voisins = grille.voisins(courant);
            if (voisins == null || voisins.isEmpty()) {
                derniereErreurFil = "Auto: plus de voisins.";
                return;
            }

            // 2) filtrer voisins autorisés + non visités
            java.util.List<NoeudGrille> candidats = new java.util.ArrayList<>();
            for (NoeudGrille v : voisins) {
                if (v == null) continue;

                // doit être dans la pièce
                if (!p.contient(new org.example.domain.models.piece.Point(v.getXPouces(), v.getYPouces()))) continue;

                // éviter tourner en rond
                if (visited.contains(v.id())) continue;

                // éviter segments invalides (meubles)
                if (!estSegmentValide(courant, v)) continue;

                // respecter longueur max (petit check local)
                double segLen = Math.abs(v.getXPouces() - courant.getXPouces()) + Math.abs(v.getYPouces() - courant.getYPouces());
                if (getLongueurFilPouces() + segLen > distanceMaxPouces) continue;

                candidats.add(v);
            }

            if (candidats.isEmpty()) {
                // plus rien de possible : on arrête proprement (pas un crash)
                derniereErreurFil = "Auto: bloqué (aucun mouvement possible).";
                return;
            }

            // 3) choix du candidat : heuristique simple pour “balayer”
            NoeudGrille choisi = candidats.get(0);
            double bestScore = Double.NEGATIVE_INFINITY;

            for (NoeudGrille v : candidats) {
                // score = préférence direction + éviter coller sur place
                double dx = v.getXPouces() - courant.getXPouces();
                double dy = v.getYPouces() - courant.getYPouces();

                // encourage horizontal selon preferRight, sinon vertical
                double score = 0.0;
                if (Math.abs(dx) > Math.abs(dy)) {
                    // horizontal
                    score += (preferRight ? dx : -dx) * 10.0;
                } else {
                    // vertical -> petit bonus pour continuer avancer
                    score += dy * 2.0;
                }

                if (score > bestScore) {
                    bestScore = score;
                    choisi = v;
                }
            }

            // 4) appliquer
            boolean ok = etendreFil(choisi);
            if (!ok) {
                // si etendreFil refuse : stop proprement (évite boucle infinie)
                if (derniereErreurFil == null) derniereErreurFil = "Auto: segment refusé.";
                return;
            }

            visited.add(choisi.id());
            courant = choisi;

            // petit switch de préférence pour donner l'effet serpentin
            // (quand on se déplace verticalement, on flip)
            if (choisi.getRow() != depart.getRow() && (courant.getCol() == depart.getCol())) {
                preferRight = !preferRight;
            }
        }
    }

//    public void genererFilAutomatique(double distanceMaxPouces) {
//        derniereErreurFil = null;
//
//        if (distanceMaxPouces <= 0) {
//            derniereErreurFil = "Longueur maximale invalide.";
//            return;
//        }
//        if (grille == null) {
//            derniereErreurFil = "Impossible : grille non disponible.";
//            return;
//        }
//
//        // thermostat obligatoire
//        double[] posThermo = getThermostatPositionPouces();
//        if (posThermo == null) {
//            derniereErreurFil = "Impossible : aucun thermostat défini.";
//            return;
//        }
//
//        // IMPORTANT : on part du noeud de grille le plus proche du thermostat
//        NoeudGrille depart = trouverNoeudLePlusProche(posThermo[0], posThermo[1]);
//        if (depart == null || !noeudAutorise(depart)) {
//            derniereErreurFil = "Impossible : thermostat invalide (hors zone).";
//            return;
//        }
//
//        // reset fil
//        supprimerFil();
//
//        // démarrer le fil
//        if (!etendreFil(depart)) {
//            if (derniereErreurFil == null) derniereErreurFil = "Impossible de démarrer le fil.";
//            return;
//        }
//
//        // --- Préparer la liste de "cibles" à visiter en serpentin ---
//        int minRow = Integer.MAX_VALUE, maxRow = Integer.MIN_VALUE;
//        int minCol = Integer.MAX_VALUE, maxCol = Integer.MIN_VALUE;
//
//        for (NoeudGrille n : grille.getNoeuds()) {
//            if (!noeudAutorise(n)) continue;
//            minRow = Math.min(minRow, n.getRow());
//            maxRow = Math.max(maxRow, n.getRow());
//            minCol = Math.min(minCol, n.getCol());
//            maxCol = Math.max(maxCol, n.getCol());
//        }
//
//        if (minRow == Integer.MAX_VALUE) {
//            derniereErreurFil = "Auto: aucun noeud autorisé dans la pièce.";
//            return;
//        }
//
//        // respect distance min entre fils => saut de rangées
//        double pas = grille.getMembrane().getPasIntersectionsPouces();
//        int stepRows = Math.max(1, (int) Math.ceil(getDistanceMinEntreFilsPouces() / pas));
//
//        List<NoeudGrille> cibles = new ArrayList<>();
//        boolean versDroite = true;
//
//        for (int r = minRow; r <= maxRow; r += stepRows) {
//            List<NoeudGrille> ligne = new ArrayList<>();
//
//            for (NoeudGrille n : grille.getNoeuds()) {
//                if (n.getRow() == r && noeudAutorise(n)) {
//                    ligne.add(n);
//                }
//            }
//
//            if (ligne.isEmpty()) continue;
//
//            ligne.sort(Comparator.comparingInt(NoeudGrille::getCol));
//            if (!versDroite) Collections.reverse(ligne);
//
//            cibles.addAll(ligne);
//            versDroite = !versDroite;
//        }
//
//        // --- Visiter toutes les cibles en rejoignant via BFS (grille.voisins) ---
//        NoeudGrille courant = filActuel.getDernier();
//
//        for (NoeudGrille cible : cibles) {
//            if (getLongueurFilPouces() >= distanceMaxPouces) return;
//            if (cible == null) continue;
//            if (cible.equals(courant)) continue;
//
//            if (!rejoindreNoeud(courant, cible, distanceMaxPouces)) {
//                if (derniereErreurFil == null) {
//                    derniereErreurFil = "Auto: bloqué (obstacle, intersection ou limite).";
//                }
//                return;
//            }
//
//            courant = filActuel.getDernier();
//        }
//    }

    private java.util.List<java.util.List<NoeudGrille>> splitEnRunsContigus(java.util.List<NoeudGrille> sortedByCol) {
        java.util.List<java.util.List<NoeudGrille>> runs = new java.util.ArrayList<>();
        java.util.List<NoeudGrille> current = new java.util.ArrayList<>();

        for (NoeudGrille n : sortedByCol) {
            if (current.isEmpty()) {
                current.add(n);
                continue;
            }
            NoeudGrille last = current.get(current.size() - 1);
            if (n.getCol() == last.getCol() + 1) {
                current.add(n);
            } else {
                runs.add(current);
                current = new java.util.ArrayList<>();
                current.add(n);
            }
        }
        if (!current.isEmpty()) runs.add(current);
        return runs;
    }

    private java.util.List<NoeudGrille> bfsCheminAutorise(NoeudGrille start, NoeudGrille goal) {
        if (start == null || goal == null) return null;
        if (start.equals(goal)) return java.util.List.of(start);

        java.util.ArrayDeque<NoeudGrille> q = new java.util.ArrayDeque<>();
        java.util.Map<String, String> parent = new java.util.HashMap<>();
        java.util.Map<String, NoeudGrille> nodeById = new java.util.HashMap<>();

        // index rapide
        for (NoeudGrille n : grille.getNoeuds()) nodeById.put(n.id(), n);

        q.add(start);
        parent.put(start.id(), null);

        while (!q.isEmpty()) {
            NoeudGrille cur = q.poll();
            if (cur.equals(goal)) break;

            for (NoeudGrille v : grille.voisins(cur)) {
                if (v == null) continue;
                if (!noeudAutorise(v)) continue;

                // IMPORTANT: on évite de repasser sur le fil déjà tracé (sinon intersections / collisions)
                // => on bloque les noeuds déjà dans le chemin du fil
                if (filActuel != null && filActuel.getChemin() != null && contientNoeudFil(v)) continue;

                String vid = v.id();
                if (parent.containsKey(vid)) continue;

                parent.put(vid, cur.id());
                q.add(v);
            }
        }

        if (!parent.containsKey(goal.id())) return null;

        java.util.LinkedList<NoeudGrille> path = new java.util.LinkedList<>();
        String cur = goal.id();
        while (cur != null) {
            NoeudGrille n = nodeById.get(cur);
            if (n == null) break;
            path.addFirst(n);
            cur = parent.get(cur);
        }
        return path;
    }
    private boolean contientNoeudFil(NoeudGrille n) {
        if (filActuel == null || filActuel.getChemin() == null) return false;
        for (NoeudGrille x : filActuel.getChemin()) {
            if (x != null && x.equals(n)) return true;
        }
        return false;
    }
    private boolean noeudAutorise(NoeudGrille n) {
        if (n == null) return false;

        Piece p = requirePiece();
        double x = n.getXPouces();
        double y = n.getYPouces();

        // dans la pièce
        if (!p.contient(new org.example.domain.models.piece.Point(x, y))) return false;

        // (optionnel) éviter les noeuds sous meubles : on n’a pas estSousMeuble chez toi,
        // donc on laisse l’étape suivante (estSegmentValide) gérer les obstacles.
        return true;
    }

    private boolean peutAjouterSegment(NoeudGrille a, NoeudGrille b, double distanceMaxPouces) {
        if (a == null || b == null) return false;

        double pas = grille.getMembrane().getPasIntersectionsPouces();
        double nextLen = getLongueurFilPouces() + pas; // chaque mouvement voisin ajoute ~pas

        return nextLen <= distanceMaxPouces;
    }

    private String reasonOrDefault() {
        return (derniereErreurFil != null) ? derniereErreurFil : "règle";
    }

    /**
     * Rejoint une cible en utilisant uniquement des pas voisins existants (vertical puis horizontal).
     * (Simple et suffisant pour votre grille orthogonale.)
     */
    private boolean rejoindreNoeudParVoisins(NoeudGrille start,
                                             NoeudGrille cible,
                                             Map<String, NoeudGrille> map,
                                             double distanceMaxPouces) {

        NoeudGrille courant = start;

        // d'abord: aligner en row (vertical)
        while (courant.getRow() != cible.getRow()) {
            if (getLongueurFilPouces() >= distanceMaxPouces) return false;

            int dir = (cible.getRow() > courant.getRow()) ? 1 : -1;
            NoeudGrille next = map.get(courant.getCol() + ":" + (courant.getRow() + dir));
            if (next == null) return false;

            if (!peutAjouterSegment(courant, next, distanceMaxPouces)) return false;
            if (!etendreFil(next)) return false;

            courant = next;
        }

        // ensuite: aligner en col (horizontal)
        while (courant.getCol() != cible.getCol()) {
            if (getLongueurFilPouces() >= distanceMaxPouces) return false;

            int dir = (cible.getCol() > courant.getCol()) ? 1 : -1;
            NoeudGrille next = map.get((courant.getCol() + dir) + ":" + courant.getRow());
            if (next == null) return false;

            if (!peutAjouterSegment(courant, next, distanceMaxPouces)) return false;
            if (!etendreFil(next)) return false;

            courant = next;
        }

        return true;
    }

    private boolean rejoindreNoeud(NoeudGrille depart, NoeudGrille cible, double distanceMaxPouces) {
        if (depart == null || cible == null) return false;
        if (depart.equals(cible)) return true;
        if (grille == null) return false;

        // BFS sur le graphe de la grille
        ArrayDeque<NoeudGrille> q = new ArrayDeque<>();
        HashMap<NoeudGrille, NoeudGrille> prev = new HashMap<>();
        HashSet<NoeudGrille> visited = new HashSet<>();

        q.add(depart);
        visited.add(depart);

        boolean found = false;

        while (!q.isEmpty() && !found) {
            NoeudGrille cur = q.removeFirst();

            for (NoeudGrille v : grille.voisins(cur)) {
                if (v == null) continue;
                if (visited.contains(v)) continue;
                if (!noeudAutorise(v)) continue;

                visited.add(v);
                prev.put(v, cur);

                if (v.equals(cible)) {
                    found = true;
                    break;
                }
                q.addLast(v);
            }
        }

        if (!found) {
            derniereErreurFil = "Auto: impossible de rejoindre une zone (grille fragmentée).";
            return false;
        }

        // reconstruire le chemin depart -> cible
        ArrayList<NoeudGrille> path = new ArrayList<>();
        NoeudGrille cur = cible;
        path.add(cur);

        while (!cur.equals(depart)) {
            cur = prev.get(cur);
            if (cur == null) {
                derniereErreurFil = "Auto: chemin introuvable (erreur interne).";
                return false;
            }
            path.add(cur);
        }

        Collections.reverse(path);

        // appliquer le chemin pas à pas (en respectant TES règles via etendreFil)
        NoeudGrille courant = depart;

        for (int i = 1; i < path.size(); i++) {
            if (getLongueurFilPouces() >= distanceMaxPouces) return true;

            NoeudGrille next = path.get(i);

            if (!peutAjouterSegment(courant, next, distanceMaxPouces)) {
                // peutAjouterSegment met souvent derniereErreurFil lui-même
                if (derniereErreurFil == null) {
                    derniereErreurFil = "Auto: segment refusé (contrainte).";
                }
                return false;
            }

            if (!etendreFil(next)) {
                if (derniereErreurFil == null) {
                    derniereErreurFil = "Auto: impossible d'étendre le fil.";
                }
                return false;
            }

            courant = next;
        }

        return true;
    }



    /**
     * BFS sur la grille (voisins) pour aller de start à goal en avançant par pas de 1.
     * - reste dans la pièce
     * - évite les noeuds déjà utilisés par le fil
     * - évite les segments qui passent sous meuble (estSegmentValide)
     */
    private java.util.List<NoeudGrille> bfsChemin(NoeudGrille start,
                                                  NoeudGrille goal,
                                                  java.util.Map<String, NoeudGrille> map,
                                                  java.util.Set<String> interdit) {

        java.util.ArrayDeque<NoeudGrille> q = new java.util.ArrayDeque<>();
        java.util.Map<String, String> parent = new java.util.HashMap<>();
        java.util.Set<String> seen = new java.util.HashSet<>();

        q.add(start);
        seen.add(start.id());
        parent.put(start.id(), null);

        int[] dc = new int[]{1, -1, 0, 0};
        int[] dr = new int[]{0, 0, 1, -1};

        while (!q.isEmpty()) {
            NoeudGrille cur = q.removeFirst();
            if (cur.equals(goal)) break;

            for (int k = 0; k < 4; k++) {
                int nc = cur.getCol() + dc[k];
                int nr = cur.getRow() + dr[k];
                NoeudGrille v = map.get(nc + ":" + nr);
                if (v == null) continue;

                // doit être dans la zone autorisée
                if (!noeudAutorise(v)) continue;

                // interdit = déjà dans le fil (mais on autorise le goal)
                if (interdit != null && interdit.contains(v.id()) && !v.equals(goal)) continue;

                if (seen.add(v.id())) {
                    parent.put(v.id(), cur.id());
                    q.addLast(v);
                }
            }
        }

        if (!parent.containsKey(goal.id())) return null;

        // reconstruire le chemin
        java.util.LinkedList<NoeudGrille> path = new java.util.LinkedList<>();
        String curId = goal.id();
        while (curId != null) {
            NoeudGrille n = map.get(curId);
            if (n == null && start.id().equals(curId)) n = start;
            path.addFirst(n);
            curId = parent.get(curId);
        }
        return path;
    }


    /**
     * Rejoint la cible en se déplaçant en voisins (d’abord vertical puis horizontal),
     * tout en respectant les règles via etendreFil().
     */
    private boolean rejoindreNoeud(NoeudGrille start,
                                   NoeudGrille goal,
                                   java.util.Map<String, NoeudGrille> map,
                                   double distanceMaxPouces) {

        if (start == null || goal == null) return false;

        // noeuds interdits = tous les noeuds déjà utilisés par le fil (évite repasser dessus)
        java.util.Set<String> interdit = new java.util.HashSet<>();
        if (filActuel != null) {
            for (NoeudGrille n : filActuel.getChemin()) {
                interdit.add(n.id());
            }
        }

        java.util.List<NoeudGrille> chemin = bfsChemin(start, goal, map, interdit);
        if (chemin == null || chemin.size() < 2) return false;

        // on applique le chemin (en sautant start)
        for (int i = 1; i < chemin.size(); i++) {
            NoeudGrille next = chemin.get(i);

            if (!peutAjouterSegment(filActuel.getDernier(), next, distanceMaxPouces)) {
                // stop ce chemin seulement
                return false;
            }
            if (!etendreFil(next)) {
                return false;
            }

            if (getLongueurFilPouces() >= distanceMaxPouces) return true;
        }

        return true;
    }



    /** Longueur actuelle du fil (pouces). */
    private double getLongueurFilPouces() {
        if (filActuel == null || filActuel.getChemin() == null) return 0.0;
        double sum = 0.0;
        java.util.List<NoeudGrille> ch = filActuel.getChemin();
        for (int i = 1; i < ch.size(); i++) {
            double dx = ch.get(i).getXPouces() - ch.get(i - 1).getXPouces();
            double dy = ch.get(i).getYPouces() - ch.get(i - 1).getYPouces();
            sum += Math.sqrt(dx*dx + dy*dy);
        }
        return sum;
    }




    /** Trouver le noeud de grille le plus proche d'une position (x,y en pouces). */
    private NoeudGrille trouverNoeudLePlusProche(Grille g, double x, double y) {
        NoeudGrille best = null;
        double bestD2 = Double.POSITIVE_INFINITY;

        for (NoeudGrille n : g.getNoeuds()) {
            double dx = n.getXPouces() - x;
            double dy = n.getYPouces() - y;
            double d2 = dx*dx + dy*dy;
            if (d2 < bestD2) {
                bestD2 = d2;
                best = n;
            }
        }
        return best;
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

        derniereErreurFil = null;

        if (grille == null) {
            derniereErreurFil = "Impossible : grille non initialisée.";
            return false;
        }

        // ===== CAS 1 : démarrage du fil =====
        if (filActuel == null || filActuel.getChemin().isEmpty()) {

            Piece p = requirePiece();
            Thermostat thermo = p.getThermostat();
            if (thermo == null) {
                derniereErreurFil = "Impossible : aucun thermostat.";
                return false;
            }

            // 🔥 FORCER le noeud de départ = thermostat
            grille.setThermostatNode(
                    thermo.getPosition().getX(),
                    thermo.getPosition().getY()
            );

            NoeudThermostat nt = grille.getNoeudThermostat();
            if (nt == null) {
                derniereErreurFil = "Erreur interne : noeud thermostat absent.";
                return false;
            }

            List<NoeudGrille> debut = new ArrayList<>();
            debut.add(nt);
            definirFilDepuisChemin(debut);

            return true;
        }

        // ===== CAS 2 : extension normale =====
        NoeudGrille dernier = filActuel.getDernier();

        boolean memeCol = dernier.getCol() == nouveauNoeud.getCol();
        boolean memeRow = dernier.getRow() == nouveauNoeud.getRow();

        if (!(dernier instanceof NoeudThermostat) && !memeCol && !memeRow) {
            derniereErreurFil = "Impossible : pas de diagonale.";
            return false;
        }

        if (!estSegmentValide(dernier, nouveauNoeud)) {
            derniereErreurFil = "Impossible : segment invalide.";
            return false;
        }

        if (segmentCroiseFil(dernier, nouveauNoeud)) {
            derniereErreurFil = "Impossible : auto-intersection.";
            return false;
        }

        filActuel.etendre(nouveauNoeud);
        return true;
    }


    private NoeudGrille trouverNoeudLePlusProche(double xPouces, double yPouces) {
        if (grille == null) return null;

        Piece p = requirePiece();

        NoeudGrille best = null;
        double bestD2 = Double.POSITIVE_INFINITY;

        for (NoeudGrille n : grille.getNoeuds()) {
            double nx = n.getXPouces(), ny = n.getYPouces();
            if (!p.contient(new org.example.domain.models.piece.Point(nx, ny))) continue;
            double dx = n.getXPouces() - xPouces;
            double dy = n.getYPouces() - yPouces;
            double d2 = dx*dx + dy*dy;
            if (d2 < bestD2) {
                bestD2 = d2;
                best = n;
            }
        }
        return best;
    }

    /** Retourne le fil actuel (peut être null). */
    public Fil getFil() {
        return filActuel;
    }

    /** Supprime complètement le fil. */
    public void supprimerFil() {
        filActuel = null;
    }

    /** Y a-t-il un fil dans le projet ? */
    public boolean aUnFil() {
        return filActuel != null && !filActuel.getChemin().isEmpty();
    }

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


    public static final double PAS_GRILLE_DEFAUT = 3.0;

    public void genererGrille() {
        genererGrille(PAS_GRILLE_DEFAUT);
        }

    public void genererGrille(double pas) {
        Piece p = requirePiece();

        double minX = 0, minY = 0, maxX = p.getLongueur(), maxY = p.getLargeur();

        // Si irrégulière → bounding box des sommets
        if (p.getSommets() != null && p.getSommets().size() >= 3) {
            minX = Double.POSITIVE_INFINITY;
            minY = Double.POSITIVE_INFINITY;
            maxX = Double.NEGATIVE_INFINITY;
            maxY = Double.NEGATIVE_INFINITY;

            for (org.example.domain.models.piece.Point s : p.getSommets()) {
                minX = Math.min(minX, s.getX());
                minY = Math.min(minY, s.getY());
                maxX = Math.max(maxX, s.getX());
                maxY = Math.max(maxY, s.getY());
            }
        }

        double largeurBB = maxX - minX;
        double hauteurBB = maxY - minY;

        Membrane membrane = new Membrane(pas, minX, minY);
        this.grille = new Grille(membrane, largeurBB, hauteurBB);
    }

    public Grille getGrille() { return grille; }

    public Piece getPieceReelle() {
        return projet.getPiece();
    }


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


    private boolean segmentCroiseFil(NoeudGrille a, NoeudGrille b) {
        if (filActuel == null) return false;

        java.util.List<NoeudGrille> chemin = filActuel.getChemin();
        if (chemin == null || chemin.size() < 2) return false;

        // 0) Interdit de repasser sur un noeud déjà présent (auto-intersection par noeud)
        // (sauf "a" qui est forcément déjà dedans)
        for (NoeudGrille n : chemin) {
            if (n.equals(b)) return true;
        }

        double ax = a.getXPouces(), ay = a.getYPouces();
        double bx = b.getXPouces(), by = b.getYPouces();

        // Le dernier segment du fil existant (adjacent à "a") : on l’ignore seulement lui
        NoeudGrille prev = chemin.get(chemin.size() - 2);
        NoeudGrille last = chemin.get(chemin.size() - 1);

        for (int i = 1; i < chemin.size(); i++) {
            NoeudGrille c = chemin.get(i - 1);
            NoeudGrille d = chemin.get(i);

            // 1) ignorer uniquement le segment adjacent au point "a" (dernier segment du fil)
            if ((c.equals(prev) && d.equals(last)) || (c.equals(last) && d.equals(prev))) {
                continue;
            }

            double cx = c.getXPouces(), cy = c.getYPouces();
            double dx = d.getXPouces(), dy = d.getYPouces();

            if (segmentsIntersectent(ax, ay, bx, by, cx, cy, dx, dy)) {
                return true;
            }
        }

        return false;
    }



    public record ThermostatDTO(
        int indexMur,       // ou id du mur
        double distanceDepuisDebut
        ) {}

    public boolean aThermostat() {
        Piece p = requirePiece();
        return p.getThermostat() != null;
    }

    public org.example.domain.models.piece.Point getThermostatPosition() {
        Piece p = requirePiece();
        Thermostat t = p.getThermostat();
        return (t == null) ? null : t.getPosition();
    }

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

    public NoeudGrille getNoeudThermostat() {
        if (grille == null) return null;

        org.example.domain.models.piece.Point pos = getThermostatPosition();
        if (pos == null) return null;

        NoeudGrille best = null;
        double bestD2 = Double.POSITIVE_INFINITY;

        for (NoeudGrille n : grille.getNoeuds()) {
            double dx = n.getXPouces() - pos.getX();
            double dy = n.getYPouces() - pos.getY();
            double d2 = dx*dx + dy*dy;
            if (d2 < bestD2) {
                bestD2 = d2;
                best = n;
            }
        }
        return best;
    }

    public Thermostat getThermostat() {
        Piece p = requirePiece();
        return p.getThermostat();
    }

    public org.example.domain.models.piece.Point getCentrePiecePouces() {
        org.example.domain.models.piece.Piece p = requirePiece();

        // Rectangulaire : facile
        if (p.getForme() == org.example.domain.models.piece.FormePiece.RECTANGULAIRE) {
            return new org.example.domain.models.piece.Point(p.getLongueur() / 2.0, p.getLargeur() / 2.0);
        }

        // Irrégulière : centre = moyenne des sommets (bon enough pour choisir la normale "intérieure")
        var sommets = p.getSommets();
        if (sommets == null || sommets.isEmpty()) {
            return new org.example.domain.models.piece.Point(p.getLongueur() / 2.0, p.getLargeur() / 2.0);
        }

        double sx = 0, sy = 0;
        for (var s : sommets) {
            sx += s.getX();
            sy += s.getY();
        }
        return new org.example.domain.models.piece.Point(sx / sommets.size(), sy / sommets.size());
    }



    /** Comparaison de points avec une petite tolérance. */
    private static boolean pointsEgaux(Point a, Point b) {
        if (a == null || b == null) return false;
        double eps = 1e-6;
        return Math.abs(a.getX() - b.getX()) < eps
                && Math.abs(a.getY() - b.getY()) < eps;
    }


}
 