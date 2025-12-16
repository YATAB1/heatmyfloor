package org.example.domain.models.grille;

/**
 * Noeud spécial représentant le thermostat.
 * Il est dans le chemin du fil, donc le fil commence "au thermostat".
 */
public final class NoeudThermostat extends NoeudGrille {

    public static final int COL_SPECIAL = Integer.MIN_VALUE / 2;
    public static final int ROW_SPECIAL = Integer.MIN_VALUE / 2;

    public NoeudThermostat(double xPouces, double yPouces) {
        super(COL_SPECIAL, ROW_SPECIAL, xPouces, yPouces);
    }

    @Override
    public String id() { return "THERMOSTAT"; }

    @Override
    public String toString() {
        return "ThermostatNode @(" + getXPouces() + "," + getYPouces() + ")";
    }
}
