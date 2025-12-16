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

    /**
     * Formate une valeur en pouces au format impérial X' Y'' Z/W (pieds, pouces et fraction).
     * Exemple: 14.5 pouces -> "1' 2'' 1/2"
     */
    public static String formaterPiedsPouces(double totalPouces) {
        int pieds = inchesToFeet(totalPouces);
        double poucesRestants = inchesRemainder(totalPouces);
        
        int poucesEntiers = (int) poucesRestants;
        double fraction = poucesRestants - poucesEntiers;
        
        StringBuilder result = new StringBuilder();
        
        if (pieds > 0) {
            result.append(pieds).append("'");
        }
        
        if (poucesEntiers > 0 || fraction > 0.001) {
            if (pieds > 0) {
                result.append(" ");
            }
            result.append(poucesEntiers);
            
            // Convertir la fraction en fraction commune (1/2, 1/4, 1/8, 1/16, etc.)
            if (fraction > 0.001) {
                String fractionStr = convertirFraction(fraction);
                if (!fractionStr.isEmpty()) {
                    result.append("'' ").append(fractionStr);
                } else {
                    result.append("''");
                }
            } else {
                result.append("''");
            }
        } else if (pieds == 0) {
            result.append("0''");
        }
        
        return result.toString();
    }
    
    /**
     * Convertit une fraction décimale en fraction commune (ex: 0.5 -> "1/2", 0.25 -> "1/4").
     */
    private static String convertirFraction(double fraction) {
        // Fractions communes utilisées en construction (1/2, 1/4, 1/8, 1/16, 3/4, 3/8, etc.)
        double[] fractions = {1.0/2, 1.0/4, 3.0/4, 1.0/8, 3.0/8, 5.0/8, 7.0/8, 1.0/16, 3.0/16, 5.0/16, 7.0/16, 9.0/16, 11.0/16, 13.0/16, 15.0/16};
        String[] fractionsStr = {"1/2", "1/4", "3/4", "1/8", "3/8", "5/8", "7/8", "1/16", "3/16", "5/16", "7/16", "9/16", "11/16", "13/16", "15/16"};
        
        double tolerance = 0.01;
        for (int i = 0; i < fractions.length; i++) {
            if (Math.abs(fraction - fractions[i]) < tolerance) {
                return fractionsStr[i];
            }
        }
        
        // Si aucune fraction commune ne correspond, arrondir à 1/16 près
        int numerateur = (int) Math.round(fraction * 16);
        if (numerateur > 0 && numerateur < 16) {
            // Simplifier la fraction
            int pgcd = pgcd(numerateur, 16);
            return (numerateur / pgcd) + "/" + (16 / pgcd);
        }
        
        return "";
    }
    
    /**
     * Calcule le PGCD (Plus Grand Commun Diviseur) de deux nombres.
     */
    private static int pgcd(int a, int b) {
        while (b != 0) {
            int temp = b;
            b = a % b;
            a = temp;
        }
        return a;
    }
}
