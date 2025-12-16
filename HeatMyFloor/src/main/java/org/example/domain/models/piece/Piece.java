package org.example.domain.models.piece;
  
import java.util.ArrayList;
import java.util.List;

public class Piece {
    private FormePiece forme;
    private List<Point> sommets;
    private List<Mur> murs;
    private Thermostat thermostat;

    public Piece(double longueur, double largeur) {
        this.forme = FormePiece.RECTANGULAIRE;
        this.sommets = new ArrayList<>();
        sommets.add(new Point(0, 0));
        sommets.add(new Point(longueur, 0));
        sommets.add(new Point(longueur, largeur));
        sommets.add(new Point(0, largeur));
        genererMurs();
    }

    public Piece(List<Point> sommets) {
        this.forme = FormePiece.IRREGULIERE;
        this.sommets = new ArrayList<>();
        for (Point p : sommets) {
            this.sommets.add(new Point(p));
        }
        genererMurs();
    }

    private void genererMurs() {
        murs = new ArrayList<>();
        for (int i = 0; i < sommets.size(); i++) {
            Point a = sommets.get(i);
            Point b = sommets.get((i + 1) % sommets.size());
            murs.add(new Mur(a, b));
        }
    }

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

    public Thermostat getThermostat() {
        return thermostat != null ? new Thermostat(thermostat.getMurAssocie(), thermostat.getMurAssocie().longueur() / 2) : null;
    }

    public double getLargeur() {
        if (forme == FormePiece.RECTANGULAIRE) {
            return sommets.get(2).getY() - sommets.get(0).getY();
        } else {
            // Pour les pièces irrégulières, calculer le bounding box réel
            if (sommets.isEmpty()) return 0;
            double minY = sommets.get(0).getY();
            double maxY = sommets.get(0).getY();
            for (Point p : sommets) {
                minY = Math.min(minY, p.getY());
                maxY = Math.max(maxY, p.getY());
            }
            return maxY - minY;
        }
    }

    public double getLongueur() {
        if (forme == FormePiece.RECTANGULAIRE) {
            return sommets.get(1).getX() - sommets.get(0).getX();
        } else {
            // Pour les pièces irrégulières, calculer le bounding box réel
            if (sommets.isEmpty()) return 0;
            double minX = sommets.get(0).getX();
            double maxX = sommets.get(0).getX();
            for (Point p : sommets) {
                minX = Math.min(minX, p.getX());
                maxX = Math.max(maxX, p.getX());
            }
            return maxX - minX;
        }
    }

    public void redimensionner(double nouvelleLongueur, double nouvelleLargeur) {
        if (forme != FormePiece.RECTANGULAIRE) {
            throw new UnsupportedOperationException("redimensionner() n'est supporté que pour les pièces rectangulaires. " +
                    "Pour modifier une pièce irrégulière, utilisez redimensionnerProportionnellement() ou modifierSommets().");
        }
        sommets.clear();
        sommets.add(new Point(0, 0));
        sommets.add(new Point(nouvelleLongueur, 0));
        sommets.add(new Point(nouvelleLongueur, nouvelleLargeur));
        sommets.add(new Point(0, nouvelleLargeur));
        genererMurs();
    }
    
    /**
     * Modifie les sommets d'une pièce irrégulière.
     * @param nouveauxSommets la nouvelle liste de sommets (doit contenir au moins 3 points)
     * @throws UnsupportedOperationException si la pièce est rectangulaire
     * @throws IllegalArgumentException si la liste de sommets est invalide
     */
    public void modifierSommets(List<Point> nouveauxSommets) {
        if (forme == FormePiece.RECTANGULAIRE) {
            throw new UnsupportedOperationException("modifierSommets() n'est supporté que pour les pièces irrégulières. " +
                    "Pour une pièce rectangulaire, utilisez redimensionner().");
        }
        if (nouveauxSommets == null || nouveauxSommets.size() < 3) {
            throw new IllegalArgumentException("Une pièce irrégulière doit avoir au moins 3 sommets.");
        }
        
        // Créer une copie des nouveaux sommets
        sommets.clear();
        for (Point p : nouveauxSommets) {
            sommets.add(new Point(p));
        }
        genererMurs();
    }
    
    /**
     * Modifie un sommet spécifique d'une pièce irrégulière.
     * @param index l'index du sommet à modifier (0-based)
     * @param nouveauPoint le nouveau point
     * @throws UnsupportedOperationException si la pièce est rectangulaire
     * @throws IndexOutOfBoundsException si l'index est invalide
     */
    public void modifierSommet(int index, Point nouveauPoint) {
        if (forme == FormePiece.RECTANGULAIRE) {
            throw new UnsupportedOperationException("modifierSommet() n'est supporté que pour les pièces irrégulières.");
        }
        if (index < 0 || index >= sommets.size()) {
            throw new IndexOutOfBoundsException("Index de sommet invalide: " + index);
        }
        if (nouveauPoint == null) {
            throw new IllegalArgumentException("Le nouveau point ne peut pas être null.");
        }
        
        sommets.set(index, new Point(nouveauPoint));
        genererMurs();
    }
    
