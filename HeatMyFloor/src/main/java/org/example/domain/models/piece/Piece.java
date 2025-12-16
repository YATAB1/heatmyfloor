package org.example.domain.models.piece;
  
import java.util.ArrayList;
import java.util.List;

public class Piece {
    private FormePiece forme;
    private List<Point> sommets;
    private List<Mur> murs;

//yassine tabet
private Thermostat thermostat;

    public void placerThermostat(Mur mur, double distanceDepuisDebut) {
        this.thermostat = new Thermostat(mur, distanceDepuisDebut);
    }

    public Thermostat getThermostat() {
        return thermostat;
    }

    // construire une pièce rectangulaire 
    public Piece(double longueur, double largeur) {
        this.forme = FormePiece.RECTANGULAIRE;
        this.sommets = new ArrayList<>();
        sommets.add(new Point(0, 0));
        sommets.add(new Point(longueur, 0));
        sommets.add(new Point(longueur, largeur));
        sommets.add(new Point(0, largeur));
        genererMurs();
    }

    // construire une pièce irrégulière 
    public Piece(List<Point> sommets) {
        this.forme = FormePiece.IRREGULIERE;
        this.sommets = new ArrayList<>();
        for (Point p : sommets) {
            this.sommets.add(new Point(p));
        }
        genererMurs();
    }

    // Génération automatique des murs
    private void genererMurs() {
        murs = new ArrayList<>();
        for (int i = 0; i < sommets.size(); i++) {
            Point a = sommets.get(i);
            Point b = sommets.get((i + 1) % sommets.size());
            murs.add(new Mur(a, b));
        }
    }

    // getters avec copies déf
    public FormePiece getForme() {
        return forme;
    }

    public List<Point> getSommets() {
        List<Point> copie = new ArrayList<>();
        for (Point p : sommets) copie.add(new Point(p));
        return copie;
    }

    public List<Mur> getMurs() {
        List<Mur> copie = new ArrayList<>();
        for (Mur m : murs) copie.add(new Mur(m));
        return copie;
    }

    // pour Dimensions 
    public double getLargeur() {
        return sommets.get(2).getY() - sommets.get(0).getY();
    }

    public double getLongueur() {
        return sommets.get(1).getX() - sommets.get(0).getX();
    }

    // Redimensionner prete pour le tp4
    // TODO: Ajouter une méthode pour modifier les pièces irrégulières (modifier les sommets)
    // Cette méthode ne fonctionne que pour les pièces rectangulaires.
    public void redimensionner(double nouvelleLongueur, double nouvelleLargeur) {
        if (forme != FormePiece.RECTANGULAIRE) {
            throw new UnsupportedOperationException("redimensionner() n'est supporté que pour les pièces rectangulaires. " +
                    "Pour modifier une pièce irrégulière, utilisez une méthode dédiée (à implémenter).");
        }
        sommets.clear();
        sommets.add(new Point(0, 0));
        sommets.add(new Point(nouvelleLongueur, 0));
        sommets.add(new Point(nouvelleLongueur, nouvelleLargeur));
        sommets.add(new Point(0, nouvelleLargeur));
        genererMurs();
    }

    // pour Placer le thermostat sur un mur
    public void placerThermostatSurMur(Mur mur, double distance) {
        if (mur == null) throw new IllegalArgumentException("Mur invalide");
        this.thermostat = new Thermostat(mur, distance);
    }

    // Vérifie si un point est à l'intérieur
    public boolean contient(Point p) {
        if (forme == FormePiece.RECTANGULAIRE) {
            double x = p.getX(), y = p.getY();
            return x >= 0 && x <= getLongueur() && y >= 0 && y <= getLargeur();
        } else {
            // Pour les pièces irrégulières, utiliser l'algorithme ray casting
            return pointDansPolygone(p.getX(), p.getY());
        }
    }

    public boolean contientXY(double x, double y) {
        return contient(new Point(x, y));
    }

