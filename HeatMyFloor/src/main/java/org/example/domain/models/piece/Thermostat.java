package org.example.domain.models.piece;

public class Thermostat {

    // Taille affichée (en pouces) — adapte si tu veux
    public static final double LARGEUR_POUCES = 6.0;     // le long du mur
    public static final double PROFONDEUR_POUCES = 4.0;  // vers l'intérieur de la pièce

    private Mur murAssocie;
    private double distanceDepuisDebut;
    private Point position;

    public Thermostat(Mur murAssocie, double distanceDepuisDebut) {
        if (murAssocie == null) {
            throw new IllegalArgumentException("Le mur associé au thermostat ne peut pas être null.");
        }
        this.murAssocie = new Mur(murAssocie);
        setDistanceDepuisDebut(distanceDepuisDebut);
    }

    public Point getPosition() {
        return new Point(position);
    }

    public Mur getMurAssocie() {
        return new Mur(murAssocie);
    }

    public double getDistanceDepuisDebut() {
        return distanceDepuisDebut;
    }

    public double getLargeurPouces() {
        return LARGEUR_POUCES;
    }

    public double getProfondeurPouces() {
        return PROFONDEUR_POUCES;
    }

    public void setDistanceDepuisDebut(double distanceDepuisDebut) {
        double longueur = murAssocie.longueur();

        if (distanceDepuisDebut < 0 || distanceDepuisDebut > longueur) {
            throw new IllegalArgumentException(
                    "La distance doit être entre 0 et la longueur du mur (" + longueur + ")."
            );
        }

        this.distanceDepuisDebut = distanceDepuisDebut;
        recalculerPosition();
    }

    public void deplacerSurMur(Mur nouveauMur, double nouvelleDistanceDepuisDebut) {
        if (nouveauMur == null) {
            throw new IllegalArgumentException("Le nouveau mur ne peut pas être null.");
        }
        this.murAssocie = new Mur(nouveauMur);
        setDistanceDepuisDebut(nouvelleDistanceDepuisDebut);
    }

    public void mettreAJourApresModificationDuMur(Mur murMisAJour) {
        if (murMisAJour == null) {
            throw new IllegalArgumentException("Le mur mis à jour ne peut pas être null.");
        }
        this.murAssocie = new Mur(murMisAJour);
        recalculerPosition();
    }

    private void recalculerPosition() {
        double longueur = murAssocie.longueur();
        double ratio = (longueur == 0) ? 0 : distanceDepuisDebut / longueur;

        Point debut = murAssocie.getDebut();
        Point fin = murAssocie.getFin();

        double x = debut.getX() + ratio * (fin.getX() - debut.getX());
        double y = debut.getY() + ratio * (fin.getY() - debut.getY());

        this.position = new Point(x, y);
    }
}
