package org.example;

import org.example.GUI.MeubleAddPanel;
import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.piece.Mur;
import org.example.domain.models.piece.Piece;
import org.example.domain.vue.IVueElementChauffant;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.List;

import static org.example.domain.models.piece.ConvertisseurImperial.cmVersPouces;

public class ToolPanel extends JPanel {
    private JToggleButton selectedButton;
    private final EditorPanel editorPanel;

    // --- Sélection (cartes) ---
    private final CardLayout selectionCards = new CardLayout();
    private final JPanel selectionPanel = new JPanel(selectionCards);
    private final JPanel selectionEmpty = new JPanel(new GridBagLayout());
    private final JPanel selectionMeuble = new JPanel();
    private final JPanel selectionElem  = new JPanel();

    // Widgets Meuble
    private JSpinner spMeubleLargeur;
    private JSpinner spMeubleLongueur;
    private JButton  btMeubleApply;
    private JButton  btMeubleDelete;

    // Widgets Élément chauffant (panneau Sélection)
    private JSpinner spSelOffset;
    private JComboBox<String> cbSelOffsetUnit;
    private JSpinner spSelLongueur;
    private JComboBox<String> cbSelLongueurUnit;
    private JSpinner spSelProfondeur;
    private JComboBox<String> cbSelProfondeurUnit;
    private JComboBox<String> cbSelMur;
    private JButton  btElemApply;
    private JButton  btElemDelete;

    // Widgets Élément chauffant (Ajout)
    private JSpinner spAddOffset;
    private JComboBox<String> cbAddOffsetUnit;
    private JSpinner spAddLongueur;
    private JComboBox<String> cbAddLongueurUnit;
    private JSpinner spAddProfondeur;
    private JComboBox<String> cbAddProfondeurUnit;
    private JComboBox<String> cbAddMur;

    // Panneau de contrôle création pièce irrégulière
    private JPanel pieceCreationControlPanel;
    private JLabel pieceCreationStatusLabel;
    private JButton btFinaliserPiece;
    private JButton btAnnulerPiece;


    // yassine tabet
    // Widgets Thermostat
    private JSpinner spThermoOffset;
    private JComboBox<String> cbThermoOffsetUnit;
    private JComboBox<MurItem> cbThermoMur;

    private final ControleurHeatMyFloor controleur;