    /**
     * Redimensionne proportionnellement une pièce irrégulière.
     * Multiplie les coordonnées de tous les sommets par les facteurs donnés.
     * @param facteurX facteur de multiplication pour les coordonnées X (ex: 2.0 pour doubler)
     * @param facteurY facteur de multiplication pour les coordonnées Y (ex: 1.5 pour multiplier par 1.5)
     * @throws UnsupportedOperationException si la pièce est rectangulaire
     */
    public void redimensionnerProportionnellement(double facteurX, double facteurY) {
        if (forme == FormePiece.RECTANGULAIRE) {
            throw new UnsupportedOperationException("redimensionnerProportionnellement() n'est supporté que pour les pièces irrégulières. " +
                    "Pour une pièce rectangulaire, utilisez redimensionner().");
        }
        if (facteurX <= 0 || facteurY <= 0) {
            throw new IllegalArgumentException("Les facteurs de redimensionnement doivent être positifs.");
        }
        
        // Multiplier toutes les coordonnées par les facteurs
        for (Point sommet : sommets) {
            sommet.setX(sommet.getX() * facteurX);
            sommet.setY(sommet.getY() * facteurY);
        }
        genererMurs();
    }

    public void placerThermostatSurMur(Mur mur, double distance) {
        if (mur == null) throw new IllegalArgumentException("Mur invalide");
        this.thermostat = new Thermostat(mur, distance);
    }

    public boolean contient(Point p) {
        if (forme == FormePiece.RECTANGULAIRE) {
            double x = p.getX(), y = p.getY();
            return x >= 0 && x <= getLongueur() && y >= 0 && y <= getLargeur();
        } else {
            // Pour les pièces irrégulières, utiliser l'algorithme ray casting
            return pointDansPolygone(p.getX(), p.getY());
        }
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
     * Cherche une position valide proche en se déplaçant progressivement depuis la position proposée.
     * Cette méthode préserve la position de la souris en cherchant la position valide la plus proche
     * avec de très petits pas, ce qui évite de pousser le meuble trop loin, surtout pour les murs convexes.
     * 
     * @param x coordonnée X proposée (position de la souris)
     * @param y coordonnée Y proposée (position de la souris)
     * @param largeur largeur du rectangle
     * @param longueur longueur du rectangle
     * @param minX minimum X du bounding box
     * @param maxX maximum X du bounding box
     * @param minY minimum Y du bounding box
     * @param maxY maximum Y du bounding box
     * @return une position valide [x, y] ou null si aucune position valide n'est trouvée
     */
    private double[] chercherPositionValideProcheDepuisPosition(double x, double y, double largeur, double longueur,
                                                                 double minX, double maxX, double minY, double maxY) {
        // Si la position est déjà valide, la retourner telle quelle
        if (estPositionValide(x, y, largeur, longueur)) {
            return new double[]{x, y};
        }
        
        // Calculer le centre du rectangle proposé
        double centreRectX = x + largeur / 2;
        double centreRectY = y + longueur / 2;
        
        // Trouver le segment de mur le plus proche du centre du rectangle
        double minDist = Double.MAX_VALUE;
        Point p1Proche = null;
        Point p2Proche = null;
        double[] projCentre = null;
        
        for (int i = 0; i < sommets.size(); i++) {
            Point p1 = sommets.get(i);
            Point p2 = sommets.get((i + 1) % sommets.size());
            
            // Calculer la distance du centre du rectangle à ce segment
            double[] proj = projeterPointSurSegment(centreRectX, centreRectY, p1.getX(), p1.getY(), p2.getX(), p2.getY());
            double dist = Math.sqrt(Math.pow(centreRectX - proj[0], 2) + Math.pow(centreRectY - proj[1], 2));
            
            if (dist < minDist) {
                minDist = dist;
                p1Proche = p1;
                p2Proche = p2;
                projCentre = proj;
            }
        }
        
        if (p1Proche == null || p2Proche == null || projCentre == null) {
            return null;
        }
        
        // Calculer la direction normale vers l'intérieur depuis le segment le plus proche
        double dx = p2Proche.getX() - p1Proche.getX();
        double dy = p2Proche.getY() - p1Proche.getY();
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len < 0.001) {
            return null;
        }
        
        // Normaliser le vecteur du segment
        dx /= len;
        dy /= len;
        
        // Calculer la normale (perpendiculaire) pointant vers l'intérieur
        double normX = -dy;
        double normY = dx;
        
        // Vérifier quelle normale pointe vers l'intérieur
        double testX = projCentre[0] + normX * 0.1;
        double testY = projCentre[1] + normY * 0.1;
        if (!pointDansPolygone(testX, testY)) {
            // L'autre normale pointe vers l'intérieur
            normX = dy;
            normY = -dx;
        }
        
        // Recherche itérative : se déplacer progressivement vers l'intérieur depuis la position proposée
        // avec de très petits pas pour préserver la position de la souris
        double stepSize = Math.min(largeur, longueur) * 0.005; // Pas de 0.5% pour une précision maximale
        int maxIterations = 500; // Beaucoup d'itérations pour trouver la position la plus proche
        
        double currentX = x;
        double currentY = y;
        double bestX = x;
        double bestY = y;
        double bestDist = Double.MAX_VALUE;
        
        for (int i = 0; i < maxIterations; i++) {
            // Vérifier si la position actuelle est valide
            if (estPositionValide(currentX, currentY, largeur, longueur)) {
                // Calculer la distance depuis la position originale (souris)
                double dist = Math.sqrt(Math.pow(currentX - x, 2) + Math.pow(currentY - y, 2));
                if (dist < bestDist) {
                    bestDist = dist;
                    bestX = currentX;
                    bestY = currentY;
                }
                // Si on est très proche de la position originale, retourner immédiatement
                if (dist < stepSize * 3) {
                    return new double[]{currentX, currentY};
                }
            }
            
            // Se déplacer vers l'intérieur
            currentX += normX * stepSize;
            currentY += normY * stepSize;
            
            // Clamp au bounding box
            currentX = Math.max(minX, Math.min(currentX, maxX - largeur));
            currentY = Math.max(minY, Math.min(currentY, maxY - longueur));
        }
        
        // Retourner la meilleure position trouvée (la plus proche de la position proposée)
        if (bestDist < Double.MAX_VALUE) {
            return new double[]{bestX, bestY};
        }
        
        return null;
    }
    