    /**
     * Vérifie si un rectangle (meuble) est complètement à l'intérieur de la pièce.
     * @param x coordonnée X du coin inférieur gauche
     * @param y coordonnée Y du coin inférieur gauche
     * @param largeur largeur du rectangle
     * @param longueur longueur du rectangle
     * @return true si le rectangle est complètement à l'intérieur
     */
    public boolean contientRectangle(double x, double y, double largeur, double longueur) {
        if (forme == FormePiece.RECTANGULAIRE) {
            // Permettre le collage exact aux murs (<= avec tolérance pour erreurs d'arrondi)
            double tolerance = 0.001; // Tolérance de 0.001 pouce pour les erreurs d'arrondi
            return x >= -tolerance && y >= -tolerance && 
                   (x + largeur) <= getLongueur() + tolerance && 
                   (y + longueur) <= getLargeur() + tolerance;
        } else {
            // Pour les pièces irrégulières, vérifier plusieurs points :
            // - Les 4 coins
            // - Le centre
            // - Des points le long des bords (pour détecter si le rectangle traverse un bord)
            int nbTests = Math.max(3, (int)Math.ceil(Math.max(largeur, longueur) / 10.0));
            nbTests = Math.min(nbTests, 10); // Limiter à 10 pour la performance
            
            // Tester les coins
            if (!pointDansPolygone(x, y) || 
                !pointDansPolygone(x + largeur, y) ||
                !pointDansPolygone(x + largeur, y + longueur) ||
                !pointDansPolygone(x, y + longueur)) {
                return false;
            }
            
            // Tester le centre
            if (!pointDansPolygone(x + largeur/2, y + longueur/2)) {
                return false;
            }
            
            // Tester des points le long des bords
            for (int i = 1; i < nbTests; i++) {
                double t = (double)i / nbTests;
                // Bord supérieur
                if (!pointDansPolygone(x + largeur * t, y)) return false;
                // Bord droit
                if (!pointDansPolygone(x + largeur, y + longueur * t)) return false;
                // Bord inférieur
                if (!pointDansPolygone(x + largeur * (1 - t), y + longueur)) return false;
                // Bord gauche
                if (!pointDansPolygone(x, y + longueur * (1 - t))) return false;
            }
            
            return true;
        }
    }

    /**
     * Algorithme ray casting pour déterminer si un point est dans un polygone.
     */
    private boolean pointDansPolygone(double px, double py) {
        if (sommets == null || sommets.size() < 3) return false;
        
        boolean inside = false;
        int j = sommets.size() - 1;
        
        for (int i = 0; i < sommets.size(); i++) {
            Point pi = sommets.get(i);
            Point pj = sommets.get(j);
            
            if (((pi.getY() > py) != (pj.getY() > py)) &&
                (px < (pj.getX() - pi.getX()) * (py - pi.getY()) / (pj.getY() - pi.getY()) + pi.getX())) {
                inside = !inside;
            }
            j = i;
        }
        
        return inside;
    }
    
    /**
     * Vérifie si un point est dans le polygone OU sur un bord du polygone.
     * Permet aux meubles de coller aux murs.
     */
    private boolean pointDansOuSurPolygone(double px, double py) {
        if (sommets == null || sommets.size() < 3) return false;
        
        // D'abord vérifier si le point est dans le polygone
        if (pointDansPolygone(px, py)) {
            return true;
        }
        
        // Si le point n'est pas dans le polygone, vérifier s'il est sur un bord
        double tolerance = 0.001; // Tolérance de 0.001 pouce pour les erreurs d'arrondi
        for (int i = 0; i < sommets.size(); i++) {
            Point p1 = sommets.get(i);
            Point p2 = sommets.get((i + 1) % sommets.size());
            
            // Calculer la distance du point à ce segment
            double dist = distancePointSegment(px, py, p1.getX(), p1.getY(), p2.getX(), p2.getY());
            if (dist <= tolerance) {
                return true; // Le point est sur ce bord
            }
        }
        
        return false;
    }
    
