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


//    public void genererFilAutomatique(double distanceMaxPouces) {
//    derniereErreurFil = null;
//
//    if (distanceMaxPouces <= 0) {
//        derniereErreurFil = "Longueur maximale invalide.";
//        return;
//    }
//    if (grille == null) {
//        derniereErreurFil = "Impossible : grille non disponible.";
//        return;
//    }
//
//    // 1) thermostat obligatoire
//    double[] posThermo = getThermostatPositionPouces();
//    if (posThermo == null) {
//        derniereErreurFil = "Impossible : aucun thermostat défini.";
//        return;
//    }
//
//    // 2) noeud de départ = noeud le plus proche du thermostat
//    NoeudGrille depart = trouverNoeudLePlusProche(posThermo[0], posThermo[1]);
//    if (depart == null) {
//        derniereErreurFil = "Impossible : aucun noeud proche du thermostat.";
//        return;
//    }
//
//    // 3) reset fil puis démarrage (etendreFil impose le départ thermostat)
//    supprimerFil();
//
//    if (!etendreFil(depart)) {
//        if (derniereErreurFil == null) derniereErreurFil = "Impossible de démarrer le fil.";
//        return;
//    }
//
//    Piece piece = requirePiece();
//
//    // 4) construire la liste des cibles (serpentin) = tous les noeuds DANS la pièce
//    java.util.List<NoeudGrille> noeudsDansPiece = new java.util.ArrayList<>();
//    for (NoeudGrille n : grille.getNoeuds()) {
//        if (piece.contient(new org.example.domain.models.piece.Point(n.getXPouces(), n.getYPouces()))) {
//            noeudsDansPiece.add(n);
//        }
//    }
//    if (noeudsDansPiece.isEmpty()) {
//        derniereErreurFil = "Auto: aucun noeud dans la pièce.";
//        return;
//    }
//
//    // 5) Tri par rangée puis serpentin
//    noeudsDansPiece.sort((a, b) -> {
//        int r = Integer.compare(a.getRow(), b.getRow());
//        if (r != 0) return r;
//        return Integer.compare(a.getCol(), b.getCol());
//    });
//
//    java.util.List<NoeudGrille> cibles = new java.util.ArrayList<>(noeudsDansPiece.size());
//    int i = 0;
//    while (i < noeudsDansPiece.size()) {
//        int row = noeudsDansPiece.get(i).getRow();
//
//        java.util.List<NoeudGrille> ligne = new java.util.ArrayList<>();
//        while (i < noeudsDansPiece.size() && noeudsDansPiece.get(i).getRow() == row) {
//            ligne.add(noeudsDansPiece.get(i));
//            i++;
//        }
//
//        // serpentin: une ligne sur deux inversée
//        if ((row % 2) == 1) java.util.Collections.reverse(ligne);
//        cibles.addAll(ligne);
//    }
//
//    // 6) on évite de repasser sur les mêmes noeuds (sinon auto-intersection probable)
//    java.util.Set<String> dejaDansFil = new java.util.HashSet<>();
//    dejaDansFil.add(depart.id());
//
//    NoeudGrille courant = depart;
//
//    // 7) pour chaque cible, BFS sur la grille (voisins) + on étend le fil pas à pas
//    for (NoeudGrille cible : cibles) {
//        if (getLongueurFilPouces() >= distanceMaxPouces) return;
//
//        if (dejaDansFil.contains(cible.id())) continue;
//        if (cible.equals(courant)) continue;
//
//        java.util.List<NoeudGrille> chemin = bfsChemin(courant, cible, piece, dejaDansFil);
//        if (chemin == null || chemin.size() < 2) {
//            // pas grave: on skip cette cible
//            continue;
//        }
//
//        // chemin contient [courant, ..., cible]
//        for (int k = 1; k < chemin.size(); k++) {
//            if (getLongueurFilPouces() >= distanceMaxPouces) return;
//
//            NoeudGrille step = chemin.get(k);
//
//            // etendreFil revalide tout (diagonale, meuble, auto-intersection)
//            if (!etendreFil(step)) {
//                // si ça bloque, on arrête l’auto ici (sinon ça peut boucler bizarrement)
//                if (derniereErreurFil == null) derniereErreurFil = "Auto: bloqué (obstacle ou auto-intersection).";
//                return;
//            }
//
//            dejaDansFil.add(step.id());
//            courant = step;
//        }
//    }
//}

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

        // thermostat obligatoire
        double[] posThermo = getThermostatPositionPouces();
        if (posThermo == null) {
            derniereErreurFil = "Impossible : aucun thermostat défini.";
            return;
        }

        // noeud de départ proche du thermostat
        NoeudGrille depart = trouverNoeudLePlusProche(posThermo[0], posThermo[1]);
        if (depart == null) {
            derniereErreurFil = "Impossible : aucun noeud proche du thermostat.";
            return;
        }

        // reset fil
        supprimerFil();

        // démarrer officiellement (ton etendreFil vérifie thermostat)
        if (!etendreFil(depart)) {
            if (derniereErreurFil == null) derniereErreurFil = "Impossible de démarrer le fil.";
            return;
        }

        // index rapide + bornes de la bbox des noeuds autorisés (dans la pièce + pas sous meubles)
        java.util.Map<String, NoeudGrille> map = new java.util.HashMap<>();
        int minRow = Integer.MAX_VALUE, maxRow = Integer.MIN_VALUE;
        int minCol = Integer.MAX_VALUE, maxCol = Integer.MIN_VALUE;

        for (NoeudGrille n : grille.getNoeuds()) {
            map.put(n.id(), n);

            if (!noeudAutorise(n)) continue;

            minRow = Math.min(minRow, n.getRow());
            maxRow = Math.max(maxRow, n.getRow());
            minCol = Math.min(minCol, n.getCol());
            maxCol = Math.max(maxCol, n.getCol());
        }

        if (minRow == Integer.MAX_VALUE) {
            derniereErreurFil = "Auto: aucun noeud autorisé dans la pièce.";
            return;
        }

        // distance min entre "lignes" (si tu n'en as pas, mets 0 ou 1 pas)
        double pas = grille.getMembrane().getPasIntersectionsPouces();
        double distMin = getDistanceMinEntreFilsPouces();   // si tu n'utilises pas ça → retourne 0
        int stepRows = Math.max(1, (int) Math.ceil(distMin / pas));

        NoeudGrille courant = filActuel.getDernier();
        boolean versDroite = true;

        // On balaie les rangées de la bbox
        for (int r = minRow; r <= maxRow; r += stepRows) {

            // Construire la liste des noeuds autorisés de cette rangée
            java.util.List<NoeudGrille> ligne = new java.util.ArrayList<>();
            for (int c = minCol; c <= maxCol; c++) {
                NoeudGrille n = map.get(c + ":" + r);
                if (n != null && noeudAutorise(n)) {
                    ligne.add(n);
                }
            }
            if (ligne.isEmpty()) continue;

            // ordre serpentin
            if (!versDroite) java.util.Collections.reverse(ligne);

            // Pour chaque noeud cible de la ligne : on essaie de le rejoindre
            for (NoeudGrille cible : ligne) {

                if (getLongueurFilPouces() >= distanceMaxPouces) return;

                // déjà sur cible
                if (courant.equals(cible)) continue;

                boolean ok = rejoindreNoeud(courant, cible, map, distanceMaxPouces);

                if (!ok) {
                    // IMPORTANT : on n'arrête pas toute la génération
                    // On continue simplement avec la prochaine cible
                    if (derniereErreurFil == null) {
                        derniereErreurFil = "Auto: certaines zones sont inaccessibles (obstacle/auto-intersection).";
                    }
                    continue;
                }

                courant = filActuel.getDernier();
            }

            versDroite = !versDroite;
        }
    }


    /**
     * BFS sur la grille (voisins) pour aller de start à goal en avançant par pas de 1.
     * - reste dans la pièce
     * - évite les noeuds déjà utilisés par le fil
     * - évite les segments qui passent sous meuble (estSegmentValide)
     */
