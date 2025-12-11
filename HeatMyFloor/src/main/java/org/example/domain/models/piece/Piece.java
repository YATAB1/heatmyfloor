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

    // Vérifie si un point est à l’intérieur
    public boolean contient(Point p) {
        double x = p.getX(), y = p.getY();
        return x >= 0 && x <= getLongueur() && y >= 0 && y <= getLargeur();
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