    public ToolPanel(EditorPanel editorPanel,ControleurHeatMyFloor controleur) {
        this.editorPanel = editorPanel;

        this.controleur = controleur;


        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(350, 600));
        setMinimumSize(new Dimension(300, 400));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(10, 10, 10, 10));
        content.setBackground(new Color(245, 245, 245));

        JScrollPane scroller = new JScrollPane(
                content,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );
        scroller.setBorder(null);
        scroller.getVerticalScrollBar().setUnitIncrement(16);
        add(scroller, BorderLayout.CENTER);

        JLabel titleLabel = new JLabel("Outils");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(titleLabel);
        content.add(Box.createVerticalStrut(12));

        content.add(createPieceSection());
        content.add(Box.createVerticalStrut(10));

        content.add(new MeubleAddPanel(editorPanel));
        content.add(Box.createVerticalStrut(10));
        content.add(createThermostatSection());

        content.add(createElementsAddSection());
        content.add(Box.createVerticalStrut(12));

        buildSelectionCards();
        selectionPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(selectionPanel);

        content.add(Box.createVerticalGlue());

        // Synchronisation avec la sélection d'élément chauffant dans l'EditorPanel
        editorPanel.addElementSelectionListener(idx -> refreshSelectionUI());

        // Synchronisation avec la création de pièce irrégulière
        editorPanel.addPieceCreationListener(() -> refreshPieceCreationPanel());

        refreshSelectionUI();
        refreshPieceCreationPanel();
        remplirListeMurs(); // Remplir les listes de murs au démarrage
        refreshThermostatMurs();

    }

    /* ====================== Sections ====================== */

    // ================== Section "Nouvelle pièce" ==================
    private JPanel createPieceSection() {
        JPanel p = titledBox("Nouvelle pièce (rectangulaire)");

        // Longueur (X)
        JPanel rowLong = rowWithLabel("Longueur (X)");
        JSpinner spLongVal = spinner(12.0, 1.0, 500.0, 0.5);
        JComboBox<String> cbLongUnit = unitCombo();      // Pouces / Pieds / cm
        cbLongUnit.setSelectedItem("Pieds");             // par défaut : pieds
        rowLong.add(pair(spLongVal, cbLongUnit), BorderLayout.EAST);
        p.add(rowLong);
        p.add(Box.createVerticalStrut(4));

        // Largeur (Y)
        JPanel rowLarg = rowWithLabel("Largeur (Y)");
        JSpinner spLargVal = spinner(8.0, 1.0, 500.0, 0.5);
        JComboBox<String> cbLargUnit = unitCombo();
        cbLargUnit.setSelectedItem("Pieds");
        rowLarg.add(pair(spLargVal, cbLargUnit), BorderLayout.EAST);
        p.add(rowLarg);
        p.add(Box.createVerticalStrut(8));

        // Bouton : crée une NOUVELLE pièce et efface l'ancienne
        JButton btCreer = primaryButton("Créer nouvelle pièce", () -> {
            double longVal  = ((Number) spLongVal.getValue()).doubleValue();
            double largVal  = ((Number) spLargVal.getValue()).doubleValue();
            String longUnit = (String) cbLongUnit.getSelectedItem();
            String largUnit = (String) cbLargUnit.getSelectedItem();

            double longueurFt = toFeet(longVal, longUnit);
            double largeurFt  = toFeet(largVal, largUnit);

            if (longueurFt <= 0 || largeurFt <= 0) {
                JOptionPane.showMessageDialog(
                        this,
                        "Les dimensions doivent être > 0.",
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }

            // crée la nouvelle pièce (efface meubles + éléments, etc.)
            editorPanel.nouvellePieceRectangulairePieds(longueurFt, largeurFt);
            remplirListeMurs(); // Mettre à jour la liste des murs
        });
        p.add(btCreer);

        p.add(Box.createVerticalStrut(8));

        // Bouton : créer une pièce irrégulière en mode interactif
        JButton btCreerIrreguliere = secondaryButton("Créer pièce irrégulière", () -> {
            // Activer directement le mode (pas de popup de confirmation)
            editorPanel.activerModeCreationPieceIrreguliere();
            refreshPieceCreationPanel();
        });
        p.add(btCreerIrreguliere);

        // Panneau de contrôle pour la création de pièce irrégulière
        pieceCreationControlPanel = createPieceCreationControlPanel();
        p.add(pieceCreationControlPanel);

        return p;
    }

    private double toFeet(double value, String unit) {
        switch (unit) {
            case "Pouces":
                return value / 12.0;
            case "cm":
                return cmVersPouces(value) / 12.0;
            case "Pieds":
            default:
                return value;
        }
    }

    /**
     * Crée le panneau de contrôle pour la création de pièce irrégulière.
     */
    private JPanel createPieceCreationControlPanel() {
        JPanel p = titledBox("Création pièce irrégulière");
        p.setVisible(false); // Caché par défaut

        pieceCreationStatusLabel = new JLabel("Mode création activé");
        pieceCreationStatusLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        pieceCreationStatusLabel.setForeground(new Color(100, 100, 100));
        pieceCreationStatusLabel.setBorder(new EmptyBorder(4, 8, 4, 8));
        pieceCreationStatusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(pieceCreationStatusLabel);

        p.add(Box.createVerticalStrut(4));

        JLabel instructionLabel = new JLabel("<html><small>" +
                "• Clic gauche : ajouter un point<br>" +
                "• Clic droit : supprimer dernier point<br>" +
                "• Échap : annuler<br>" +
                "• Minimum 3 points requis</small></html>");
        instructionLabel.setBorder(new EmptyBorder(4, 8, 4, 8));
        instructionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(instructionLabel);

        JLabel warningLabel = new JLabel("<html><small><font color='orange'>" +
                "⚠ Attention : La création effacera tous les meubles et éléments chauffants actuels.</font></small></html>");
        warningLabel.setBorder(new EmptyBorder(4, 8, 8, 8));
        warningLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(warningLabel);

        p.add(Box.createVerticalStrut(4));

        JPanel buttonPanel = new JPanel(new GridLayout(2, 1, 4, 4));
        buttonPanel.setOpaque(false);
        buttonPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        btFinaliserPiece = new JButton("Finaliser la pièce");
        btFinaliserPiece.setBackground(new Color(70, 150, 70));
        btFinaliserPiece.setForeground(Color.WHITE);
        btFinaliserPiece.setFont(new Font("Arial", Font.BOLD, 11));
        btFinaliserPiece.setAlignmentX(Component.LEFT_ALIGNMENT);
        btFinaliserPiece.setMaximumSize(new Dimension(314, 32));
        btFinaliserPiece.addActionListener(e -> {
            if (editorPanel.finaliserCreationPieceIrreguliere()) {
                refreshPieceCreationPanel();
                remplirListeMurs(); // Mettre à jour la liste des murs après création
                refreshThermostatMurs();

            }
        });
        buttonPanel.add(btFinaliserPiece);

        btAnnulerPiece = new JButton("Annuler");
        btAnnulerPiece.setBackground(new Color(200, 100, 100));
        btAnnulerPiece.setForeground(Color.WHITE);
        btAnnulerPiece.setFont(new Font("Arial", Font.PLAIN, 11));
        btAnnulerPiece.setAlignmentX(Component.LEFT_ALIGNMENT);
        btAnnulerPiece.setMaximumSize(new Dimension(314, 32));
        btAnnulerPiece.addActionListener(e -> {
            editorPanel.annulerModeCreationPieceIrreguliere();
            refreshPieceCreationPanel();
        });
        buttonPanel.add(btAnnulerPiece);

        p.add(buttonPanel);

        return p;
    }

    /**
     * Met à jour l'affichage du panneau de création de pièce irrégulière.
     */
    private void refreshPieceCreationPanel() {
        if (pieceCreationControlPanel == null) return;

        boolean enModeCreation = editorPanel.estEnModeCreationPieceIrreguliere();
        pieceCreationControlPanel.setVisible(enModeCreation);

        if (enModeCreation) {
            int nbPoints = editorPanel.getNombreSommetsEnCours();
            if (nbPoints < 3) {
                pieceCreationStatusLabel.setText("<html>Points : <b>" + nbPoints + "</b> / 3 minimum<br>" +
                        "<font color='red'>Ajoutez " + (3 - nbPoints) + " point(s) supplémentaire(s)</font></html>");
                btFinaliserPiece.setEnabled(false);
            } else {
                pieceCreationStatusLabel.setText("<html>Points : <b>" + nbPoints + "</b><br>" +
                        "<font color='green'>Prêt à finaliser</font></html>");
                btFinaliserPiece.setEnabled(true);
            }
        }
    }

    /** Ajout d'un élément chauffant via le panneau (sans popup) */
    private JPanel createElementsAddSection() {
        JPanel p = titledBox("Éléments chauffants — Ajout");

        // Offset + unité
        JPanel offRow = rowWithLabel("Offset");
        spAddOffset = spinner(0.0, 0.0, 5000.0, 0.5);
        cbAddOffsetUnit = unitCombo();
        offRow.add(pair(spAddOffset, cbAddOffsetUnit), BorderLayout.EAST);
        p.add(offRow);
        p.add(Box.createVerticalStrut(4));

        // Longueur + unité
        JPanel lenRow = rowWithLabel("Longueur");
        spAddLongueur = spinner(24.0, 1.0, 5000.0, 0.5);
        cbAddLongueurUnit = unitCombo();
        lenRow.add(pair(spAddLongueur, cbAddLongueurUnit), BorderLayout.EAST);
        p.add(lenRow);
        p.add(Box.createVerticalStrut(4));

        // Profondeur + unité
        JPanel depRow = rowWithLabel("Profondeur");
        spAddProfondeur = spinner(6.0, 1.0, 5000.0, 0.5);
        cbAddProfondeurUnit = unitCombo();
        depRow.add(pair(spAddProfondeur, cbAddProfondeurUnit), BorderLayout.EAST);
        p.add(depRow);
        p.add(Box.createVerticalStrut(6));

        // Choix du mur
        JPanel murRow = rowWithLabel("Mur");
        cbAddMur = new JComboBox<>();
        cbAddMur.setAlignmentX(Component.LEFT_ALIGNMENT);
        cbAddMur.setPreferredSize(new Dimension(200, 28));
        cbAddMur.setMaximumSize(new Dimension(310, 28));
        murRow.add(cbAddMur, BorderLayout.EAST);
        p.add(murRow);
        // Remplir les murs disponibles
        remplirListeMurs();
        p.add(Box.createVerticalStrut(6));

        JButton add = primaryButton("+ Ajouter élément", this::ajouterElementChauffant);
        p.add(add);
        return p;
    }
    // ================== Section "Thermostat" ==================

    private static class MurItem {
        final int index;
        final org.example.domain.models.piece.Mur mur;

        MurItem(int index, org.example.domain.models.piece.Mur mur) {
            this.index = index;
            this.mur = mur;
        }

        @Override public String toString() {
            // ce qui s’affiche dans la combo
            return "Mur " + index;
        }
    }



    private JPanel createThermostatSection() {
        JPanel p = titledBox("Thermostat");

        // Offset sur le mur
        JPanel offRow = rowWithLabel("Offset sur mur");
        spThermoOffset = spinner(0.0, 0.0, 5000.0, 0.5);
        cbThermoOffsetUnit = unitCombo();
        offRow.add(pair(spThermoOffset, cbThermoOffsetUnit), BorderLayout.EAST);
        p.add(offRow);
        p.add(Box.createVerticalStrut(4));

        // Choix du mur
//        cbThermoMur = new JComboBox<>(new String[]{
//                "Mur haut (0)", "Mur droit (1)", "Mur bas (2)", "Mur gauche (3)"
//        });
        cbThermoMur = new JComboBox<MurItem>(new DefaultComboBoxModel<>());
        cbThermoMur.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        p.add(cbThermoMur);
        p.add(Box.createVerticalStrut(6));

        // Bouton
        JButton btn = primaryButton("Placer thermostat", this::placerThermostatDepuisUI);
        p.add(btn);


        refreshThermostatMurs();


        return p;
    }

    private void refreshThermostatMurs() {
        if (cbThermoMur == null) return;

        DefaultComboBoxModel<MurItem> model = (DefaultComboBoxModel<MurItem>) cbThermoMur.getModel();
        model.removeAllElements();

        if (controleur == null) return;

        org.example.domain.models.piece.Piece piece = controleur.getPieceReelle(); // ou requirePiece dans controleur
        if (piece == null) return;

        java.util.List<org.example.domain.models.piece.Mur> murs = piece.getMurs();
        if (murs == null || murs.isEmpty()) return;
        for (int i = 0; i < murs.size(); i++) {
            model.addElement(new MurItem(i, murs.get(i)));
        }
        //if (model.getSize() > 0) cbThermoMur.setSelectedIndex(0);
        cbThermoMur.setSelectedIndex(0);

    }




    private void ajouterElementChauffant() {
        try {
            int indexMur = cbAddMur.getSelectedIndex();
            double offsetPouces     = toPouces(((Number) spAddOffset.getValue()).doubleValue(),
                    (String) cbAddOffsetUnit.getSelectedItem());
            double longueurPouces   = toPouces(((Number) spAddLongueur.getValue()).doubleValue(),
                    (String) cbAddLongueurUnit.getSelectedItem());
            double profondeurPouces = toPouces(((Number) spAddProfondeur.getValue()).doubleValue(),
                    (String) cbAddProfondeurUnit.getSelectedItem());

            ControleurHeatMyFloor c = editorPanel.getControleur();
            if (c != null) {
                c.ajouterElementChauffantPouces(indexMur, offsetPouces, longueurPouces, profondeurPouces);

                // sélectionner automatiquement le dernier élément ajouté
                List<IVueElementChauffant> vues = c.listerElementsChauffants();
                int newIndex = vues.size() - 1;
                if (newIndex >= 0) {
                    editorPanel.setElementSelectionIndex(newIndex);
                }

                editorPanel.repaint();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ajout impossible : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    /* ================== Sélection (modifier/supprimer) ================== */

    private void buildSelectionCards() {
        // Empty
        JLabel lab = new JLabel("Aucun élément sélectionné");
        lab.setForeground(Color.GRAY);
        selectionEmpty.setOpaque(true);
        selectionEmpty.setBackground(Color.WHITE);
        selectionEmpty.add(lab);

        // Meuble (actuellement non utilisé, mais prêt si besoin)
        selectionMeuble.setLayout(new BoxLayout(selectionMeuble, BoxLayout.Y_AXIS));
        selectionMeuble.setAlignmentX(Component.LEFT_ALIGNMENT);
        selectionMeuble.setBorder(titledBorder("Sélection — Meuble (pouces)"));
        selectionMeuble.setBackground(Color.WHITE);
        selectionMeuble.setMaximumSize(new Dimension(330, Integer.MAX_VALUE));
        spMeubleLargeur  = spinner(24.0, 1.0, 5000.0, 0.5);
        spMeubleLongueur = spinner(24.0, 1.0, 5000.0, 0.5);
        selectionMeuble.add(row("Largeur", spMeubleLargeur));
        selectionMeuble.add(Box.createVerticalStrut(4));
        selectionMeuble.add(row("Longueur", spMeubleLongueur));
        selectionMeuble.add(Box.createVerticalStrut(6));
        JPanel mBtns = new JPanel(new GridLayout(1, 2, 8, 0));
        mBtns.setOpaque(false);
        mBtns.setAlignmentX(Component.LEFT_ALIGNMENT);
        btMeubleApply  = primaryButton("Appliquer", this::appliquerMeuble);
        btMeubleDelete = dangerButton("Supprimer", this::supprimerMeuble);
        mBtns.add(btMeubleApply);
        mBtns.add(btMeubleDelete);
        selectionMeuble.add(mBtns);

        // Élément chauffant
        selectionElem.setLayout(new BoxLayout(selectionElem, BoxLayout.Y_AXIS));
        selectionElem.setAlignmentX(Component.LEFT_ALIGNMENT);
        selectionElem.setBorder(titledBorder("Sélection — Élément chauffant"));
        selectionElem.setBackground(Color.WHITE);
        selectionElem.setMaximumSize(new Dimension(330, Integer.MAX_VALUE));

        JPanel offRow = rowWithLabel("Offset");
        spSelOffset = spinner(0.0, 0.0, 5000.0, 0.5);
        cbSelOffsetUnit = unitCombo();
        offRow.add(pair(spSelOffset, cbSelOffsetUnit), BorderLayout.EAST);
        selectionElem.add(offRow);
        selectionElem.add(Box.createVerticalStrut(4));

        JPanel lenRow = rowWithLabel("Longueur");
        spSelLongueur = spinner(24.0, 1.0, 5000.0, 0.5);
        cbSelLongueurUnit = unitCombo();
        lenRow.add(pair(spSelLongueur, cbSelLongueurUnit), BorderLayout.EAST);
        selectionElem.add(lenRow);
        selectionElem.add(Box.createVerticalStrut(4));

        JPanel depRow = rowWithLabel("Profondeur");
        spSelProfondeur = spinner(6.0, 1.0, 5000.0, 0.5);
        cbSelProfondeurUnit = unitCombo();
        depRow.add(pair(spSelProfondeur, cbSelProfondeurUnit), BorderLayout.EAST);
        selectionElem.add(depRow);
        selectionElem.add(Box.createVerticalStrut(4));

        JPanel murRow = rowWithLabel("Mur");
        cbSelMur = new JComboBox<>();
        cbSelMur.setAlignmentX(Component.LEFT_ALIGNMENT);
        cbSelMur.setPreferredSize(new Dimension(200, 28));
        cbSelMur.setMaximumSize(new Dimension(310, 28));
        murRow.add(cbSelMur, BorderLayout.EAST);
        selectionElem.add(murRow);
        selectionElem.add(Box.createVerticalStrut(6));

        JPanel eBtns = new JPanel(new GridLayout(1, 2, 8, 0));
        eBtns.setOpaque(false);
        eBtns.setAlignmentX(Component.LEFT_ALIGNMENT);
        btElemApply  = primaryButton("Appliquer", this::appliquerElement);
        btElemDelete = dangerButton("Supprimer", this::supprimerElement);
        eBtns.add(btElemApply);
        eBtns.add(btElemDelete);
        selectionElem.add(eBtns);

        selectionPanel.add(selectionEmpty,  "empty");
        selectionPanel.add(selectionMeuble, "meuble");
        selectionPanel.add(selectionElem,   "elem");
    }

    private void refreshSelectionUI() {
        ControleurHeatMyFloor c = editorPanel.getControleur();
        if (c == null) {
            selectionCards.show(selectionPanel, "empty");
            return;
        }

        int eIdx = editorPanel.getElementSelectionneIndex();
        if (eIdx >= 0) {
            try {
                IVueElementChauffant ve = c.listerElementsChauffants().get(eIdx);
                spSelOffset.setValue(ve.getOffset());
                cbSelOffsetUnit.setSelectedIndex(0); // pouces
                spSelLongueur.setValue(ve.getLongueurMurale());
                cbSelLongueurUnit.setSelectedIndex(0);
                spSelProfondeur.setValue(ve.getProfondeur());
                cbSelProfondeurUnit.setSelectedIndex(0);

                if (cbSelMur != null) {
                    int idxMur = ve.getIndexMur();
                    if (idxMur < 0) idxMur = 0;
                    if (idxMur > 3) idxMur = idxMur % 4;
                    cbSelMur.setSelectedIndex(idxMur);
                }
            } catch (Exception ignored) {}
            selectionCards.show(selectionPanel, "elem");
            return;
        }

        selectionCards.show(selectionPanel, "empty");
    }

    private void appliquerMeuble() {
        int idx = -1; // non branché actuellement
        if (idx < 0) { selectionCards.show(selectionPanel, "empty"); return; }

        try {
            double L = ((Number) spMeubleLargeur.getValue()).doubleValue();
            double H = ((Number) spMeubleLongueur.getValue()).doubleValue();
            ControleurHeatMyFloor c = editorPanel.getControleur();
            if (c != null) {
                c.redimensionnerMeuble(idx, L, H);
                editorPanel.repaint();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Modification impossible : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void supprimerMeuble() {
        int idx = -1; // non branché actuellement
        if (idx < 0) { selectionCards.show(selectionPanel, "empty"); return; }

        try {
            ControleurHeatMyFloor c = editorPanel.getControleur();
            if (c != null) {
                c.supprimerMeuble(idx);
                editorPanel.repaint();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Suppression impossible : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void appliquerElement() {
        int idx = editorPanel.getElementSelectionneIndex();
        if (idx < 0) { selectionCards.show(selectionPanel, "empty"); return; }

        try {
            double offsetPouces     = toPouces(((Number) spSelOffset.getValue()).doubleValue(),
                    (String) cbSelOffsetUnit.getSelectedItem());
            double longueurPouces   = toPouces(((Number) spSelLongueur.getValue()).doubleValue(),
                    (String) cbSelLongueurUnit.getSelectedItem());
            double profondeurPouces = toPouces(((Number) spSelProfondeur.getValue()).doubleValue(),
                    (String) cbSelProfondeurUnit.getSelectedItem());

            ControleurHeatMyFloor c = editorPanel.getControleur();
            if (c != null) {
                int nouveauMur = (cbSelMur != null) ? cbSelMur.getSelectedIndex() : -1;
                if (nouveauMur >= 0) {
                    c.changerMurElementChauffant(idx, nouveauMur);
                }
                c.deplacerElementChauffant(idx, offsetPouces);
                c.redimensionnerElementChauffant(idx, longueurPouces, profondeurPouces);
                editorPanel.repaint();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Modification impossible : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Remplit les combo boxes de sélection de murs avec les murs disponibles de la pièce.
     * Fonctionne pour les pièces rectangulaires et irrégulières.
     */
    private void remplirListeMurs() {
        ControleurHeatMyFloor c = editorPanel.getControleur();
        if (c == null) {
            // Pas de contrôleur, vider les listes
            if (cbAddMur != null) {
                cbAddMur.removeAllItems();
            }
            if (cbSelMur != null) {
                cbSelMur.removeAllItems();
            }
            return;
        }

        List<Mur> murs = c.listerMurs();

        // Remplir cbAddMur
        if (cbAddMur != null) {
            int selectedIndex = cbAddMur.getSelectedIndex();
            cbAddMur.removeAllItems();
            for (int i = 0; i < murs.size(); i++) {
                cbAddMur.addItem("Mur " + i);
            }
            // Restaurer la sélection si possible
            if (selectedIndex >= 0 && selectedIndex < murs.size()) {
                cbAddMur.setSelectedIndex(selectedIndex);
            } else if (murs.size() > 0) {
                cbAddMur.setSelectedIndex(0);
            }
        }

        // Remplir cbSelMur
        if (cbSelMur != null) {
            int selectedIndex = cbSelMur.getSelectedIndex();
            cbSelMur.removeAllItems();
            for (int i = 0; i < murs.size(); i++) {
                cbSelMur.addItem("Mur " + i);
            }
            // Restaurer la sélection si possible
            if (selectedIndex >= 0 && selectedIndex < murs.size()) {
                cbSelMur.setSelectedIndex(selectedIndex);
            } else if (murs.size() > 0) {
                cbSelMur.setSelectedIndex(0);
            }
        }
    }

    private void supprimerElement() {
        int idx = editorPanel.getElementSelectionneIndex();
        if (idx < 0) { selectionCards.show(selectionPanel, "empty"); return; }

        try {
            ControleurHeatMyFloor c = editorPanel.getControleur();
            if (c != null) {
                c.supprimerElementChauffant(idx);
                // on nettoie la sélection côté panneau de dessin
                editorPanel.setElementSelectionIndex(-1);
                editorPanel.repaint();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Suppression impossible : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    /* ====================== Helpers UI ====================== */

    private JPanel titledBox(String title) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setBackground(Color.WHITE);
        p.setBorder(titledBorder(title));
        // Largeur maximale = largeur ToolPanel (350) - marges (20) = 330
        p.setMaximumSize(new Dimension(330, Integer.MAX_VALUE));
        return p;
    }

    private TitledBorder titledBorder(String title) {
        return BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                title, TitledBorder.LEFT, TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 12)
        );
    }

    private JPanel row(String label, JComponent field) {
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel ll = new JLabel(label);
        ll.setBorder(new EmptyBorder(2, 8, 2, 8));
        row.add(ll, BorderLayout.WEST);
        row.add(field, BorderLayout.EAST);
        return row;
    }

    private JPanel rowWithLabel(String label) {
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel ll = new JLabel(label);
        ll.setBorder(new EmptyBorder(2, 8, 2, 8));
        row.add(ll, BorderLayout.WEST);
        return row;
    }

    private JPanel pair(JComponent left, JComponent right) {
        JPanel r = new JPanel();
        r.setLayout(new BoxLayout(r, BoxLayout.X_AXIS));
        r.setOpaque(false);
        r.setAlignmentX(Component.LEFT_ALIGNMENT);
        left.setAlignmentX(Component.LEFT_ALIGNMENT);
        right.setAlignmentX(Component.LEFT_ALIGNMENT);
        left.setPreferredSize(new Dimension(100, 28));
        left.setMaximumSize(new Dimension(120, 28));
        right.setPreferredSize(new Dimension(90, 28));
        right.setMaximumSize(new Dimension(110, 28));
        r.add(left);
        r.add(Box.createHorizontalStrut(6));
        r.add(right);
        return r;
    }

    private JSpinner spinner(double value, double min, double max, double step) {
        JSpinner sp = new JSpinner(new SpinnerNumberModel(value, min, max, step));
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        sp.setPreferredSize(new Dimension(100, 28));
        sp.setMaximumSize(new Dimension(120, 28));
        return sp;
    }

    private JComboBox<String> unitCombo() {
        JComboBox<String> cb = new JComboBox<>(new String[]{"Pouces", "Pieds", "cm"});
        cb.setAlignmentX(Component.LEFT_ALIGNMENT);
        cb.setPreferredSize(new Dimension(90, 28));
        cb.setMaximumSize(new Dimension(110, 28));
        return cb;
    }

    private double toPouces(double value, String unit) {
        switch (unit) {
            case "Pieds":  return value * 12.0;
            case "cm":     return cmVersPouces(value);
            case "Pouces":
            default:       return value;
        }
    }

    private JButton primaryButton(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        b.setFocusPainted(false);
        b.setBackground(new Color(70, 130, 180));
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Arial", Font.BOLD, 12));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        // Largeur maximale = largeur ToolPanel (350) - marges (20) - bordures panneau (~16) = ~314
        b.setMaximumSize(new Dimension(314, 32));
        b.setPreferredSize(new Dimension(Math.min(314, b.getPreferredSize().width), 32));
        return b;
    }

    private JButton secondaryButton(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        b.setFocusPainted(false);
        b.setBackground(new Color(100, 150, 200));
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Arial", Font.PLAIN, 11));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        // Largeur maximale = largeur ToolPanel (350) - marges (20) - bordures panneau (~16) = ~314
        b.setMaximumSize(new Dimension(314, 32));
        b.setPreferredSize(new Dimension(Math.min(314, b.getPreferredSize().width), 32));
        return b;
    }

    private JButton dangerButton(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        b.setFocusPainted(false);
        b.setBackground(new Color(200, 70, 70));
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Arial", Font.BOLD, 12));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        // Largeur maximale = largeur ToolPanel (350) - marges (20) - bordures panneau (~16) = ~314
        b.setMaximumSize(new Dimension(314, 32));
        b.setPreferredSize(new Dimension(Math.min(314, b.getPreferredSize().width), 32));
        return b;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        for (Component component : getComponents()) enableComponents(component, enabled);
    }
    /** Action du bouton "Placer thermostat" */
    private void placerThermostatDepuisUI() {
        ControleurHeatMyFloor c = editorPanel.getControleur();
        if (c == null) return;

        int indexMur = cbThermoMur.getSelectedIndex();
        double offsetPouces = toPouces(
                ((Number) spThermoOffset.getValue()).doubleValue(),
                (String) cbThermoOffsetUnit.getSelectedItem()
        );

        c.definirThermostatPouces(indexMur, offsetPouces);
        editorPanel.repaint();
    }

    private void enableComponents(Component component, boolean enabled) {
        component.setEnabled(enabled);
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                enableComponents(child, enabled);
            }
        }
    }

}