    /**
     * Calcule la distance d'un point à un segment de ligne.
     */
    private double distancePointSegment(double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length2 = dx * dx + dy * dy;
        
        if (length2 == 0) {
            // Segment dégénéré (point)
            return Math.sqrt(Math.pow(px - x1, 2) + Math.pow(py - y1, 2));
        }
        
        double t = ((px - x1) * dx + (py - y1) * dy) / length2;
        t = Math.max(0, Math.min(1, t)); // Clamp entre 0 et 1
        
        double projX = x1 + t * dx;
        double projY = y1 + t * dy;
        
        return Math.sqrt(Math.pow(px - projX, 2) + Math.pow(py - projY, 2));
    }
    
    /**
     * Projette un point sur le bord le plus proche du polygone.
     * Retourne les coordonnées du point projeté.
     */
    private double[] projeterPointSurBordPolygone(double px, double py) {
        if (sommets == null || sommets.size() < 2) {
            return new double[]{px, py};
        }
        
        double minDistance = Double.MAX_VALUE;
        double bestX = px;
        double bestY = py;
        
        for (int i = 0; i < sommets.size(); i++) {
            Point p1 = sommets.get(i);
            Point p2 = sommets.get((i + 1) % sommets.size());
            
            // Projeter le point sur ce segment
            double[] proj = projeterPointSurSegment(px, py, p1.getX(), p1.getY(), p2.getX(), p2.getY());
            double projX = proj[0];
            double projY = proj[1];
            
            // Vérifier que la projection est sur le segment (pas seulement sur la ligne)
            if (projX >= Math.min(p1.getX(), p2.getX()) && projX <= Math.max(p1.getX(), p2.getX()) &&
                projY >= Math.min(p1.getY(), p2.getY()) && projY <= Math.max(p1.getY(), p2.getY())) {
                double dist = Math.sqrt(Math.pow(px - projX, 2) + Math.pow(py - projY, 2));
                if (dist < minDistance) {
                    minDistance = dist;
                    bestX = projX;
                    bestY = projY;
                }
            }
        }
        
        return new double[]{bestX, bestY};
    }
    
