package org.example.domain.services;

public class OptionsApplication {
    public enum UniteImperiale {
        POUCES("Pouces (in)"),
        PIEDS("Pieds (ft)"),
        YARDS("Yards (yd)");
        
        private final String label;
        
        UniteImperiale(String label) {
            this.label = label;
        }
        
        public String getLabel() {
            return label;
        }
    }
    
    private static UniteImperiale uniteCourante = UniteImperiale.POUCES;
    
    public static UniteImperiale getUniteCourante() {
        return uniteCourante;
    }
    
    public static void setUniteCourante(UniteImperiale unite) {
        if (unite == null) {
            throw new IllegalArgumentException("L'unité ne peut pas être null");
        }
        uniteCourante = unite;
    }
    
    public static double convertirVersPouces(double valeur, UniteImperiale unite) {
        switch (unite) {
            case POUCES:
                return valeur;
            case PIEDS:
                return valeur * 12.0;
            case YARDS:
                return valeur * 36.0;
            default:
                return valeur;
        }
    }
    
    public static double convertirDepuisPouces(double pouces, UniteImperiale unite) {
        switch (unite) {
            case POUCES:
                return pouces;
            case PIEDS:
                return pouces / 12.0;
            case YARDS:
                return pouces / 36.0;
            default:
                return pouces;
        }
    }
}

