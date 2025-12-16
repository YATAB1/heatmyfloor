package org.example;

import org.example.domain.models.piece.Point;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Handler pour gérer la création interactive d'une pièce irrégulière.
 * Gère l'état et la logique de création, mais délègue le rendu à IrregularRoomRenderer.
 */
public class IrregularRoomCreationHandler {
    private boolean active = false;
    private List<Point> sommetsEnCours = new ArrayList<>();
    private Integer pointEnDrag = null; // Index du point en cours de déplacement
    private Integer arêteSurvolée = null; // Index de l'arête survolée (entre i et i+1)
    private Integer pointSurvolé = null; // Index du point survolé
    private Integer pointSélectionné = null; // Index du point sélectionné pour édition
    private double positionCurseurSurArêteX = 0; // Position X du curseur projetée sur l'arête (en pouces)
    private double positionCurseurSurArêteY = 0; // Position Y du curseur projetée sur l'arête (en pouces)
    
    // Listeners
    public interface PieceCreationListener { void onPieceCreationUpdate(); }
    private final List<PieceCreationListener> pieceCreationListeners = new ArrayList<>();
    public void addPieceCreationListener(PieceCreationListener l) { if (l != null) pieceCreationListeners.add(l); }
    public void removePieceCreationListener(PieceCreationListener l) { pieceCreationListeners.remove(l); }
    private void notifierPieceCreationListeners() {
        for (PieceCreationListener l : pieceCreationListeners) {
            l.onPieceCreationUpdate();
        }
    }
    
    public interface PointSelectionListener { void onPointSelectionChanged(); }
    private final List<PointSelectionListener> pointSelectionListeners = new ArrayList<>();
    public void addPointSelectionListener(PointSelectionListener l) { if (l != null) pointSelectionListeners.add(l); }
    private void notifierPointSelectionListeners() {
        for (PointSelectionListener l : pointSelectionListeners) {
            l.onPointSelectionChanged();
        }
    }
    
    // Getters
    public boolean isActive() { return active; }
    public List<Point> getSommetsEnCours() { return new ArrayList<>(sommetsEnCours); }
    public Integer getPointEnDrag() { return pointEnDrag; }
    public Integer getArêteSurvolée() { return arêteSurvolée; }
    public Integer getPointSurvolé() { return pointSurvolé; }
    public double getPositionCurseurSurArêteX() { return positionCurseurSurArêteX; }
    public double getPositionCurseurSurArêteY() { return positionCurseurSurArêteY; }
    public int getNombreSommetsEnCours() { return sommetsEnCours.size(); }
    
    /**
     * Active le mode création de pièce irrégulière.
     * Initialise avec 4 points formant un rectangle par défaut.
     */
    public void activer() {
        active = true;
        sommetsEnCours.clear();
        // Initialiser avec 4 points formant un rectangle (120x96 pouces = 10x8 pieds)
        double largeur = 120.0; // 10 pieds
        double longueur = 96.0;  // 8 pieds
        sommetsEnCours.add(new Point(0, 0));
        sommetsEnCours.add(new Point(longueur, 0));
        sommetsEnCours.add(new Point(longueur, largeur));
        sommetsEnCours.add(new Point(0, largeur));
        pointEnDrag = null;
        arêteSurvolée = null;
        pointSurvolé = null;
        pointSélectionné = null;
        notifierPieceCreationListeners();
    }
    
    /**
     * Active le mode édition de pièce irrégulière avec les sommets existants.
     * @param sommetsExistants la liste des sommets existants à éditer
     */
    public void activerModeEdition(List<Point> sommetsExistants) {
        if (sommetsExistants == null || sommetsExistants.size() < 3) {
            throw new IllegalArgumentException("Une pièce irrégulière doit avoir au moins 3 sommets.");
        }
        active = true;
        sommetsEnCours.clear();
        // Charger les sommets existants
        for (Point p : sommetsExistants) {
            sommetsEnCours.add(new Point(p));
        }
        pointEnDrag = null;
        arêteSurvolée = null;
        pointSurvolé = null;
        pointSélectionné = null;
        notifierPieceCreationListeners();
    }
    
    /**
     * Annule le mode création de pièce irrégulière.
     */
    public void annuler() {
        active = false;
        sommetsEnCours.clear();
        pointEnDrag = null;
        arêteSurvolée = null;
        pointSurvolé = null;
        pointSélectionné = null;
        notifierPieceCreationListeners();
        notifierPointSelectionListeners();
    }
    
