package org.example.domain.models.piece;

public class Thermostat {

    private Mur murAssocie;
    /**
     * Distance le long du mur à partir de son point de début.
     */
    private double distanceDepuisDebut;

    /**
     * Position du thermostat dans la pièce (coordonnées absolues).
     */
    private Point position;

    // --------- Constructeur ---------

    public Thermostat(Mur murAssocie, double distanceDepuisDebut) {
        if (murAssocie == null) {
            throw new IllegalArgumentException("Le mur associé au thermostat ne peut pas être null.");
        }
        this.murAssocie = new Mur(murAssocie);
        setDistanceDepuisDebut(distanceDepuisDebut); // calcule aussi la position
    }

    // --------- Getters ---------

    public Point getPosition() {
        return new Point(position);
    }

    public Mur getMurAssocie() {
        return new Mur(murAssocie);
    }

    public double getDistanceDepuisDebut() {
        return distanceDepuisDebut;
    }

    // --------- Setters / comportements ---------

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

    // --------- Méthodes internes ---------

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
