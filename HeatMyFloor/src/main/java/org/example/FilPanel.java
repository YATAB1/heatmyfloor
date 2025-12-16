package org.example; // adapte au même package que tes autres panels

import org.example.domain.controleur.ControleurHeatMyFloor;
import javax.swing.*;
import java.awt.*;

public class FilPanel extends JPanel {

    private final JSpinner spinPasMembrane;
    private final JSpinner spinLongueurFil;
    private final JSpinner spinDistanceEntreFils;

    private final ControleurHeatMyFloor controleur;
    private final EditorPanel editorPanel;
    private final JLabel filInfoLabel;

    private final JLabel messageLabel;   // <--- nouveau


    public FilPanel(ControleurHeatMyFloor controleur,
                    EditorPanel editorPanel,
                    JLabel filInfoLabel) {
        this.controleur = controleur;
        this.editorPanel = editorPanel;
        this.filInfoLabel = filInfoLabel;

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


        //  petit label pour afficher les messages d'erreur/info
        messageLabel = new JLabel(" ");
        add(messageLabel);

        // Par défaut : caché, visible seulement en mode Fil
        setVisible(false);
    }

//    private void handleInit() {
//        double pas = ((Number) spinPasMembrane.getValue()).doubleValue();
//        double longueur = ((Number) spinLongueurFil.getValue()).doubleValue();
//        double distMin = ((Number) spinDistanceEntreFils.getValue()).doubleValue();
//
//        controleur.initialiserFil(pas, longueur, distMin);
//
//        // 🔒 Sécurité si jamais on a passé null
//        if (filInfoLabel != null) {
//            filInfoLabel.setText(String.format(
//                    "Fil: pas=%.0f po, longueur=%.0f pi, dist min=%.0f po",
//                    pas, longueur, distMin
//            ));
//        }
//
//        if (editorPanel != null) {
//            editorPanel.repaint();
//        }
//    }
//
//    private void handleAuto() {
//        double longueurPieds = ((Number) spinLongueurFil.getValue()).doubleValue();
//        double longueurMaxPouces = longueurPieds * 12.0;
//
//        controleur.genererFilAutomatique(longueurMaxPouces);
//        String err = controleur.getDerniereErreurFil();
//        if (err != null) {
//            setMessage(err);
//        } else {
//            setMessage("Auto: fil généré.");
//        }
//        if (editorPanel != null) editorPanel.repaint();
//    }


    private void handleInit() {
        double pas = ((Number) spinPasMembrane.getValue()).doubleValue();
        double longueur = ((Number) spinLongueurFil.getValue()).doubleValue();
        double distMin = ((Number) spinDistanceEntreFils.getValue()).doubleValue();

        controleur.initialiserFil(pas, longueur, distMin);

        setMessage(controleur.getDerniereErreurFil());

        if (editorPanel != null) editorPanel.repaint();
    }

    private void handleAuto() {
        double longueurPieds = ((Number) spinLongueurFil.getValue()).doubleValue();
        double distanceMaxPouces = longueurPieds * 12.0;

        // distanceMinEntreFilsPouces est déjà une config interne via initialiserFil()
        controleur.genererFilAutomatique(distanceMaxPouces);

        setMessage(controleur.getDerniereErreurFil());

        if (editorPanel != null) editorPanel.repaint();
    }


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