    /**
     * Projette un point sur un segment de ligne.
     */
    private double[] projeterPointSurSegment(double px, double py, double x1, double y1, double x2, double y2) {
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
    
    /**
     * Vérifie si une position de meuble (coin bas-gauche) a tous ses 4 coins dans ou sur le polygone.
     */
    private boolean estPositionValide(double x, double y, double largeur, double longueur) {
        return pointDansOuSurPolygone(x, y) &&
               pointDansOuSurPolygone(x + largeur, y) &&
               pointDansOuSurPolygone(x + largeur, y + longueur) &&
               pointDansOuSurPolygone(x, y + longueur);
    }

    /**
     * Contraint un rectangle à rester à l'intérieur de la pièce.
     * Pour les pièces irrégulières, essaie de trouver une position valide proche.
     * 
     * TODO: Edge case connu - Si deux coins du meuble sont entre les sommets d'une "montagne" 
     * (concavité du polygone), le meuble peut sortir de la pièce. À traiter.
     * 
     * @param x coordonnée X proposée
     * @param y coordonnée Y proposée
     * @param largeur largeur du rectangle
     * @param longueur longueur du rectangle
     * @return un tableau [x, y] avec les coordonnées contraintes
     */
    public double[] contraindreRectangle(double x, double y, double largeur, double longueur) {
        if (forme == FormePiece.RECTANGULAIRE) {
            // Pour les pièces rectangulaires, vérifier d'abord si la position est valide
            if (x >= 0 && y >= 0 && (x + largeur) <= getLongueur() && (y + longueur) <= getLargeur()) {
                return new double[]{x, y};
            }
            // Pour les pièces rectangulaires, clamp simple
            double longueurPiece = getLongueur();
            double largeurPiece = getLargeur();
            double maxX = longueurPiece - largeur;
            double maxY = largeurPiece - longueur;
            
            double xFinal;
            if (maxX < 0) {
                xFinal = Math.max(0, x); // Meuble trop large, coller au mur gauche
            } else {
                xFinal = Math.max(0, Math.min(x, maxX)); // Permettre de 0 à maxX
            }
            
            double yFinal;
            if (maxY < 0) {
                yFinal = Math.max(0, y); // Meuble trop long, coller au mur inférieur
            } else {
                yFinal = Math.max(0, Math.min(y, maxY)); // Permettre de 0 à maxY
            }
            
            return new double[]{xFinal, yFinal};
        } else {
            // Pour les pièces irrégulières, vérifier que tous les 4 coins sont dans ou sur le polygone
            // Vérifier si la position proposée a tous ses coins dans ou sur le polygone
            boolean bgValide = pointDansOuSurPolygone(x, y);
            boolean bdValide = pointDansOuSurPolygone(x + largeur, y);
            boolean hdValide = pointDansOuSurPolygone(x + largeur, y + longueur);
            boolean hgValide = pointDansOuSurPolygone(x, y + longueur);
            
            if (bgValide && bdValide && hdValide && hgValide) {
                return new double[]{x, y};
            }
            
            // Calculer le bounding box une seule fois
            double minX = sommets.get(0).getX();
            double maxX = sommets.get(0).getX();
            double minY = sommets.get(0).getY();
            double maxY = sommets.get(0).getY();
            for (Point p : sommets) {
                minX = Math.min(minX, p.getX());
                maxX = Math.max(maxX, p.getX());
                minY = Math.min(minY, p.getY());
                maxY = Math.max(maxY, p.getY());
            }
            
            // Essayer de projeter chaque coin invalide individuellement
            if (!bgValide) {
                double[] proj = projeterPointSurBordPolygone(x, y);
                if (estPositionValide(proj[0], proj[1], largeur, longueur)) {
                    return new double[]{proj[0], proj[1]};
                }
            }
            if (!bdValide) {
                double[] proj = projeterPointSurBordPolygone(x + largeur, y);
                double testX = proj[0] - largeur;
                double testY = proj[1];
                if (estPositionValide(testX, testY, largeur, longueur)) {
                    return new double[]{testX, testY};
                }
            }
            if (!hdValide) {
                double[] proj = projeterPointSurBordPolygone(x + largeur, y + longueur);
                double testX = proj[0] - largeur;
                double testY = proj[1] - longueur;
                if (estPositionValide(testX, testY, largeur, longueur)) {
                    return new double[]{testX, testY};
                }
            }
            if (!hgValide) {
                double[] proj = projeterPointSurBordPolygone(x, y + longueur);
                double testX = proj[0];
                double testY = proj[1] - longueur;
                if (estPositionValide(testX, testY, largeur, longueur)) {
                    return new double[]{testX, testY};
                }
            }
            
            // Si aucune projection individuelle ne fonctionne, clamp au bounding box
            double clampedX = Math.max(minX, Math.min(x, maxX - largeur));
            double clampedY = Math.max(minY, Math.min(y, maxY - longueur));
            
            // Vérifier si la position clampée est valide
            if (estPositionValide(clampedX, clampedY, largeur, longueur)) {
                return new double[]{clampedX, clampedY};
            }
            
            // En dernier recours, retourner la position clampée
            return new double[]{clampedX, clampedY};
        }
    }

    // ==== Passerelles pour les tests (conversions d'unités) ====

    /** 2 pieds -> 24 pouces */
    public static double piedsVersPouces(int pieds) {
        // réutilise le convertisseur central
        return ConvertisseurImperial.feetInchesToInches(pieds, 0.0);
    }

    /** 24 pouces -> 2.0 pieds (renvoie un double, pas un int, pour matcher les asserts) */
    public static double poucesVersPieds(double pouces) {
        return pouces / 12.0;
    }

    /** 24 pouces -> 60.96 cm */
    public static double poucesVersCm(double pouces) {
        return ConvertisseurImperial.poucesVersCm(pouces);
    }

    /** 60.96 cm -> 24 pouces */
    public static double cmVersPouces(double cm) {
        return ConvertisseurImperial.cmVersPouces(cm);
    }


}