//    private java.util.List<NoeudGrille> bfsChemin(NoeudGrille start,
//                                                  NoeudGrille goal,
//                                                  Piece piece,
//                                                  java.util.Set<String> interdit) {
//
//        java.util.ArrayDeque<NoeudGrille> q = new java.util.ArrayDeque<>();
//        java.util.Map<String, String> parent = new java.util.HashMap<>(); // childId -> parentId
//        java.util.Map<String, NoeudGrille> byId = new java.util.HashMap<>();
//
//        // petit index local (pour reconstruire facilement)
//        for (NoeudGrille n : grille.getNoeuds()) byId.put(n.id(), n);
//
//        q.add(start);
//        parent.put(start.id(), null);
//
//        while (!q.isEmpty()) {
//            NoeudGrille cur = q.removeFirst();
//            if (cur.equals(goal)) break;
//
//            for (NoeudGrille v : grille.voisins(cur)) {
//                if (v == null) continue;
//
//                if (parent.containsKey(v.id())) continue;          // déjà visité BFS
//                if (interdit.contains(v.id()) && !v.equals(goal)) continue; // évite repasser sur fil existant
//
//                // doit rester dans la pièce
//                if (!piece.contient(new org.example.domain.models.piece.Point(v.getXPouces(), v.getYPouces()))) continue;
//
//                // segment cur->v doit être valide (meubles)
//                if (!estSegmentValide(cur, v)) continue;
//
//                parent.put(v.id(), cur.id());
//                q.addLast(v);
//            }
//        }
//
//        if (!parent.containsKey(goal.id())) return null;
//
//        // reconstruire
//        java.util.LinkedList<NoeudGrille> path = new java.util.LinkedList<>();
//        String curId = goal.id();
//        while (curId != null) {
//            NoeudGrille n = byId.get(curId);
//            if (n == null) return null;
//            path.addFirst(n);
//            curId = parent.get(curId);
//        }
//        return path;
//    }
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
//    private boolean rejoindreNoeud(NoeudGrille start,
//                                   NoeudGrille target,
//                                   Map<String, NoeudGrille> map,
//                                   double distanceMaxPouces) {
//        if (start == null || target == null) return false;
//        if (start.equals(target)) return true;
//
//        NoeudGrille cur = start;
//
//        // sécurité anti-boucle
//        int guard = 0;
//        int guardMax = 200000;
//
//        while (!cur.equals(target) && guard++ < guardMax) {
//            int dc = Integer.compare(target.getCol(), cur.getCol()); // -1,0,1
//            int dr = Integer.compare(target.getRow(), cur.getRow()); // -1,0,1
//
//            // On tente d'abord horizontalement si possible, sinon verticalement
//            NoeudGrille next = null;
//
//            if (dc != 0) {
//                next = map.get((cur.getCol() + dc) + ":" + cur.getRow());
//                if (next != null && peutAjouterSegment(cur, next, distanceMaxPouces)) {
//                    if (!etendreFil(next)) return false;
//                    cur = next;
//                    continue;
//                }
//            }
//
//            if (dr != 0) {
//                next = map.get(cur.getCol() + ":" + (cur.getRow() + dr));
//                if (next != null && peutAjouterSegment(cur, next, distanceMaxPouces)) {
//                    if (!etendreFil(next)) return false;
//                    cur = next;
//                    continue;
//                }
//            }
//
//            // si les deux directions sont bloquées → stop
//            derniereErreurFil = "Auto: chemin bloqué (obstacle/intersection).";
//            return false;
//        }
//
//        if (guard >= guardMax) {
//            derniereErreurFil = "Auto: boucle de navigation détectée.";
//            return false;
//        }
//
//        return true;
//    }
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

    /** Vérifie si un noeud est dans la pièce et pas sous meuble. */
