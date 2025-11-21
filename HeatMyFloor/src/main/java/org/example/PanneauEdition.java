package org.example;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.services.SelectionListener;
import org.example.domain.services.SelectionService;
import org.example.domain.vue.IVueMeuble;
import org.example.domain.vue.IVuePiece;

import javax.swing.*;
import java.awt.*;

public class PanneauEdition extends JPanel implements SelectionListener {

    private final SelectionService selectionService;
    private final ControleurHeatMyFloor controleur;

    private JLabel titreSelectionLabel;
    private JLabel typeLabel;
    private JLabel posLabel;
    private JLabel dimLabel;

    public PanneauEdition(SelectionService selectionService,
                          ControleurHeatMyFloor controleur) {
        this.selectionService = selectionService;
        this.controleur = controleur;

        initUI();

        // 🔗 s'abonner aux changements de sélection
        this.selectionService.addListener(this);
    }

    private void initUI() {
        setLayout(new BorderLayout());

        // Couleur bande droite
        setBackground(new Color(191, 217, 227)); // #BFD9E3
        setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(160, 180, 190)));

        JPanel contenu = new JPanel();
        contenu.setOpaque(false);
        contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
        contenu.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        titreSelectionLabel = new JLabel("Sélection : aucune");
        titreSelectionLabel.setFont(new Font("Arial", Font.BOLD, 16));

        typeLabel = new JLabel("Type : -");
        posLabel  = new JLabel("Position : -");
        dimLabel  = new JLabel("Dimensions : -");

        contenu.add(titreSelectionLabel);
        contenu.add(Box.createVerticalStrut(15));
        contenu.add(typeLabel);
        contenu.add(Box.createVerticalStrut(5));
        contenu.add(posLabel);
        contenu.add(Box.createVerticalStrut(5));
        contenu.add(dimLabel);

        add(contenu, BorderLayout.NORTH);
    }

    @Override
    public void onSelectionChanged(Object nouvelleSelection) {

        // 1) Rien sélectionné
        if (nouvelleSelection == null) {
            titreSelectionLabel.setText("Sélection : aucune");
            typeLabel.setText("Type : -");
            posLabel.setText("Position : -");
            dimLabel.setText("Dimensions : -");
            return;
        }

        // 2) Meuble
        if (nouvelleSelection instanceof IVueMeuble m) {
            titreSelectionLabel.setText("Sélection : meuble");
            typeLabel.setText("Type : " + m.getType());

            posLabel.setText(String.format(
                    "Position : x=%.1f\", y=%.1f\"",
                    m.getX(), m.getY()
            ));

            dimLabel.setText(String.format(
                    "Dimensions : %.1f\" x %.1f\"",
                    m.getLargeur(), m.getLongueur()
            ));
            return;
        }

        // 3) Pièce (VuePiece venant du contrôleur)
        IVuePiece vuePiece = controleur.getPiece();
        if (vuePiece != null && nouvelleSelection == vuePiece) {
            titreSelectionLabel.setText("Sélection : pièce");
            typeLabel.setText("Type : pièce rectangulaire");
            posLabel.setText("Position : origine (0,0)");
            dimLabel.setText(String.format(
                    "Dimensions : %.1f\" x %.1f\"",
                    vuePiece.getLargeur(), vuePiece.getLongueur()
            ));
            return;
        }

        // 4) Autres types pour plus tard (thermostat, zones, etc.)
        titreSelectionLabel.setText("Sélection : " + nouvelleSelection.getClass().getSimpleName());
        typeLabel.setText("Type : (non géré encore)");
        posLabel.setText("Position : -");
        dimLabel.setText("Dimensions : -");
    }
}
