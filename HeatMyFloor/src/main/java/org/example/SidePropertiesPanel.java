package org.example;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.fil.Fil;
import org.example.domain.services.SelectionListener;
import org.example.domain.services.SelectionService;
import org.example.domain.vue.IVueMeuble;
import org.example.domain.vue.IVuePiece;

import org.example.domain.services.GestionnaireAnnulation;
import org.example.domain.services.CommandeDeplacerMeuble;
import org.example.domain.services.CommandeRedimmensionnerMeuble;
import org.example.domain.services.CommandeSupprimerMeuble;

import javax.swing.*;
import java.awt.*;

import static org.example.domain.models.piece.ConvertisseurImperial.cmVersPouces;

public class SidePropertiesPanel extends JPanel implements SelectionListener {

    private final SelectionService selectionService;
    private final ControleurHeatMyFloor controleur;

    private final GestionnaireAnnulation gestionnaireAnnulation;

    private final EditorPanel editorPanel;

    private JLabel titreSelectionLabel;
    private JLabel typeLabel;
    private JLabel posLabel;
    private JLabel dimLabel;

    private JSpinner spMeubleX;
    private JSpinner spMeubleY;
    private JTextField txtMeubleLargeur;
    // Infos thermostat (affichées dans le panneau Pièce)
    private JLabel lblThermoPresent;
    private JTextField txtThermoMur;
    private JTextField txtThermoOffset;
    private JTextField txtMeubleLongueur;
    private JButton btnAppliquerMeuble;
    private JButton btnSupprimerMeuble;

    private JTextField txtPieceLargeur;
    private JTextField txtPieceLongueur;
    private JButton btnAppliquerPiece;

    private JSpinner spDrainX;
    private JSpinner spDrainY;
    private JSpinner spDrainDiametre;


    private Object selectionCourante;
    private int indexMeubleDrain = -1;
    private int indexDrainCourant = -1;

    private JPanel panelMeuble;
    private JPanel panelPiece;
    private JPanel panelDrain;
    private JPanel panelPoint;

    // --- Champs pour l'édition de point ---
    private JSpinner spPointX;
    private JSpinner spPointY;
    private JComboBox<String> cbPointXUnit;
    private JComboBox<String> cbPointYUnit;
    private JButton btnAppliquerPoint;

    private JComboBox<String> cbDrainXUnit;
    private JComboBox<String> cbDrainYUnit;
    private JComboBox<String> cbDrainDiamUnit;

    private JComboBox<String> cbDrainOrigine;

    private JButton btnAppliquerDrain;

    // pour éviter les boucles UI -> modèle -> UI
    private boolean majUIEnCours = false;

    // --- Unités du meuble ---
    private JComboBox<String> cbMeubleXUnit;
    private JComboBox<String> cbMeubleYUnit;
    private JComboBox<String> cbMeubleLargeurUnit;
    private JComboBox<String> cbMeubleLongueurUnit;

    public SidePropertiesPanel(SelectionService selectionService,
                               ControleurHeatMyFloor controleur,
                               EditorPanel editorPanel,
                               GestionnaireAnnulation gestionnaireAnnulation) {
        this.selectionService = selectionService;
        this.controleur = controleur;
        this.editorPanel = editorPanel;
        this.gestionnaireAnnulation = gestionnaireAnnulation;

        initUI();

        this.selectionService.addListener(this);
    }