    /**
     * Finalise la création de la pièce irrégulière avec les points collectés.
     * @return true si la création peut être finalisée, false sinon
     */
    public boolean peutFinaliser() {
        return sommetsEnCours.size() >= 3;
    }
    
    /**
     * Obtient les sommets pour finalisation.
     */
    public List<Point> getSommetsPourFinalisation() {
        return new ArrayList<>(sommetsEnCours);
    }
    
    /**
     * Obtient l'index du point sélectionné pour édition.
     */
    public Integer getPointSélectionnéIndex() {
        return pointSélectionné;
    }
    
    /**
     * Obtient le point sélectionné pour édition (l'objet Point).
     */
    public Point getPointSélectionné() {
        if (pointSélectionné != null && pointSélectionné >= 0 && pointSélectionné < sommetsEnCours.size()) {
            return sommetsEnCours.get(pointSélectionné);
        }
        return null;
    }
    
    /**
     * Définit la position du point sélectionné.
     */
    public void setPositionPointSélectionné(double x, double y) {
        if (pointSélectionné != null && pointSélectionné >= 0 && pointSélectionné < sommetsEnCours.size()) {
            sommetsEnCours.get(pointSélectionné).setX(x);
            sommetsEnCours.get(pointSélectionné).setY(y);
            notifierPieceCreationListeners();
        }
    }
    
    // Gestion des événements de souris
    
    /**
     * Gère le clic de souris en mode création.
     * @param xPouces coordonnée X en pouces
     * @param yPouces coordonnée Y en pouces
     * @param isRightClick true si c'est un clic droit
     * @param isCtrlDown true si Ctrl est enfoncé
     * @param seuil seuil de détection en pouces
     * @return true si l'événement a été traité
     */
    public boolean handleMousePressed(double xPouces, double yPouces, boolean isRightClick, boolean isCtrlDown, double seuil) {
        if (!active) return false;
        
        if (isRightClick) {
            // Clic droit : supprimer un point si on clique dessus (mais garder au moins 4 points)
            if (sommetsEnCours.size() > 4) {
                Integer pointProche = trouverPointProche(xPouces, yPouces, seuil);
                if (pointProche != null) {
                    sommetsEnCours.remove(pointProche.intValue());
                    if (pointEnDrag != null && pointEnDrag == pointProche) {
                        pointEnDrag = null;
                    }
                    notifierPieceCreationListeners();
                    return true;
                }
            }
            // Sinon, laisser le pan gérer le clic droit
            return false;
        }
        
        // Clic gauche
        // 1) Vérifier si on clique sur un point existant
        Integer pointCliqué = trouverPointProche(xPouces, yPouces, seuil);
        if (pointCliqué != null) {
            if (isCtrlDown) {
                // Ctrl+clic : sélectionner pour édition
                pointSélectionné = pointCliqué;
                notifierPointSelectionListeners();
            } else {
                // Clic normal pour le drag
                pointEnDrag = pointCliqué;
            }
            return true;
        }
        
        // 2) Vérifier si on clique sur une arête (pour ajouter un point)
        Integer arêteIndex = trouverArêteProche(xPouces, yPouces, seuil);
        if (arêteIndex != null) {
            // Insérer un nouveau point à la position projetée du curseur sur l'arête
            int idx1 = arêteIndex;
            int idx2 = (arêteIndex + 1) % sommetsEnCours.size();
            Point p1 = sommetsEnCours.get(idx1);
            Point p2 = sommetsEnCours.get(idx2);
            
            // Projeter le point du curseur sur l'arête
            double[] proj = projeterPointSurLigne(xPouces, yPouces, 
                    p1.getX(), p1.getY(), p2.getX(), p2.getY());
            int nouvelIndex = idx1 + 1;
            sommetsEnCours.add(nouvelIndex, new Point(proj[0], proj[1]));
            
            // Mettre immédiatement le nouveau point en mode drag pour permettre le déplacement
            pointEnDrag = nouvelIndex;
            
            // Réinitialiser l'arête survolée pour cacher l'aperçu
            arêteSurvolée = null;
            
            notifierPieceCreationListeners();
            return true;
        }
        
        return false;
    }
    