    /**
     * Cherche une position valide proche en tenant compte de la forme concave/convexe du polygone.
     * Utilise une recherche itérative en se déplaçant progressivement vers l'intérieur du polygone.
     * 
     * @param x coordonnée X proposée
     * @param y coordonnée Y proposée
     * @param largeur largeur du rectangle
     * @param longueur longueur du rectangle
     * @param minX minimum X du bounding box
     * @param maxX maximum X du bounding box
     * @param minY minimum Y du bounding box
     * @param maxY maximum Y du bounding box
     * @return une position valide [x, y] ou null si aucune position valide n'est trouvée
     */
    private double[] chercherPositionValideProche(double x, double y, double largeur, double longueur,
                                                   double minX, double maxX, double minY, double maxY) {
        // Calculer le centre du polygone (centre de gravité)
        double centreX = 0;
        double centreY = 0;
        for (Point p : sommets) {
            centreX += p.getX();
            centreY += p.getY();
        }
        centreX /= sommets.size();
        centreY /= sommets.size();
        
        // Vérifier si le centre est dans le polygone, sinon utiliser un point garanti à l'intérieur
        if (!pointDansPolygone(centreX, centreY)) {
            // Si le centre n'est pas dans le polygone (polygone concave), 
            // trouver un point garanti à l'intérieur en utilisant le premier sommet
            // et en se déplaçant légèrement vers l'intérieur
            Point premierSommet = sommets.get(0);
            Point secondSommet = sommets.get(1);
            Point dernierSommet = sommets.get(sommets.size() - 1);
            
            // Calculer les vecteurs depuis le premier sommet
            double v1x = secondSommet.getX() - premierSommet.getX();
            double v1y = secondSommet.getY() - premierSommet.getY();
            double v2x = dernierSommet.getX() - premierSommet.getX();
            double v2y = dernierSommet.getY() - premierSommet.getY();
            
            // Normaliser et moyenner pour obtenir une direction vers l'intérieur
            double len1 = Math.sqrt(v1x * v1x + v1y * v1y);
            double len2 = Math.sqrt(v2x * v2x + v2y * v2y);
            if (len1 > 0.001) {
                v1x /= len1;
                v1y /= len1;
            }
            if (len2 > 0.001) {
                v2x /= len2;
                v2y /= len2;
            }
            
            // Direction moyenne vers l'intérieur (bissectrice)
            double dirX = (v1x + v2x) / 2.0;
            double dirY = (v1y + v2y) / 2.0;
            double lenDir = Math.sqrt(dirX * dirX + dirY * dirY);
            if (lenDir > 0.001) {
                dirX /= lenDir;
                dirY /= lenDir;
            }
            
            // Se déplacer légèrement vers l'intérieur depuis le premier sommet
            double offset = Math.min(largeur, longueur) * 0.1; // 10% de la plus petite dimension
            centreX = premierSommet.getX() + dirX * offset;
            centreY = premierSommet.getY() + dirY * offset;
            
            // Si ce point n'est toujours pas valide, utiliser le premier sommet directement
            if (!pointDansPolygone(centreX, centreY)) {
                centreX = premierSommet.getX();
                centreY = premierSommet.getY();
            }
        }
        
        // Clamp initial au bounding box
        double clampedX = Math.max(minX, Math.min(x, maxX - largeur));
        double clampedY = Math.max(minY, Math.min(y, maxY - longueur));
        
        // Si la position clampée est valide, la retourner
        if (estPositionValide(clampedX, clampedY, largeur, longueur)) {
            return new double[]{clampedX, clampedY};
        }
        
        // Recherche itérative: se déplacer progressivement du point clampé vers le centre
        // jusqu'à trouver une position valide
        double stepSize = Math.min(largeur, longueur) * 0.1; // Pas de 10% de la plus petite dimension
        int maxIterations = 50; // Limiter les itérations pour éviter les boucles infinies
        
        double currentX = clampedX;
        double currentY = clampedY;
        
        for (int i = 0; i < maxIterations; i++) {
            // Vérifier si la position actuelle est valide
            if (estPositionValide(currentX, currentY, largeur, longueur)) {
                return new double[]{currentX, currentY};
            }
            
            // Calculer la direction vers le centre
            double dx = centreX - (currentX + largeur / 2);
            double dy = centreY - (currentY + longueur / 2);
            double distance = Math.sqrt(dx * dx + dy * dy);
            
            // Si on est très proche du centre, arrêter
            if (distance < stepSize) {
                break;
            }
            
            // Normaliser la direction
            if (distance > 0.001) {
                dx /= distance;
                dy /= distance;
            }
            
            // Se déplacer vers le centre
            currentX += dx * stepSize;
            currentY += dy * stepSize;
            
            // Clamp au bounding box à chaque étape
            currentX = Math.max(minX, Math.min(currentX, maxX - largeur));
            currentY = Math.max(minY, Math.min(currentY, maxY - longueur));
        }
        
        // Dernière tentative: recherche par spirale autour du centre
        double angle = 0;
        double radius = stepSize;
        for (int spiral = 0; spiral < 20; spiral++) {
            for (int angleStep = 0; angleStep < 8; angleStep++) {
                double testX = centreX - largeur / 2 + radius * Math.cos(angle);
                double testY = centreY - longueur / 2 + radius * Math.sin(angle);
                
                // Clamp au bounding box
                testX = Math.max(minX, Math.min(testX, maxX - largeur));
                testY = Math.max(minY, Math.min(testY, maxY - longueur));
                
                if (estPositionValide(testX, testY, largeur, longueur)) {
                    return new double[]{testX, testY};
                }
                
                angle += Math.PI / 4; // 45 degrés
            }
            radius += stepSize;
        }
        
        // Aucune position valide trouvée
        return null;
    }

