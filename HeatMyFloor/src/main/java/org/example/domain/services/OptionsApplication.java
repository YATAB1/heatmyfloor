package org.example.domain.services;

public class OptionsApplication {
    public enum UniteImperiale {
        POUCES("Pouces (in)"),
        PIEDS("Pieds (ft)"),
        PIEDS_POUCES("Pieds et pouces (ft' in\")");
        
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
            case PIEDS_POUCES:
                // Pour pieds et pouces, on ne convertit pas directement
                // Cette méthode n'est pas utilisée pour PIEDS_POUCES
                return valeur;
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
            case PIEDS_POUCES:
                // Pour pieds et pouces, on ne convertit pas directement
                // Le formatage se fait avec formaterPiedsPouces()
                return pouces;
            default:
                return pouces;
        }
    }
}

