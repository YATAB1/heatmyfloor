package org.example;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.grille.NoeudGrille;
import org.example.domain.services.GestionnaireAnnulation;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class FilPanel extends JPanel {

    private final JSpinner spinPasMembrane;
    private final JSpinner spinLongueurFilPieds;
    private final JSpinner spinDistanceMin;

    private final JLabel lblLongueurPouces;
    private final JLabel messageLabel;

    private final ControleurHeatMyFloor controleur;
    private final EditorPanel editorPanel;
    private final GestionnaireAnnulation gestionnaireAnnulation;

    private final JToggleButton btnModeManuel;
    private boolean modeManuel = false;

    public FilPanel(ControleurHeatMyFloor controleur,
                    EditorPanel editorPanel,
                    JLabel filInfoLabel, // gardé pour compat (même si pas utilisé ici)
                    GestionnaireAnnulation gestionnaireAnnulation) {

        this.controleur = controleur;
        this.editorPanel = editorPanel;
        this.gestionnaireAnnulation = gestionnaireAnnulation;

        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        setPreferredSize(new Dimension(0, 34));

        // Layout propre (aligné)
        setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.insets = new Insets(0, 6, 0, 6);
        c.anchor = GridBagConstraints.WEST;

        // --- Pas membrane ---
        c.gridx = 0;
        add(new JLabel("Pas membrane (po) :"), c);

        spinPasMembrane = new JSpinner(new SpinnerNumberModel(8, 1, 24, 1));
        spinPasMembrane.setToolTipText("Espacement de la grille / membrane (en pouces).");
        c.gridx = 1;
        add(spinPasMembrane, c);

        spinPasMembrane.addChangeListener(e -> {
            if (controleur == null) return;
            double pas = ((Number) spinPasMembrane.getValue()).doubleValue();
            controleur.genererGrille(pas);
            if (editorPanel != null) editorPanel.repaint();
        });

        // --- Longueur max ---
        c.gridx = 2;
        add(new JLabel("Longueur max (pi) :"), c);

        spinLongueurFilPieds = new JSpinner(new SpinnerNumberModel(80, 10, 2000, 10));
        spinLongueurFilPieds.setToolTipText("Longueur maximale autorisée du fil (en pieds).");
        c.gridx = 3;
        add(spinLongueurFilPieds, c);

        lblLongueurPouces = new JLabel();
        lblLongueurPouces.setForeground(new Color(90, 90, 90));
        c.gridx = 4;
        add(lblLongueurPouces, c);

        spinLongueurFilPieds.addChangeListener(e -> refreshLongueurAffichage());
        refreshLongueurAffichage();

        // --- Distance min ---
        c.gridx = 5;
        add(new JLabel("Dist. min (po) :"), c);

        spinDistanceMin = new JSpinner(new SpinnerNumberModel(6, 1, 24, 1));
        spinDistanceMin.setToolTipText("Distance minimale entre deux brins du fil (en pouces).");
        c.gridx = 6;
        add(spinDistanceMin, c);

        // --- Boutons ---
        JButton btnInit = new JButton("Initialiser / recalculer");
        btnInit.setToolTipText("Recalcule la grille + prépare les paramètres du fil.");
        btnInit.addActionListener(e -> handleInit());
        c.gridx = 7;
        add(btnInit, c);

        JButton btnAuto = new JButton("Générer automatiquement");
        btnAuto.setToolTipText("Génère un fil automatiquement (peut prendre quelques secondes).");
        btnAuto.addActionListener(e -> handleAuto(btnAuto));
        c.gridx = 8;
        add(btnAuto, c);

        btnModeManuel = new JToggleButton("Manuel");
        btnModeManuel.setFocusPainted(false);
        btnModeManuel.setToolTipText("Active le tracé manuel (clic sur les noeuds).");
        btnModeManuel.addActionListener(e -> {
            modeManuel = btnModeManuel.isSelected();
            btnModeManuel.setText(modeManuel ? "Manuel ✓" : "Manuel");
            if (editorPanel != null) editorPanel.repaint();
        });
        c.gridx = 9;
        add(btnModeManuel, c);

        // --- Message (à droite) ---
        messageLabel = new JLabel(" ");
        messageLabel.setForeground(new Color(60, 60, 60));
        c.gridx = 10;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        add(messageLabel, c);

        setVisible(false);
    }

    private void refreshLongueurAffichage() {
        double pieds = ((Number) spinLongueurFilPieds.getValue()).doubleValue();
        double pouces = pieds * 12.0;
        lblLongueurPouces.setText(String.format("(%.0f po)", pouces));
    }

    private void handleInit() {
        if (controleur == null) return;

        double pas = ((Number) spinPasMembrane.getValue()).doubleValue();
        double longueurPieds = ((Number) spinLongueurFilPieds.getValue()).doubleValue();
        double distMin = ((Number) spinDistanceMin.getValue()).doubleValue();

        controleur.initialiserFil(pas, longueurPieds, distMin);

        String err = controleur.getDerniereErreurFil();
        setMessage(err == null ? "" : err);

        if (editorPanel != null) editorPanel.repaint();
    }

    private void handleAuto(JButton btnAuto) {
        if (controleur == null) return;

        // Debug: vérifier le contrôleur
        System.out.println("FilPanel controleur = " + System.identityHashCode(controleur));

        double longueurPieds = ((Number) spinLongueurFilPieds.getValue()).doubleValue();
        double distanceMaxPouces = longueurPieds * 12.0;

        // Sauvegarder ancien chemin (undo/redo)
        List<NoeudGrille> ancienChemin = null;
        if (controleur.getFil() != null && controleur.getFil().getChemin() != null) {
            ancienChemin = new ArrayList<>(controleur.getFil().getChemin());
        }
        List<NoeudGrille> finalAncienChemin = ancienChemin;

        setMessage("Génération en cours...");
        btnAuto.setEnabled(false);

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                // ✅ Une seule génération (pas deux)
                controleur.genererFilAutomatique(distanceMaxPouces);
                return null;
            }

            @Override
            protected void done() {
                String err = controleur.getDerniereErreurFil();
                setMessage(err == null ? "" : err);

                // Enregistrer commande undo/redo
                if (gestionnaireAnnulation != null) {
                    List<NoeudGrille> nouveauChemin = null;
                    if (controleur.getFil() != null && controleur.getFil().getChemin() != null) {
                        nouveauChemin = new ArrayList<>(controleur.getFil().getChemin());
                    }

                    org.example.domain.services.CommandeModifierFil cmd =
                            new org.example.domain.services.CommandeModifierFil(controleur, finalAncienChemin, nouveauChemin);
                    gestionnaireAnnulation.enregistrer(cmd);
                }

                if (editorPanel != null) editorPanel.repaint();
                btnAuto.setEnabled(true);
            }
        };

        worker.execute();
    }

    public void setMessage(String msg) {
        if (msg == null || msg.isBlank()) {
            messageLabel.setText(" ");
        } else {
            messageLabel.setText(msg);
        }
    }

    public boolean isModeManuel() {
        return modeManuel;
    }

    public void showPanel(boolean visible) {
        setVisible(visible);
    }
}
