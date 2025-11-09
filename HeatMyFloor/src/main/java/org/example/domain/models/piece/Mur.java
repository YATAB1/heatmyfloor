package org.example.domain.models.piece;

public class Mur {
    
    private Point debut;
    private Point fin;

    public Mur(Point debut, Point fin) {
        this.debut = debut;
        this.fin = fin;
    }

    // c est pour construire copie
    public Mur(Mur autre) {
        this.debut = new Point(autre.debut);
        this.fin = new Point(autre.fin);
    }

    public Point getDebut() { return new Point(debut); } 
    public Point getFin() { return new Point(fin); }     

    public double longueur() {
        double dx = fin.getX() - debut.getX();
        double dy = fin.getY() - debut.getY();
        return Math.sqrt(dx * dx + dy * dy);
    }

    public boolean contient(Point p, double tol) {
        double distance = distancePointSegment(p);
        return distance <= tol;
    }

    private double distancePointSegment(Point p) {
        double dx = fin.getX() - debut.getX();
        double dy = fin.getY() - debut.getY();
        double t = ((p.getX() - debut.getX()) * dx + (p.getY() - debut.getY()) * dy) / (dx*dx + dy*dy);
        t = Math.max(0, Math.min(1, t));
        double projX = debut.getX() + t * dx;
        double projY = debut.getY() + t * dy;
        return Math.hypot(p.getX() - projX, p.getY() - projY);
    }
}