    /**
     * Initialise l'interface du panneau de propriétés / sélection.
     */
    private void initUI() {
        // ---------- CONFIGURATION GLOBALE DU PANNEAU ----------
        setLayout(new BorderLayout());
        setBackground(new Color(191, 217, 227));
        setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(160, 180, 190)));
        setPreferredSize(new Dimension(260, 0));

        // Conteneur principal qui va défiler dans un JScrollPane
        JPanel contenu = new JPanel();
        contenu.setOpaque(false);
        contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
        contenu.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // ---------- LABELS D'INFORMATION SUR LA SÉLECTION ----------
        titreSelectionLabel = new JLabel("Sélection : aucune");
        titreSelectionLabel.setFont(new Font("Arial", Font.BOLD, 16));

        typeLabel = new JLabel("Type : -");
        posLabel  = new JLabel("Position : -");
        dimLabel  = new JLabel("Dimensions : -");

        // Alignement horizontal (texte centré)
        titreSelectionLabel.setHorizontalAlignment(SwingConstants.CENTER);
        typeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        posLabel.setHorizontalAlignment(SwingConstants.CENTER);
        dimLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // Alignement dans le BoxLayout
        titreSelectionLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        typeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        posLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        dimLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Ajout des labels au conteneur
        contenu.add(titreSelectionLabel);
        contenu.add(Box.createVerticalStrut(10));
        contenu.add(typeLabel);
        contenu.add(Box.createVerticalStrut(5));
        contenu.add(posLabel);
        contenu.add(Box.createVerticalStrut(5));
        contenu.add(dimLabel);
        contenu.add(Box.createVerticalStrut(20));

        // =========================================================
        // ================  PANEL MEUBLE SÉLECTIONNÉ  =============
        // =========================================================
        panelMeuble = new JPanel();
        panelMeuble.setOpaque(false);
        panelMeuble.setLayout(new GridBagLayout());
        panelMeuble.setBorder(BorderFactory.createTitledBorder("Meuble sélectionné"));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 2, 2, 2);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;

        int row = 0; // ligne courante dans le GridBagLayout

        // --- Champs de position du meuble (X, Y) ---
        spMeubleX = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10000.0, 0.1));
        JSpinner.DefaultEditor editorX = (JSpinner.DefaultEditor) spMeubleX.getEditor();
        editorX.getTextField().setHorizontalAlignment(JTextField.CENTER);

        spMeubleY = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10000.0, 0.1));
        JSpinner.DefaultEditor editorY = (JSpinner.DefaultEditor) spMeubleY.getEditor();
        editorY.getTextField().setHorizontalAlignment(JTextField.CENTER);

        // --- Champs de dimensions du meuble (largeur, longueur) ---
        txtMeubleLargeur = new JTextField(8);
        txtMeubleLargeur.setHorizontalAlignment(JTextField.CENTER);

        txtMeubleLongueur = new JTextField(8);
        txtMeubleLongueur.setHorizontalAlignment(JTextField.CENTER);

        // ----- Ligne X -----
        c.gridx = 0;
        c.gridy = row;
        panelMeuble.add(new JLabel("X (\") :"), c);

        c.gridx = 1;

        cbMeubleXUnit = createUnitCombo();
        JPanel xRight = new JPanel();
        xRight.setOpaque(false);
        xRight.setLayout(new BoxLayout(xRight, BoxLayout.X_AXIS));
        xRight.add(spMeubleX);
        xRight.add(Box.createHorizontalStrut(4));
        xRight.add(cbMeubleXUnit);

        panelMeuble.add(xRight, c);
        row++;

        // ----- Ligne Y -----
        c.gridx = 0;
        c.gridy = row;
        panelMeuble.add(new JLabel("Y (\") :"), c);

        c.gridx = 1;

        cbMeubleYUnit = createUnitCombo();
        JPanel yRight = new JPanel();
        yRight.setOpaque(false);
        yRight.setLayout(new BoxLayout(yRight, BoxLayout.X_AXIS));
        yRight.add(spMeubleY);
        yRight.add(Box.createHorizontalStrut(4));
        yRight.add(cbMeubleYUnit);

        panelMeuble.add(yRight, c);
        row++;

        // ----- Ligne Largeur -----
        c.gridx = 0;
        c.gridy = row;
        panelMeuble.add(new JLabel("Largeur (\") :"), c);

        c.gridx = 1;

        cbMeubleLargeurUnit = createUnitCombo();
        JPanel largRight = new JPanel();
        largRight.setOpaque(false);
        largRight.setLayout(new BoxLayout(largRight, BoxLayout.X_AXIS));
        largRight.add(txtMeubleLargeur);
        largRight.add(Box.createHorizontalStrut(4));
        largRight.add(cbMeubleLargeurUnit);

        panelMeuble.add(largRight, c);
        row++;

        // ----- Ligne Longueur -----
        c.gridx = 0;
        c.gridy = row;
        panelMeuble.add(new JLabel("Longueur (\") :"), c);

        c.gridx = 1;

        cbMeubleLongueurUnit = createUnitCombo();
        JPanel longRight = new JPanel();
        longRight.setOpaque(false);
        longRight.setLayout(new BoxLayout(longRight, BoxLayout.X_AXIS));
        longRight.add(txtMeubleLongueur);
        longRight.add(Box.createHorizontalStrut(4));
        longRight.add(cbMeubleLongueurUnit);

        panelMeuble.add(longRight, c);
        row++;

        // ----- Bouton appliquer au meuble -----
        btnAppliquerMeuble = new JButton("Appliquer au meuble");
        btnAppliquerMeuble.addActionListener(e -> appliquerModifsMeuble());
        c.gridx = 0; c.gridy = row; c.gridwidth = 2;
        panelMeuble.add(btnAppliquerMeuble, c);
        row++;

        // ----- Bouton supprimer le meuble -----
        btnSupprimerMeuble = new JButton("Supprimer le meuble");
        btnSupprimerMeuble.addActionListener(e -> supprimerMeubleSelectionne());
        c.gridx = 0; c.gridy = row; c.gridwidth = 2;
        panelMeuble.add(btnSupprimerMeuble, c);

        // =========================================================
        // ================  PANEL PIÈCE SÉLECTIONNÉE  =============
        // =========================================================
        panelPiece = new JPanel();
        panelPiece.setOpaque(false);
        panelPiece.setLayout(new GridBagLayout());
        panelPiece.setBorder(BorderFactory.createTitledBorder("Pièce sélectionnée"));

        GridBagConstraints cp = new GridBagConstraints();
        cp.insets = new Insets(2, 2, 2, 2);
        cp.anchor = GridBagConstraints.WEST;
        cp.fill = GridBagConstraints.HORIZONTAL;
        cp.weightx = 1.0;

        int rowP = 0;

        txtPieceLargeur = new JTextField(8);
        txtPieceLargeur.setHorizontalAlignment(JTextField.CENTER);

        txtPieceLongueur = new JTextField(8);
        txtPieceLongueur.setHorizontalAlignment(JTextField.CENTER);


        // ----- Ligne largeur pièce -----
        cp.gridx = 0;
        cp.gridy = rowP;
        panelPiece.add(new JLabel("Largeur (\") :"), cp);
        cp.gridx = 1;
        panelPiece.add(txtPieceLargeur, cp);
        rowP++;

        // ----- Ligne longueur pièce -----
        cp.gridx = 0;
        cp.gridy = rowP;
        panelPiece.add(new JLabel("Longueur (\") :"), cp);
        cp.gridx = 1;
        panelPiece.add(txtPieceLongueur, cp);
        rowP++;

        // ----- Bouton appliquer à la pièce -----
        btnAppliquerPiece = new JButton("Appliquer à la pièce");
        btnAppliquerPiece.addActionListener(e -> appliquerModifsPiece());
        cp.gridx = 0;
        cp.gridy = rowP;
        cp.gridwidth = 2;
        panelPiece.add(btnAppliquerPiece, cp);
