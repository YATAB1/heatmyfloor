package org.example.domain.services;

import org.example.domain.controleur.ControleurHeatMyFloor;

/**
 * Commande pour modifier le thermostat (Undo / Redo).
 */
public class CommandeModifierThermostat implements Commande {

    private final ControleurHeatMyFloor controleur;
    private final Integer ancienIndexMur;
    private final Double ancienOffsetPouces;
    private final Integer nouveauIndexMur;
    private final Double nouveauOffsetPouces;

    public CommandeModifierThermostat(ControleurHeatMyFloor controleur,
                                      Integer ancienIndexMur,
                                      Double ancienOffsetPouces,
                                      Integer nouveauIndexMur,
                                      Double nouveauOffsetPouces) {
        this.controleur = controleur;
        this.ancienIndexMur = ancienIndexMur;
        this.ancienOffsetPouces = ancienOffsetPouces;
        this.nouveauIndexMur = nouveauIndexMur;
        this.nouveauOffsetPouces = nouveauOffsetPouces;
    }

    @Override
    public void annuler() {
        if (ancienIndexMur == null || ancienOffsetPouces == null) {
            // Pas de thermostat avant, on supprime le thermostat actuel
            controleur.supprimerThermostat();
        } else {
            controleur.definirThermostatPouces(ancienIndexMur, ancienOffsetPouces);
        }
    }

    @Override
    public void refaire() {
        if (nouveauIndexMur == null || nouveauOffsetPouces == null) {
            // Pas de thermostat après, on ne fait rien
            return;
        }
        controleur.definirThermostatPouces(nouveauIndexMur, nouveauOffsetPouces);
    }
}
