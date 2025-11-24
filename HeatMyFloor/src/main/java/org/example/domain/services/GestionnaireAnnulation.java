package org.example.domain.services;

import java.util.ArrayDeque;
import java.util.Deque;

public class GestionnaireAnnulation {

    private final Deque<Commande> pileAnnulation   = new ArrayDeque<>();
    private final Deque<Commande> pileRetablissement = new ArrayDeque<>();

    /** Enregistrer une nouvelle commande (après qu'elle ait été exécutée). */
    public void enregistrer(Commande commande) {
        if (commande == null) return;
        pileAnnulation.push(commande);
        pileRetablissement.clear(); // une nouvelle action casse le redo
    }

    public boolean peutAnnuler()  { return !pileAnnulation.isEmpty(); }
    public boolean peutRetablir() { return !pileRetablissement.isEmpty(); }

    public void annuler() {
        if (!peutAnnuler()) return;
        Commande c = pileAnnulation.pop();
        c.annuler();
        pileRetablissement.push(c);
    }

    public void retablir() {
        if (!peutRetablir()) return;
        Commande c = pileRetablissement.pop();
        c.refaire();
        pileAnnulation.push(c);
    }
}