//    private boolean noeudAutorise(NoeudGrille n) {
//        if (n == null) return false;
//
//        Piece p = requirePiece();
//        if (!p.contient(new org.example.domain.models.piece.Point(n.getXPouces(), n.getYPouces()))) {
//            return false;
//        }
//
//        // pas sous meuble
//        for (Meuble m : projet.getMeubles()) {
//            if (m.contientPoint(n.getXPouces(), n.getYPouces())) return false;
//        }
//
//        return true;
//    }

    private boolean noeudAutorise(NoeudGrille n) {
        if (n == null) return false;

        Piece p = requirePiece();
        double x = n.getXPouces();
        double y = n.getYPouces();

        if (!p.contient(new org.example.domain.models.piece.Point(x, y))) return false;

        // interdit sous un meuble
//        for (IVueMeuble vm : listerMeubles()) {
//            double mx = vm.getX(), my = vm.getY();
//            double mw = vm.getLargeur(), mh = vm.getLongueur();
//            if (x >= mx && x <= mx + mw && y >= my && y <= my + mh) return false;
//        }
        return true;
    }


    /** Check final (longueur + règles existantes : meuble + self-cross). */
//    private boolean peutAjouterSegment(NoeudGrille a, NoeudGrille b, double longueurMaxPouces) {
//        if (a == null || b == null) return false;
//
//        double seg = Math.sqrt(
//                Math.pow(b.getXPouces() - a.getXPouces(), 2) +
//                        Math.pow(b.getYPouces() - a.getYPouces(), 2)
//        );
//
//        if (getLongueurFilPouces() + seg > longueurMaxPouces) {
//            derniereErreurFil = "Auto: longueur max atteinte.";
//            return false;
//        }
//
//        // tes règles existantes
//        if (!estSegmentValide(a, b)) return false;
//        if (segmentCroiseFil(a, b)) return false;
//
//        return true;
//    }

    private boolean peutAjouterSegment(NoeudGrille from, NoeudGrille to, double longueurMaxPouces) {
        if (from == null || to == null) return false;

        // doit être un voisin orthogonal (pas diagonale / pas saut)
        int dCol = Math.abs(from.getCol() - to.getCol());
        int dRow = Math.abs(from.getRow() - to.getRow());
        if (dCol + dRow != 1) return false;

        // noeud destination autorisé
        if (!noeudAutorise(to)) return false;

        // segment valide (pas sous meuble)
        if (!estSegmentValide(from, to)) return false;

        // pas d'auto-intersection
        if (segmentCroiseFil(from, to)) return false;

        // ne pas dépasser la longueur max
        double seg = Math.hypot(to.getXPouces() - from.getXPouces(), to.getYPouces() - from.getYPouces());
        if (getLongueurFilPouces() + seg > longueurMaxPouces) return false;

        return true;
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

//    public boolean etendreFil(NoeudGrille nouveauNoeud) {
//
//            // Reset du message à chaque tentative
//            derniereErreurFil = null;
//
//            if (nouveauNoeud == null) {
//                derniereErreurFil = "Impossible : point invalide.";
//                return false;
//            }
//
//            // =======================
//            // 0) Premier noeud = thermostat obligatoire
//            // =======================
//            boolean filVide = (filActuel == null || filActuel.getChemin().isEmpty());
//            if (filVide) {
//
//                Piece p = requirePiece();
//                Thermostat thermo = p.getThermostat();
//
//                if (thermo == null) {
//                    derniereErreurFil = "Impossible : aucun thermostat n'est placé.";
//                    return false;
//                }
//
//                // Position absolue (x,y) du thermostat
//                org.example.domain.models.piece.Point pos = thermo.getPosition();
//                if (pos == null) {
//                    derniereErreurFil = "Impossible : position du thermostat introuvable.";
//                    return false;
//                }
//
//                // On veut commencer exactement sur le noeud de grille le plus proche du thermostat
//                NoeudGrille noeudThermo = trouverNoeudLePlusProche(pos.getX(), pos.getY());
//                if (noeudThermo == null) {
//                    derniereErreurFil = "Impossible : grille non initialisée.";
//                    return false;
//                }
//
//                if (!noeudThermo.equals(nouveauNoeud)) {
//                    derniereErreurFil = "Le fil doit commencer au thermostat.";
//                    return false;
//                }
//
//                // OK → démarrer le fil
//                List<NoeudGrille> debut = new ArrayList<>();
//                debut.add(nouveauNoeud);
//                definirFilDepuisChemin(debut);
//                return true;
//            }
//
//            // =======================
//            // 1) Règles normales (après démarrage)
//            // =======================
//            NoeudGrille dernier = filActuel.getDernier();
//            if (dernier == null) {
//                // sécurité
//                List<NoeudGrille> debut = new ArrayList<>();
//                debut.add(nouveauNoeud);
//                definirFilDepuisChemin(debut);
//                return true;
//            }
//
//            // RÈGLE 1 : pas de diagonale
//            boolean memeColonne = dernier.getCol() == nouveauNoeud.getCol();
//            boolean memeLigne   = dernier.getRow() == nouveauNoeud.getRow();
//            if (!memeColonne && !memeLigne) {
//                derniereErreurFil = "Impossible : le fil ne peut pas aller en diagonale.";
//                return false;
//            }
//
//            // (Optionnel mais conseillé) : mouvement d'une case seulement
//            // if (Math.abs(dernier.getCol() - nouveauNoeud.getCol()) + Math.abs(dernier.getRow() - nouveauNoeud.getRow()) != 1) {
//            //     derniereErreurFil = "Impossible : le fil doit avancer d'un noeud voisin.";
//            //     return false;
//            // }
//
//            // RÈGLE 2 : pas sous les meubles
//            if (!estSegmentValide(dernier, nouveauNoeud)) {
//                derniereErreurFil = "Impossible : le fil ne peut pas passer sous un meuble.";
//                if (filActuel != null) filActuel.setValide(false);
//                return false;
//            }
//
//            // RÈGLE 3 : pas d'auto-intersection
//            if (segmentCroiseFil(dernier, nouveauNoeud)) {
//                derniereErreurFil = "Impossible : le fil ne peut pas se croiser lui-même.";
//                return false;
//            }
//
//            // OK → on étend
//            filActuel.etendre(nouveauNoeud);
//            return true;
//    }

    public boolean etendreFil(NoeudGrille nouveauNoeud) {

        derniereErreurFil = null;

        if (nouveauNoeud == null) {
            derniereErreurFil = "Impossible : point invalide.";
            return false;
        }

        boolean filVide = (filActuel == null || filActuel.getChemin().isEmpty());
        if (filVide) {

            Piece p = requirePiece();
            Thermostat thermo = p.getThermostat();

            if (thermo == null) {
                derniereErreurFil = "Impossible : aucun thermostat n'est placé.";
                return false;
            }

            org.example.domain.models.piece.Point pos = thermo.getPosition();
            if (pos == null) {
                derniereErreurFil = "Impossible : position du thermostat introuvable.";
                return false;
            }

            NoeudGrille noeudThermo = trouverNoeudLePlusProche(pos.getX(), pos.getY());
            if (noeudThermo == null) {
                derniereErreurFil = "Impossible : grille non initialisée.";
                return false;
            }

            // ✅ compare robuste
            if (!noeudThermo.id().equals(nouveauNoeud.id())) {
                derniereErreurFil = "Le fil doit commencer au thermostat.";
                return false;
            }

            definirFilDepuisChemin(java.util.List.of(nouveauNoeud));
            return true;
        }

        NoeudGrille dernier = filActuel.getDernier();
        if (dernier == null) {
            definirFilDepuisChemin(java.util.List.of(nouveauNoeud));
            return true;
        }

        boolean memeColonne = dernier.getCol() == nouveauNoeud.getCol();
        boolean memeLigne   = dernier.getRow() == nouveauNoeud.getRow();
        if (!memeColonne && !memeLigne) {
            derniereErreurFil = "Impossible : le fil ne peut pas aller en diagonale.";
            return false;
        }

        // Option recommandé : 1 pas à la fois
        if (Math.abs(dernier.getCol() - nouveauNoeud.getCol())
                + Math.abs(dernier.getRow() - nouveauNoeud.getRow()) != 1) {
            derniereErreurFil = "Impossible : le fil doit avancer d'un noeud voisin.";
            return false;
        }

        if (!estSegmentValide(dernier, nouveauNoeud)) {
            derniereErreurFil = "Impossible : le fil ne peut pas passer sous un meuble.";
            if (filActuel != null) filActuel.setValide(false);
            return false;
        }

        if (segmentCroiseFil(dernier, nouveauNoeud)) {
            derniereErreurFil = "Impossible : le fil ne peut pas se croiser lui-même.";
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


    /** Retourne true si le segment [a,b] intersecte un segment existant du fil. */
//    private boolean segmentCroiseFil(NoeudGrille a, NoeudGrille b) {
//        if (filActuel == null) return false;
//
//        java.util.List<NoeudGrille> chemin = filActuel.getChemin();
//        if (chemin.size() < 2) return false;
//
//        double ax = a.getXPouces();
//        double ay = a.getYPouces();
//        double bx = b.getXPouces();
//        double by = b.getYPouces();
//
//        for (int i = 1; i < chemin.size(); i++) {
//            NoeudGrille c = chemin.get(i - 1);
//            NoeudGrille d = chemin.get(i);
//
//            // on ignore les segments qui touchent le dernier point (c' est normal)
//            if (c.equals(a) || d.equals(a)) {
//                continue;
//            }
//
//            double cx = c.getXPouces();
//            double cy = c.getYPouces();
//            double dx = d.getXPouces();
//            double dy = d.getYPouces();
//
//            if (segmentsIntersectent(ax, ay, bx, by, cx, cy, dx, dy)) {
//                return true;
//            }
//        }
//        return false;
//    }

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



    //yassine tabet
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


    /** Comparaison de points avec une petite tolérance. */
    private static boolean pointsEgaux(Point a, Point b) {
        if (a == null || b == null) return false;
        double eps = 1e-6;
        return Math.abs(a.getX() - b.getX()) < eps
                && Math.abs(a.getY() - b.getY()) < eps;
    }


}
 