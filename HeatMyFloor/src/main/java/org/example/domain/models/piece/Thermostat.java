package org.example.domain.models.piece;

public class Thermostat {
    private Point position;
    private Mur murAssocie;

    public Thermostat(Mur murAssocie, double distanceDepuisDebut) {
        this.murAssocie = new Mur(murAssocie);
        double ratio = distanceDepuisDebut / murAssocie.longueur();
        double x = murAssocie.getDebut().getX() + ratio * (murAssocie.getFin().getX() - murAssocie.getDebut().getX());
        double y = murAssocie.getDebut().getY() + ratio * (murAssocie.getFin().getY() - murAssocie.getDebut().getY());
        this.position = new Point(x, y);
    }

    public Point getPosition() { return new Point(position); }
    public Mur getMurAssocie() { return new Mur(murAssocie); }

}