    /**
     * Contraint un rectangle à rester à l'intérieur de la pièce.
     * Pour les pièces irrégulières, essaie de trouver une position valide proche.
     * 
     * Gère correctement les murs concaves/convexes en utilisant une recherche itérative
     * qui se déplace progressivement vers l'intérieur du polygone au lieu de simplement
     * clamper au bounding box (qui ne tient pas compte de la forme réelle du polygone).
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
            
            // Chercher une position valide proche en se déplaçant progressivement depuis la position proposée
            // Cette approche préserve la position de la souris et évite de pousser le meuble trop loin
            double[] positionProche = chercherPositionValideProcheDepuisPosition(x, y, largeur, longueur, minX, maxX, minY, maxY);
            if (positionProche != null) {
                return positionProche;
            }
            
            // Si aucune projection individuelle ne fonctionne, chercher une position valide
            // en tenant compte de la forme concave/convexe du polygone
            double[] positionValide = chercherPositionValideProche(x, y, largeur, longueur, minX, maxX, minY, maxY);
            if (positionValide != null) {
                return positionValide;
            }
            
            // En dernier recours absolu, clamp au bounding box (peut ne pas être valide mais évite les erreurs)
            double clampedX = Math.max(minX, Math.min(x, maxX - largeur));
            double clampedY = Math.max(minY, Math.min(y, maxY - longueur));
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
