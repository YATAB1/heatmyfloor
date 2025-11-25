package org.example.domain.vue;

public interface IVueElementChauffant {
    // coordonnées/tailles en pouces, prêtes pour l’affichage
    double getX();
    double getY();
    double getLargeur();
    double getLongueur();

    int getIndexMur();
    double getOffset();
    double getLongueurMurale();
    double getProfondeur();
}
