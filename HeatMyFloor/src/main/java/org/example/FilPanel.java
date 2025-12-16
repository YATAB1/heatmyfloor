package org.example; // adapte au même package que tes autres panels

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.services.GestionnaireAnnulation;
import org.example.domain.models.grille.NoeudGrille;
import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class FilPanel extends JPanel {

    private final JSpinner spinPasMembrane;
    private final JSpinner spinLongueurFil;
    private final JSpinner spinDistanceEntreFils;

    private final ControleurHeatMyFloor controleur;
    private final EditorPanel editorPanel;
    private final JLabel filInfoLabel;
    private final GestionnaireAnnulation gestionnaireAnnulation;

    private final JLabel messageLabel;

    private JToggleButton btnModeManuel;
    private boolean modeManuel = false;


    public FilPanel(ControleurHeatMyFloor controleur,
                    EditorPanel editorPanel,
                    JLabel filInfoLabel,
                    GestionnaireAnnulation gestionnaireAnnulation) {
        this.controleur = controleur;
        this.editorPanel = editorPanel;
        this.filInfoLabel = filInfoLabel;
        this.gestionnaireAnnulation = gestionnaireAnnulation;

        setLayout(new FlowLayout(FlowLayout.LEFT));
        setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        setOpaque(false); // laisse la couleur de la statusBar
        // Hauteur fixe "barre"
        setPreferredSize(new Dimension(0, 30));
        add(new JLabel("Fil chauffant :"));

        // Pas de la membrane (en pouces)
        add(new JLabel("Pas (po):"));
        spinPasMembrane = new JSpinner(new SpinnerNumberModel(2, 1, 24, 1));
        spinPasMembrane.addChangeListener(e -> {
            if (controleur == null) return;

            double pas = ((Number) spinPasMembrane.getValue()).doubleValue();

            // Regen grille immédiatement (pièce rect OU irrégulière)
            controleur.genererGrille(pas);

            // Optionnel (selon votre décision) : changer le pas invalide l’ancien fil
            // controleur.supprimerFil();

            if (editorPanel != null) editorPanel.repaint();
        });

        add(spinPasMembrane);

        // Longueur du fil (en pieds)
        add(new JLabel("Longueur (pi):"));
        spinLongueurFil = new JSpinner(new SpinnerNumberModel(80, 10, 1000, 10));
        add(spinLongueurFil);

        // Distance minimale entre fils (en pouces)
        add(new JLabel("Dist. min (po):"));
        spinDistanceEntreFils = new JSpinner(new SpinnerNumberModel(3, 1, 24, 1));
        add(spinDistanceEntreFils);

        JButton btnInit = new JButton("Initialiser / recalculer");
        btnInit.addActionListener(e -> handleInit());
        add(btnInit);

        JButton btnAuto = new JButton("Générer automatiquement");
        btnAuto.addActionListener(e -> handleAuto());
        add(btnAuto);

        btnModeManuel = new JToggleButton("Manuel");
        btnModeManuel.setFocusPainted(false);
        btnModeManuel.addActionListener(e -> {
            modeManuel = btnModeManuel.isSelected();
            btnModeManuel.setText(modeManuel ? "Manuel ✓" : "Manuel");

            // optionnel: quand on passe en manuel, on ne génère pas automatiquement

            if (editorPanel != null) editorPanel.repaint();
        });
        add(btnModeManuel); // mets-le où tu places tes autres boutons



        //  petit label pour afficher les messages d'erreur/info
        messageLabel = new JLabel(" ");
        add(messageLabel);

        // Par défaut : caché, visible seulement en mode Fil
        setVisible(false);
    }

    private void handleInit() {
        double pas = ((Number) spinPasMembrane.getValue()).doubleValue();
        double longueur = ((Number) spinLongueurFil.getValue()).doubleValue();
        double distMin = ((Number) spinDistanceEntreFils.getValue()).doubleValue();

        controleur.initialiserFil(pas, longueur, distMin);

        setMessage(controleur.getDerniereErreurFil());

        if (editorPanel != null) editorPanel.repaint();
    }

//    private void handleAuto() {
//        double longueurPieds = ((Number) spinLongueurFil.getValue()).doubleValue();
//        double distanceMaxPouces = longueurPieds * 12.0;
//
//        // distanceMinEntreFilsPouces est déjà une config interne via initialiserFil()
//        controleur.genererFilAutomatique(distanceMaxPouces);
//
//        setMessage(controleur.getDerniereErreurFil());
//
//        if (editorPanel != null) editorPanel.repaint();
//
//        System.out.println("FilPanel controleur = " + System.identityHashCode(controleur));
//
//    }

    private void handleAuto() {
        if (controleur == null) return;

        System.out.println("FilPanel controleur = " + System.identityHashCode(controleur));


        double longueurPieds = ((Number) spinLongueurFil.getValue()).doubleValue();
        double distanceMaxPouces = longueurPieds * 12.0;

        // Sauvegarder l'ancien chemin pour undo/redo
        List<NoeudGrille> ancienChemin = null;
        if (controleur.getFil() != null) {
            ancienChemin = new ArrayList<>(controleur.getFil().getChemin());
        }

        // distanceMinEntreFilsPouces est déjà une config interne via initialiserFil()
        controleur.genererFilAutomatique(distanceMaxPouces);
        // (optionnel) Message UI
        setMessage("Génération en cours...");

        // Désactiver le bouton pour éviter double-clic
        // (si tu as la ref au bouton, sinon ignore)
        // btnAuto.setEnabled(false);

        List<NoeudGrille> finalAncienChemin = ancienChemin;
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                // IMPORTANT : ici on n'est plus sur l'EDT
                controleur.genererFilAutomatique(distanceMaxPouces);
                return null;
            }

            @Override
            protected void done() {
                // Retour sur l'EDT : on peut repaint / MAJ message
                String err = controleur.getDerniereErreurFil();
                setMessage(err == null ? "" : err);

        // Enregistrer la commande undo/redo
        if (gestionnaireAnnulation != null) {
            List<NoeudGrille> nouveauChemin = null;
            if (controleur.getFil() != null) {
                nouveauChemin = new ArrayList<>(controleur.getFil().getChemin());
            }
            org.example.domain.services.CommandeModifierFil cmd =
                new org.example.domain.services.CommandeModifierFil(controleur, finalAncienChemin, nouveauChemin);
            gestionnaireAnnulation.enregistrer(cmd);
        }

        if (editorPanel != null) editorPanel.repaint();
                if (editorPanel != null) editorPanel.repaint();

                // btnAuto.setEnabled(true);
            }

            //System.out.println("FilPanel controleur = " + System.identityHashCode(controleur));

        };

        worker.execute();
    }


    public boolean isModeManuel() { return modeManuel; }


    public void showPanel(boolean visible) {
        setVisible(visible);
    }

    // Permet à l'EditorPanel ou à d'autres classes de changer le message
    public void setMessage(String msg) {
        if (msg == null || msg.isEmpty()) {
            messageLabel.setText(" ");
        } else {
            messageLabel.setText(msg);
        }
    }
}
