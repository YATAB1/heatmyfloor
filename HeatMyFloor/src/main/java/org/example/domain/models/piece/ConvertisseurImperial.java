package org.example.domain.models.piece;

public final class ConvertisseurImperial {

    private ConvertisseurImperial() {}  // empêche l’instanciation

    public static double feetInchesToInches(int pieds, double pouces) {
        return pieds * 12.0 + pouces;
    }

    public static int inchesToFeet(double totalPouces) {
        return (int) (totalPouces / 12.0);
    }

    public static double inchesRemainder(double totalPouces) {
        return totalPouces % 12.0;
    }

    public static double poucesVersCm(double pouces) {
        return pouces * 2.54;
    }

    public static double cmVersPouces(double cm) {
        return cm / 2.54;
    }
}
