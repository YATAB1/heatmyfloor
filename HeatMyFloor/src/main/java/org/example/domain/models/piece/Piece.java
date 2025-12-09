package org.example.domain.models.piece;
  
import java.util.ArrayList;
import java.util.List;

public class Piece {
    private FormePiece forme;
    private List<Point> sommets;
    private List<Mur> murs;
    private Thermostat thermostat;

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

    public Thermostat getThermostat() {
        return thermostat != null ? new Thermostat(thermostat.getMurAssocie(), thermostat.getMurAssocie().longueur() / 2) : null;
    }

    // pour Dimensions 
    public double getLargeur() {
        return sommets.get(2).getY() - sommets.get(0).getY();
    }

    public double getLongueur() {
        return sommets.get(1).getX() - sommets.get(0).getX();
    }

    // Redimensionner prete pour le tp4
    public void redimensionner(double nouvelleLongueur, double nouvelleLargeur) {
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
            return x >= 0 && y >= 0 && 
                   (x + largeur) <= getLongueur() && 
                   (y + longueur) <= getLargeur();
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
     * Contraint un rectangle à rester à l'intérieur de la pièce.
     * Pour les pièces irrégulières, essaie de trouver une position valide proche.
     * @param x coordonnée X proposée
     * @param y coordonnée Y proposée
     * @param largeur largeur du rectangle
     * @param longueur longueur du rectangle
     * @return un tableau [x, y] avec les coordonnées contraintes
     */
    public double[] contraindreRectangle(double x, double y, double largeur, double longueur) {
        if (forme == FormePiece.RECTANGULAIRE) {
            double maxX = Math.max(0, getLongueur() - largeur);
            double maxY = Math.max(0, getLargeur() - longueur);
            return new double[]{
                Math.max(0, Math.min(x, maxX)),
                Math.max(0, Math.min(y, maxY))
            };
        } else {
            // Pour les pièces irrégulières, chercher la position la plus proche valide
            // On essaie d'abord la position proposée
            if (contientRectangle(x, y, largeur, longueur)) {
                return new double[]{x, y};
            }
            
            // Calculer le bounding box de la pièce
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
            
            // Clamp aux limites du bounding box
            double clampedX = Math.max(minX, Math.min(x, maxX - largeur));
            double clampedY = Math.max(minY, Math.min(y, maxY - longueur));
            
            // Si c'est valide, retourner
            if (contientRectangle(clampedX, clampedY, largeur, longueur)) {
                return new double[]{clampedX, clampedY};
            }
            
            // Sinon, chercher une position valide en essayant différentes positions
            // On essaie de déplacer progressivement vers l'intérieur
            double step = Math.min(largeur, longueur) / 10.0;
            for (double offset = 0; offset < Math.max(maxX - minX, maxY - minY); offset += step) {
                // Essayer différentes directions
                double[][] directions = {
                    {clampedX - offset, clampedY},
                    {clampedX + offset, clampedY},
                    {clampedX, clampedY - offset},
                    {clampedX, clampedY + offset},
                    {clampedX - offset, clampedY - offset},
                    {clampedX + offset, clampedY + offset}
                };
                
                for (double[] dir : directions) {
                    double testX = dir[0];
                    double testY = dir[1];
                    if (testX >= minX && testY >= minY && 
                        testX + largeur <= maxX && testY + longueur <= maxY &&
                        contientRectangle(testX, testY, largeur, longueur)) {
                        return new double[]{testX, testY};
                    }
                }
            }
            
            // Si on ne trouve rien, retourner la position clampée (même si invalide)
            return new double[]{clampedX, clampedY};
        }
    }

    // Piece.java  (dans package org.example.domain.models.piece)

// ... contenu actuel de la classe Piece ...

    // ==== Passerelles pour les tests (conversions d’unités) ====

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