    /**
     * Gère le mouvement de la souris en mode création.
     */
    public void handleMouseMoved(double xPouces, double yPouces, double seuil) {
        if (!active) return;
        
        // D'abord vérifier si on survole un point
        pointSurvolé = null;
        for (int i = 0; i < sommetsEnCours.size(); i++) {
            Point p = sommetsEnCours.get(i);
            double dist = Math.sqrt(Math.pow(xPouces - p.getX(), 2) + Math.pow(yPouces - p.getY(), 2));
            if (dist <= seuil) {
                pointSurvolé = i;
                break;
            }
        }
        
        // Si on ne survole pas un point, vérifier les arêtes
        if (pointSurvolé == null) {
            arêteSurvolée = trouverArêteProche(xPouces, yPouces, seuil);
            // Calculer la position projetée du curseur sur l'arête
            if (arêteSurvolée != null) {
                int idx1 = arêteSurvolée;
                int idx2 = (arêteSurvolée + 1) % sommetsEnCours.size();
                Point p1 = sommetsEnCours.get(idx1);
                Point p2 = sommetsEnCours.get(idx2);
                double[] proj = projeterPointSurLigne(xPouces, yPouces, 
                        p1.getX(), p1.getY(), p2.getX(), p2.getY());
                positionCurseurSurArêteX = proj[0];
                positionCurseurSurArêteY = proj[1];
            } else {
                positionCurseurSurArêteX = 0;
                positionCurseurSurArêteY = 0;
            }
        } else {
            arêteSurvolée = null;
            positionCurseurSurArêteX = 0;
            positionCurseurSurArêteY = 0;
        }
    }
    
    /**
     * Gère le drag de la souris en mode création.
     */
    public void handleMouseDragged(double xPouces, double yPouces) {
        if (!active || pointEnDrag == null) return;
        
        sommetsEnCours.get(pointEnDrag).setX(xPouces);
        sommetsEnCours.get(pointEnDrag).setY(yPouces);
        // S'assurer que l'arête survolée est réinitialisée pendant le drag
        arêteSurvolée = null;
        notifierPieceCreationListeners();
    }
    
    /**
     * Gère le relâchement de la souris en mode création.
     */
    public void handleMouseReleased() {
        if (!active) return;
        pointEnDrag = null;
    }
    
    // Méthodes utilitaires
    
    private Integer trouverPointProche(double xPouces, double yPouces, double seuil) {
        for (int i = 0; i < sommetsEnCours.size(); i++) {
            Point p = sommetsEnCours.get(i);
            double dist = Math.sqrt(Math.pow(xPouces - p.getX(), 2) + Math.pow(yPouces - p.getY(), 2));
            if (dist <= seuil) {
                return i;
            }
        }
        return null;
    }
    
    private Integer trouverArêteProche(double xPouces, double yPouces, double seuil) {
        if (sommetsEnCours.size() < 2) return null;
        
        double minDist = Double.MAX_VALUE;
        Integer arêteProche = null;
        
        for (int i = 0; i < sommetsEnCours.size(); i++) {
            int j = (i + 1) % sommetsEnCours.size();
            Point p1 = sommetsEnCours.get(i);
            Point p2 = sommetsEnCours.get(j);
            
            // Calculer la distance du point à la ligne (p1, p2)
            double dist = distancePointLigne(xPouces, yPouces, p1.getX(), p1.getY(), p2.getX(), p2.getY());
            
            // Vérifier que le point projeté est entre p1 et p2
            double dx = p2.getX() - p1.getX();
            double dy = p2.getY() - p1.getY();
            double length2 = dx * dx + dy * dy;
            if (length2 == 0) continue;
            double t = ((xPouces - p1.getX()) * dx + (yPouces - p1.getY()) * dy) / length2;
            
            if (dist < seuil && dist < minDist && t >= 0 && t <= 1) {
                minDist = dist;
                arêteProche = i;
            }
        }
        
        return arêteProche;
    }
    
    private double[] projeterPointSurLigne(double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length2 = dx * dx + dy * dy;
        
        if (length2 == 0) {
            return new double[]{x1, y1};
        }
        
        double t = ((px - x1) * dx + (py - y1) * dy) / length2;
        t = Math.max(0, Math.min(1, t)); // Clamp entre 0 et 1
        
        return new double[]{x1 + t * dx, y1 + t * dy};
    }
    
    private double distancePointLigne(double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length2 = dx * dx + dy * dy;
        
        if (length2 == 0) {
            return Math.sqrt(Math.pow(px - x1, 2) + Math.pow(py - y1, 2));
        }
        
        double t = ((px - x1) * dx + (py - y1) * dy) / length2;
        t = Math.max(0, Math.min(1, t));
        
        double projX = x1 + t * dx;
        double projY = y1 + t * dy;
        
        return Math.sqrt(Math.pow(px - projX, 2) + Math.pow(py - projY, 2));
    }
}