// ====== INFOS THERMOSTAT (affichées dans Pièce) ======
        rowP++;
        cp.gridwidth = 2;
        cp.gridx = 0;
        cp.gridy = rowP;

        lblThermoPresent = new JLabel("Thermostat : aucun");
        lblThermoPresent.setHorizontalAlignment(SwingConstants.CENTER);
        panelPiece.add(lblThermoPresent, cp);

        rowP++;
        cp.gridwidth = 1;

// Mur
        cp.gridx = 0;
        cp.gridy = rowP;
        panelPiece.add(new JLabel("Mur :"), cp);

        cp.gridx = 1;
        txtThermoMur = new JTextField(12);
        txtThermoMur.setHorizontalAlignment(JTextField.CENTER);
        txtThermoMur.setEditable(false);
        panelPiece.add(txtThermoMur, cp);

        rowP++;

// Offset
        cp.gridx = 0;
        cp.gridy = rowP;
        panelPiece.add(new JLabel("Offset mur (\") :"), cp);

        cp.gridx = 1;
        txtThermoOffset = new JTextField(8);
        txtThermoOffset.setHorizontalAlignment(JTextField.CENTER);
        txtThermoOffset.setEditable(false);
        panelPiece.add(txtThermoOffset, cp);

        // =========================================================
        // ================  PANEL DRAIN SÉLECTIONNÉ  ==============
        // =========================================================
        panelDrain = new JPanel();
        panelDrain.setOpaque(false);
        panelDrain.setLayout(new GridBagLayout());
        panelDrain.setBorder(BorderFactory.createTitledBorder("Drain sélectionné"));

        GridBagConstraints cd = new GridBagConstraints();
        cd.insets = new Insets(2, 2, 2, 2);
        cd.anchor = GridBagConstraints.WEST;
        cd.fill = GridBagConstraints.HORIZONTAL;
        cd.weightx = 1.0;

        int rowD = 0;

        // ---- Origine des coordonnées ----
        cbDrainOrigine = new JComboBox<>(new String[]{
                "Coin sup. gauche",
                "Coin sup. droit",
                "Coin inf. gauche",
                "Coin inf. droit"
        });
        //cbDrainOrigine.setMaximumSize(new Dimension(140, 24));

        cbDrainOrigine.setSelectedIndex(0); // par défaut
        cd.gridx = 0;
        cd.gridy = rowD;
        cd.gridwidth = 2;
        panelDrain.add(new JLabel("Origine du repère :"), cd);
        rowD++;
        cd.gridx = 0;
        cd.gridy = rowD;
        panelDrain.add(cbDrainOrigine, cd);
        rowD++;

        cd.gridwidth = 1;

        // --- X ---
        //spDrainX = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 1000.0, 0.1));
        spDrainX = new JSpinner(new SpinnerNumberModel(0.0, -10000.0, 10000.0, 0.1));
        JSpinner.DefaultEditor editorDrainX = (JSpinner.DefaultEditor) spDrainX.getEditor();
        editorDrainX.getTextField().setHorizontalAlignment(JTextField.CENTER);
        //spDrainX.addChangeListener(e -> appliquerModifsDrain());
        //cbDrainXUnit = new JComboBox<>(new String[]{"Pouces", "Pieds", "cm"});
        //cbDrainXUnit.setMaximumSize(new Dimension(80, 24));
        cbDrainXUnit = createUnitCombo(); // "Pouces", "Pieds", "cm"

        JPanel panelX = new JPanel();
        panelX.setOpaque(false);
        panelX.setLayout(new BoxLayout(panelX, BoxLayout.X_AXIS));
        panelX.add(spDrainX);
        panelX.add(Box.createHorizontalStrut(4));
        panelX.add(cbDrainXUnit);

        cd.gridx = 0;
        cd.gridy = rowD;
        JLabel labelDrainX = new JLabel("X :");
        labelDrainX.setToolTipText("Coordonnée X relative au coin supérieur gauche du meuble");
        panelDrain.add(labelDrainX, cd);
        cd.gridx = 1;
        panelDrain.add(panelX, cd);
        rowD++;

        // --- Y ---
        //spDrainY = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 1000.0, 0.1));
        spDrainY = new JSpinner(new SpinnerNumberModel(0.0, -10000.0, 10000.0, 0.1));
        JSpinner.DefaultEditor editorDrainY = (JSpinner.DefaultEditor) spDrainY.getEditor();
        editorDrainY.getTextField().setHorizontalAlignment(JTextField.CENTER);
        //spDrainY.addChangeListener(e -> appliquerModifsDrain());
        cbDrainYUnit = createUnitCombo();
        //cbDrainYUnit = new JComboBox<>(new String[]{"Pouces", "Pieds", "cm"});
        //cbDrainYUnit.setMaximumSize(new Dimension(80, 24));

        JPanel panelY = new JPanel();
        panelY.setOpaque(false);
        panelY.setLayout(new BoxLayout(panelY, BoxLayout.X_AXIS));
        panelY.add(spDrainY);
        panelY.add(Box.createHorizontalStrut(4));
        panelY.add(cbDrainYUnit);

        cd.gridx = 0;
        cd.gridy = rowD;
        JLabel labelDrainY = new JLabel("Y :");
        labelDrainY.setToolTipText("Coordonnée Y relative au coin supérieur gauche du meuble");
        panelDrain.add(labelDrainY, cd);
        cd.gridx = 1;
        panelDrain.add(panelY, cd);
        rowD++;

        // --- Diamètre ---
        //spDrainDiametre = new JSpinner(new SpinnerNumberModel(3.0, 0.5, 100.0, 0.1));
        spDrainDiametre = new JSpinner(new SpinnerNumberModel(2.0, 0.1, 1000.0, 0.1));
        JSpinner.DefaultEditor editorDrainD = (JSpinner.DefaultEditor) spDrainDiametre.getEditor();
        editorDrainD.getTextField().setHorizontalAlignment(JTextField.CENTER);
        //spDrainDiametre.addChangeListener(e -> appliquerModifsDrain());
        cbDrainDiamUnit = createUnitCombo();
        //cbDrainDiamUnit = new JComboBox<>(new String[]{"Pouces", "Pieds", "cm"});
        //cbDrainDiamUnit.setMaximumSize(new Dimension(80, 24));

        JPanel panelDiam = new JPanel();
        panelDiam.setOpaque(false);
        panelDiam.setLayout(new BoxLayout(panelDiam, BoxLayout.X_AXIS));
        panelDiam.add(spDrainDiametre);
        panelDiam.add(Box.createHorizontalStrut(4));
        panelDiam.add(cbDrainDiamUnit);

        cd.gridx = 0;
        cd.gridy = rowD;
        JLabel labelDiam = new JLabel("Diamètre :");
        panelDrain.add(labelDiam, cd);
        cd.gridx = 1;
        panelDrain.add(panelDiam, cd);
        rowD++;

        // ---------- Bouton appliquer ----------
        btnAppliquerDrain = new JButton("Appliquer au drain");
        btnAppliquerDrain.addActionListener(e -> appliquerModifsDrain());

        cd.gridx = 0;
        cd.gridy = rowD;
        cd.gridwidth = 2;
        panelDrain.add(btnAppliquerDrain, cd);
        rowD++;

        // Par défaut, rien n’est sélectionné : on cache les panneaux détaillés
        panelMeuble.setVisible(false);
        panelPiece.setVisible(false);
        panelDrain.setVisible(false);

        // ---------- ASSEMBLAGE DANS LE CONTENEUR PRINCIPAL ----------
        contenu.add(panelMeuble);
        // ========= PANEL POINT (pour pièce irrégulière) =========
        panelPoint = new JPanel();
        panelPoint.setOpaque(false);
        panelPoint.setLayout(new GridBagLayout());
        panelPoint.setBorder(BorderFactory.createTitledBorder("Point sélectionné"));
        panelPoint.setVisible(false);

        GridBagConstraints cpt = new GridBagConstraints();
        cpt.insets = new Insets(2, 2, 2, 2);
        cpt.anchor = GridBagConstraints.WEST;
        cpt.fill = GridBagConstraints.HORIZONTAL;
        cpt.weightx = 1.0;

        int rowPt = 0;

        spPointX = new JSpinner(new SpinnerNumberModel(0.0, -10000.0, 10000.0, 0.1));
        JSpinner.DefaultEditor editorPtX = (JSpinner.DefaultEditor) spPointX.getEditor();
        editorPtX.getTextField().setHorizontalAlignment(JTextField.CENTER);

        spPointY = new JSpinner(new SpinnerNumberModel(0.0, -10000.0, 10000.0, 0.1));
        JSpinner.DefaultEditor editorPtY = (JSpinner.DefaultEditor) spPointY.getEditor();
        editorPtY.getTextField().setHorizontalAlignment(JTextField.CENTER);

        cbPointXUnit = createUnitCombo();
        JPanel ptXRight = new JPanel();
        ptXRight.setOpaque(false);
        ptXRight.setLayout(new BoxLayout(ptXRight, BoxLayout.X_AXIS));
        ptXRight.add(spPointX);
        ptXRight.add(Box.createHorizontalStrut(4));
        ptXRight.add(cbPointXUnit);

        cpt.gridx = 0; cpt.gridy = rowPt;
        panelPoint.add(new JLabel("X :"), cpt);
        cpt.gridx = 1;
        panelPoint.add(ptXRight, cpt);
        rowPt++;

        cbPointYUnit = createUnitCombo();
        JPanel ptYRight = new JPanel();
        ptYRight.setOpaque(false);
        ptYRight.setLayout(new BoxLayout(ptYRight, BoxLayout.X_AXIS));
        ptYRight.add(spPointY);
        ptYRight.add(Box.createHorizontalStrut(4));
        ptYRight.add(cbPointYUnit);

        cpt.gridx = 0; cpt.gridy = rowPt;
        panelPoint.add(new JLabel("Y :"), cpt);
        cpt.gridx = 1;
        panelPoint.add(ptYRight, cpt);
        rowPt++;

        btnAppliquerPoint = new JButton("Appliquer");
        btnAppliquerPoint.addActionListener(e -> appliquerModifsPoint());
        cpt.gridx = 0; cpt.gridy = rowPt; cpt.gridwidth = 2;
        panelPoint.add(btnAppliquerPoint, cpt);

        contenu.add(Box.createVerticalStrut(15));
        contenu.add(panelPiece);
        contenu.add(Box.createVerticalStrut(15));
        contenu.add(panelDrain);
        contenu.add(Box.createVerticalStrut(15));
        contenu.add(panelPoint);

        add(new JScrollPane(
                        contenu,
                        JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                        JScrollPane.HORIZONTAL_SCROLLBAR_NEVER),
                BorderLayout.CENTER);
    }

    private JComboBox<String> createUnitCombo() {
        return new JComboBox<>(new String[] { "Pouces", "Pieds", "cm" });
    }

    /**
     * Met à jour l'affichage du panneau de point quand un point est sélectionné.
     */
    public void mettreÀJourPointSélectionné() {
        if (editorPanel == null) return;

        Integer indexPoint = editorPanel.getPointSélectionnéIndex();
        org.example.domain.models.piece.Point point = editorPanel.getPointSélectionné();

        if (indexPoint != null && point != null) {
            titreSelectionLabel.setText("Sélection : point #" + (indexPoint + 1));
            typeLabel.setText("Type : point de pièce irrégulière");
            posLabel.setText(String.format("Position : x=%.1f\", y=%.1f\"", point.getX(), point.getY()));
            dimLabel.setText("Mode : création pièce irrégulière");

            spPointX.setValue(point.getX());
            spPointY.setValue(point.getY());
            if (cbPointXUnit != null) cbPointXUnit.setSelectedItem("Pouces");
            if (cbPointYUnit != null) cbPointYUnit.setSelectedItem("Pouces");

            if (panelPoint != null) panelPoint.setVisible(true);

            revalidate();
            repaint();
        } else {
            if (panelPoint != null) panelPoint.setVisible(false);
        }
    }

    /**
     * Applique les modifications de position du point sélectionné.
     */
    private void appliquerModifsPoint() {
        if (editorPanel == null) return;

        Integer indexPoint = editorPanel.getPointSélectionnéIndex();
        if (indexPoint == null) return;

        try {
            double xPouces = toPouces(((Number) spPointX.getValue()).doubleValue(),
                    (String) cbPointXUnit.getSelectedItem());
            double yPouces = toPouces(((Number) spPointY.getValue()).doubleValue(),
                    (String) cbPointYUnit.getSelectedItem());

            editorPanel.setPositionPointSélectionné(xPouces, yPouces);

            // Mettre à jour l'affichage
            mettreÀJourPointSélectionné();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Erreur lors de la modification du point : " + ex.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE);
        }
    }


    @Override
    public void onSelectionChanged(Object nouvelleSelection) {
        majUIEnCours = true;
        this.selectionCourante = nouvelleSelection;

        try {
            // On cache tout par défaut
            if (panelMeuble != null) panelMeuble.setVisible(false);
            if (panelPiece != null) panelPiece.setVisible(false);
            if (panelDrain != null) panelDrain.setVisible(false);
        if (panelPoint != null) panelPoint.setVisible(false);

            // Par défaut, aucun drain sélectionné
            if (nouvelleSelection == null || !(nouvelleSelection instanceof ControleurHeatMyFloor.ResultatRechercheDrain)) {
                indexMeubleDrain = -1;
                indexDrainCourant = -1;
            }
//            indexMeubleDrain = -1;
//            indexDrainCourant = -1;

            // ====== RIEN SÉLECTIONNÉ ======
            if (nouvelleSelection == null) {
                titreSelectionLabel.setText("Sélection : aucune");
                typeLabel.setText("Type : -");
                posLabel.setText("Position : -");
                dimLabel.setText("Dimensions : -");

                revalidate();
                repaint();
                return;
            }

            // ====== MEUBLE ======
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

                spMeubleX.setValue(m.getX());
                spMeubleY.setValue(m.getY());
                txtMeubleLargeur.setText(String.format("%.2f", m.getLargeur()));
                txtMeubleLongueur.setText(String.format("%.2f", m.getLongueur()));

                if (cbMeubleXUnit != null) cbMeubleXUnit.setSelectedItem("Pouces");
                if (cbMeubleYUnit != null) cbMeubleYUnit.setSelectedItem("Pouces");
                if (cbMeubleLargeurUnit != null) cbMeubleLargeurUnit.setSelectedItem("Pouces");
                if (cbMeubleLongueurUnit != null) cbMeubleLongueurUnit.setSelectedItem("Pouces");

                panelMeuble.setVisible(true);

                revalidate();
                repaint();
                return;
            }

            // ====== PIÈCE ======
            if (nouvelleSelection instanceof IVuePiece p) {
                titreSelectionLabel.setText("Sélection : pièce");
                typeLabel.setText("Type : pièce rectangulaire");
                posLabel.setText("Position : origine (0,0)");
                dimLabel.setText(String.format(
                        "Dimensions : %.1f\" x %.1f\"",
                        p.getLargeur(), p.getLongueur()
                ));

                txtPieceLargeur.setText(String.format("%.2f", p.getLargeur()));
                txtPieceLongueur.setText(String.format("%.2f", p.getLongueur()));
// ---- MAJ thermostat dans le panel pièce ----
                if (controleur != null && lblThermoPresent != null && txtThermoMur != null && txtThermoOffset != null) {
                    ControleurHeatMyFloor.ThermostatDTO dto = controleur.getThermostatDTO();

                    if (dto == null) {
                        lblThermoPresent.setText("Thermostat : aucun");
                        txtThermoMur.setText("");
                        txtThermoOffset.setText("");
                    } else {
                        lblThermoPresent.setText("Thermostat : présent");

                        String murTxt = switch (dto.indexMur()) {
                            case 0 -> "Mur haut (0)";
                            case 1 -> "Mur droit (1)";
                            case 2 -> "Mur bas (2)";
                            case 3 -> "Mur gauche (3)";
                            default -> "Mur " + dto.indexMur();
                        };
                        txtThermoMur.setText(murTxt);
                        txtThermoOffset.setText(String.format("%.2f", dto.distanceDepuisDebut()));
                    }
                }

                panelPiece.setVisible(true);

                revalidate();
                repaint();
                return;
            }
// ====== THERMOSTAT ======
            if (nouvelleSelection instanceof ControleurHeatMyFloor.ThermostatDTO dto) {

                titreSelectionLabel.setText("Sélection : thermostat");
                typeLabel.setText("Type : thermostat");

                // on peut afficher la position exacte (optionnel)
                double[] pos = (controleur != null) ? controleur.getThermostatPositionPouces() : null;
                if (pos != null) {
                    posLabel.setText(String.format("Position : x=%.1f\", y=%.1f\"", pos[0], pos[1]));
                } else {
                    posLabel.setText("Position : -");
                }

                dimLabel.setText("Infos thermostat");

                // ✅ on remplit aussi les champs pièce (pratique)
                if (controleur != null) {
                    IVuePiece p = controleur.getPiece();
                    if (p != null) {
                        txtPieceLargeur.setText(String.format("%.2f", p.getLargeur()));
                        txtPieceLongueur.setText(String.format("%.2f", p.getLongueur()));
                    }
                }

                // ✅ MAJ thermostat dans le panel pièce
                lblThermoPresent.setText("Thermostat : présent");

                String murTxt = switch (dto.indexMur()) {
                    case 0 -> "Mur haut (0)";
                    case 1 -> "Mur droit (1)";
                    case 2 -> "Mur bas (2)";
                    case 3 -> "Mur gauche (3)";
                    default -> "Mur " + dto.indexMur();
                };

                txtThermoMur.setText(murTxt);
                txtThermoOffset.setText(String.format("%.2f", dto.distanceDepuisDebut()));

                panelPiece.setVisible(true);  // ✅ on réutilise ton panelPiece
                revalidate();
                repaint();
                return;
            }

            // ====== DRAIN ======
            if (nouvelleSelection instanceof ControleurHeatMyFloor.ResultatRechercheDrain resultatDrain) {

                indexMeubleDrain  = resultatDrain.indexMeuble;
                indexDrainCourant = resultatDrain.indexDrain;

                if (controleur != null) {
                    try {
                        IVueMeuble m = controleur.obtenirVueMeuble(indexMeubleDrain);
                        java.util.List<org.example.domain.models.meubles.Drain> drains = m.getDrains();

                        if (indexDrainCourant >= 0 && indexDrainCourant < drains.size()) {
                            org.example.domain.models.meubles.Drain d = drains.get(indexDrainCourant);

                            // --- labels en haut ---
                            titreSelectionLabel.setText("Sélection : drain");
                            typeLabel.setText("Type : drain");
                            posLabel.setText(String.format("Position : x=%.1f\", y=%.1f\"", d.getX(), d.getY()));
                            dimLabel.setText("Meuble parent : " + m.getType());

                            double xAbs = d.getX();
                            double yAbs = d.getY();

                            // selon l’origine choisie
                            String origine = (cbDrainOrigine != null)
                                    ? (String) cbDrainOrigine.getSelectedItem()
                                    : "Coin sup. gauche";

                            double xRelPouces;
                            double yRelPouces;

//                            if ("Coin inf. gauche".equals(origine)) {
//                                // X depuis le bord gauche (comme avant)
//                                xRelPouces = xAbs - m.getX();
//                                // Y depuis le bas du meuble
//                                yRelPouces = (m.getY() + m.getLongueur()) - yAbs;
//                            } else {
//                                // Coin sup. gauche (comportement par défaut)
//                                xRelPouces = xAbs - m.getX();
//                                yRelPouces = yAbs - m.getY();
//                            }
                            double xMeuble = m.getX();
                            double yMeuble = m.getY();
                            double largeur = m.getLargeur();
                            double longueur = m.getLongueur();

                            switch (origine) {
                                case "Coin sup. droit" -> {
                                    // distance depuis coin sup DROIT
                                    xRelPouces = (xMeuble + largeur) - d.getX();
                                    yRelPouces = d.getY() - yMeuble;
                                }
                                case "Coin inf. gauche" -> {
                                    // distance depuis coin INF GAUCHE
                                    xRelPouces = d.getX() - xMeuble;
                                    yRelPouces = (yMeuble + longueur) - d.getY();
                                }
                                case "Coin inf. droit" -> {
                                    // distance depuis coin INF DROIT
                                    xRelPouces = (xMeuble + largeur) - d.getX();
                                    yRelPouces = (yMeuble + longueur) - d.getY();
                                }
                                default -> { // Coin sup. gauche
                                    xRelPouces = d.getX() - xMeuble;
                                    yRelPouces = d.getY() - yMeuble;
                                }
                            }

                            double diamPouces = d.getDiametrePouces();

                            // --- coordonnées relatives au meuble (en pouces) ---
                            // double xRelPouces = d.getX() - m.getX();
                            // double yRelPouces = d.getY() - m.getY();
                            // double diamPouces = d.getDiametrePouces();

                            cbDrainXUnit.setSelectedItem("Pouces");
                            cbDrainYUnit.setSelectedItem("Pouces");
                            cbDrainDiamUnit.setSelectedItem("Pouces");

                            majUIEnCours = true;

                            spDrainX.setValue(xRelPouces);
                            spDrainY.setValue(yRelPouces);
                            spDrainDiametre.setValue(diamPouces);

                            majUIEnCours = false;

                            panelDrain.setVisible(true);

                            revalidate();
                            repaint();
                            return;
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        panelDrain.setVisible(false);
                    }
                }

                revalidate();
                repaint();
                return; // *** TRÈS IMPORTANT ***
            }

            // ====== FIL  ======
            if (nouvelleSelection instanceof Fil fil) {

                // On masque les panels spécifiques d'abord
                if (panelMeuble != null) panelMeuble.setVisible(false);
                if (panelPiece  != null) panelPiece.setVisible(false);
                if (panelDrain  != null) panelDrain.setVisible(false);
                // (si plus tard tu as panelFil, tu pourras le mettre visible ici)

                // Titre / type
                titreSelectionLabel.setText("Sélection : fil chauffant");
                typeLabel.setText("Type : fil chauffant");

                // Nombre de segments
                int nbSegments = fil.getSegments().size();
                posLabel.setText("Segments : " + nbSegments);

                // Longueur totale
                double longueur = fil.getLongueurTotalePouces();
                dimLabel.setText(String.format("Longueur totale : %.1f\"", longueur));

                revalidate();
                repaint();

                majUIEnCours = false;
                return;
            }

            // ====== AUTRES TYPES (non gérés) ======
            titreSelectionLabel.setText("Sélection : " + nouvelleSelection.getClass().getSimpleName());
            typeLabel.setText("Type : (non géré encore)");
            posLabel.setText("Position : -");
            dimLabel.setText("Dimensions : -");

            revalidate();
            repaint();

        } finally {
            majUIEnCours = false;   // on réactive les listeners (bouton, spinners, etc.)
        }
    }

    private void appliquerModifsMeuble() {
        if (!(selectionCourante instanceof IVueMeuble m)) {
            JOptionPane.showMessageDialog(this,
                    "Aucun meuble sélectionné.",
                    "Modification meuble",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int index = (selectionService != null)
                ? selectionService.getIndexDansModele()
                : -1;

        try {
            double xVal = ((Number) spMeubleX.getValue()).doubleValue();
            double yVal = ((Number) spMeubleY.getValue()).doubleValue();
            double largVal = Double.parseDouble(txtMeubleLargeur.getText().trim().replace(',', '.'));
            double longVal = Double.parseDouble(txtMeubleLongueur.getText().trim().replace(',', '.'));

            // Conversion -> pouces
            double x = toPouces(xVal, (String) cbMeubleXUnit.getSelectedItem());
            double y = toPouces(yVal, (String) cbMeubleYUnit.getSelectedItem());
            double largeur = toPouces(largVal, (String) cbMeubleLargeurUnit.getSelectedItem());
            double longueur = toPouces(longVal, (String) cbMeubleLongueurUnit.getSelectedItem());

            if (largeur <= 0 || longueur <= 0) {
                JOptionPane.showMessageDialog(this,
                        "Les dimensions doivent être positives.",
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            double oldX        = m.getX();
            double oldY        = m.getY();
            double oldLargeur  = m.getLargeur();
            double oldLongueur = m.getLongueur();

            if (index < 0) {
                JOptionPane.showMessageDialog(this,
                        "Impossible de retrouver ce meuble dans le modèle.",
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            controleur.deplacerMeuble(index, x, y);
            controleur.redimensionnerMeuble(index, largeur, longueur);

            if (gestionnaireAnnulation != null) {
                boolean posChange = (x != oldX || y != oldY);
                boolean tailleChange = (largeur != oldLargeur || longueur != oldLongueur);

                if (posChange) {
                    CommandeDeplacerMeuble cmdDep = new CommandeDeplacerMeuble(
                            controleur, index,
                            oldX, oldY,
                            x, y
                    );
                    gestionnaireAnnulation.enregistrer(cmdDep);
                }

                if (tailleChange) {
                    CommandeRedimmensionnerMeuble cmdRedim = new CommandeRedimmensionnerMeuble(
                            controleur, index,
                            oldLargeur, oldLongueur,
                            largeur, longueur
                    );
                    gestionnaireAnnulation.enregistrer(cmdRedim);
                }
            }

            IVueMeuble vueMaj = controleur.obtenirVueMeuble(index);
            if (selectionService != null) {
                selectionService.setSelectionAvecIndex(vueMaj, index);
            } else {
                onSelectionChanged(vueMaj);
            }

            if (editorPanel != null) {
                editorPanel.repaint();
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Valeurs invalide(s). Utilisez des nombres (ex : 12.5).",
                    "Erreur de saisie",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void appliquerModifsPiece() {
        if (!(selectionCourante instanceof IVuePiece)) {
            JOptionPane.showMessageDialog(this,
                    "Aucune pièce sélectionnée.",
                    "Modification pièce",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        // TODO: Gérer la modification des pièces irrégulières
        // Actuellement, cette méthode ne fonctionne que pour les pièces rectangulaires.
        // Pour les pièces irrégulières, il faudrait permettre de modifier les sommets
        // (ajouter, supprimer, déplacer) via une interface similaire à la création.

        try {
            double largeur = Double.parseDouble(
                    txtPieceLargeur.getText().trim().replace(',', '.'));
            double longueur = Double.parseDouble(
                    txtPieceLongueur.getText().trim().replace(',', '.'));

            if (largeur <= 0 || longueur <= 0) {
                JOptionPane.showMessageDialog(this,
                        "Les dimensions doivent être positives.",
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (editorPanel != null) {
                editorPanel.setPieceDimensionsPouces(largeur, longueur);
            } else {
                controleur.definirPiece(longueur, largeur);
            }

            IVuePiece nouvelleVue = controleur.getPiece();
            if (selectionService != null) {
                selectionService.setSelectionCourante(nouvelleVue);
            } else {
                onSelectionChanged(nouvelleVue);
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Valeurs invalides. Utilisez des nombres (ex : 120.0).",
                    "Erreur de saisie",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void appliquerModifsDrain() {
        // Si on est en train de mettre l'UI à jour, on ne fait rien
        if (majUIEnCours) return;
        if (controleur == null) return;
        if (indexMeubleDrain < 0 || indexDrainCourant < 0) return;

        try {
            // 1) Récupérer ce qui est dans les spinners
            double xUI   = ((Number) spDrainX.getValue()).doubleValue();
            double yUI   = ((Number) spDrainY.getValue()).doubleValue();
            double dUI   = ((Number) spDrainDiametre.getValue()).doubleValue();

            String uX  = (String) cbDrainXUnit.getSelectedItem();
            String uY  = (String) cbDrainYUnit.getSelectedItem();
            String uD  = (String) cbDrainDiamUnit.getSelectedItem();

            // 2) Convertir en pouces (valeurs RELATIVES au meuble)
            double xRelPouces = toPouces(xUI, uX);
            double yRelPouces = toPouces(yUI, uY);
            double diamPouces = toPouces(dUI, uD);

            // 3) Récupérer le meuble pour avoir ses coordonnées absolues
//            IVueMeuble m = controleur.obtenirVueMeuble(indexMeubleDrain);
//            double xAbs = m.getX() + xRelPouces;
//            double yAbs = m.getY() + yRelPouces;

            IVueMeuble m = controleur.obtenirVueMeuble(indexMeubleDrain);

            String origine = (cbDrainOrigine != null)
                    ? (String) cbDrainOrigine.getSelectedItem()
                    : "Coin sup. gauche";
            double xAbs, yAbs;
            double xMeuble = m.getX();
            double yMeuble = m.getY();
            double largeur = m.getLargeur();
            double longueur = m.getLongueur();
            switch (origine) {
                case "Coin sup. droit" -> {
                    xAbs = (xMeuble + largeur) - xRelPouces;
                    yAbs = yMeuble + yRelPouces;
                }
                case "Coin inf. gauche" -> {
                    xAbs = xMeuble + xRelPouces;
                    yAbs = (yMeuble + longueur) - yRelPouces;
                }
                case "Coin inf. droit" -> {
                    xAbs = (xMeuble + largeur) - xRelPouces;
                    yAbs = (yMeuble + longueur) - yRelPouces;
                }
                default -> { // Coin sup. gauche
                    xAbs = xMeuble + xRelPouces;
                    yAbs = yMeuble + yRelPouces;
                }
            }

            // 4) Appeler le contrôleur / service domaine
            controleur.deplacerDrainMeuble(indexMeubleDrain, indexDrainCourant, xAbs, yAbs);
            controleur.changerDiametreDrainMeuble(indexMeubleDrain, indexDrainCourant, diamPouces);

            // 5) Mettre à jour juste les labels en haut (pas la sélection)
            posLabel.setText(String.format("Position : x=%.1f\", y=%.1f\"", xAbs, yAbs));
            selectionService.setSelectionCourante(new ControleurHeatMyFloor.ResultatRechercheDrain(indexMeubleDrain, indexDrainCourant));
            editorPanel.repaint();
            revalidate();

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private void supprimerMeubleSelectionne() {
        if (!(selectionCourante instanceof IVueMeuble m)) {
            JOptionPane.showMessageDialog(this,
                    "Aucun meuble sélectionné.",
                    "Suppression meuble",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int index = (selectionService != null)
                ? selectionService.getIndexDansModele()
                : -1;

        if (index < 0) {
            JOptionPane.showMessageDialog(this,
                    "Impossible de retrouver ce meuble dans le modèle.",
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        CommandeSupprimerMeuble cmd = null;
        if (gestionnaireAnnulation != null) {
            cmd = new CommandeSupprimerMeuble(controleur, m);
        }

        if (controleur != null) {
            try {
                controleur.supprimerMeuble(index);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Erreur lors de la suppression : " + ex.getMessage(),
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        if (cmd != null && gestionnaireAnnulation != null) {
            gestionnaireAnnulation.enregistrer(cmd);
        }

        selectionCourante = null;
        if (selectionService != null) {
            selectionService.setSelectionCourante(null);
        } else {
            onSelectionChanged(null);
        }

        if (editorPanel != null) {
            editorPanel.repaint();
        }
    }

    private double toPouces(double value, String unit) {
        if ("Pouces".equals(unit)) return value;
        if ("Pieds".equals(unit))  return value * 12.0;
        if ("cm".equals(unit))     return value / 2.54;
        return value;
    }

    private double fromPouces(double pouces, String unit) {
        if ("Pouces".equals(unit)) return pouces;
        if ("Pieds".equals(unit))  return pouces / 12.0;
        if ("cm".equals(unit))     return pouces * 2.54;
        return pouces;
    }

}
