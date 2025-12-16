    package org.example;

    import org.example.domain.controleur.ControleurHeatMyFloor;
    import org.example.domain.models.fil.Fil;
    import org.example.domain.models.piece.Unite;
    import org.example.domain.services.SelectionListener;
    import org.example.domain.services.SelectionService;
    import org.example.domain.vue.IVueMeuble;
    import org.example.domain.vue.IVuePiece;

    import org.example.domain.services.GestionnaireAnnulation;
    import org.example.domain.services.CommandeDeplacerMeuble;
    import org.example.domain.services.CommandeRedimmensionnerMeuble;
    import org.example.domain.services.CommandeSupprimerMeuble;
    import org.example.domain.services.CommandeModifierSommet;
    import org.example.domain.services.CommandeRedimensionnerPiece;
    import org.example.domain.services.OptionsApplication;
    import org.example.domain.models.piece.ConvertisseurImperial;

    import javax.swing.*;
    import java.awt.*;
    import java.util.ArrayList;

    import org.example.domain.services.OptionsApplication;


    import static org.example.domain.services.OptionsApplication.UniteImperiale.PIEDS;
    import static org.example.domain.services.OptionsApplication.UniteImperiale.POUCES;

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
    // Champs pieds/pouces pour les dimensions du meuble
    private JTextField txtMeubleLargeurFt;
    private JTextField txtMeubleLargeurIn;
    private JTextField txtMeubleLongueurFt;
    private JTextField txtMeubleLongueurIn;
    // Infos thermostat (affichées dans le panneau Pièce)
    private JLabel lblThermoPresent;
    private JTextField txtThermoMur;
    private JTextField txtThermoOffset;
    private JTextField txtMeubleLargeur;
    // Infos thermostat (affichées dans le panneau Pièce)
    private JTextField txtMeubleLongueur;
    private JButton btnAppliquerMeuble;
    private JButton btnSupprimerMeuble;

    // Champs pieds/pouces pour les dimensions de la pièce
    private JTextField txtPieceLargeurFt;
    private JTextField txtPieceLargeurIn;
    private JTextField txtPieceLongueurFt;
    private JTextField txtPieceLongueurIn;
    private JSpinner spPieceLargeurRatio;
    private JSpinner spPieceLongueurRatio;
    private JButton btnAppliquerPiece;

    // Mode de redimensionnement: "dimensions" ou "ratio"
    private JComboBox<String> cbModeRedimensionnement;
    private JLabel lblPieceLargeur;
    private JLabel lblPieceLongueur;

    // Panneaux pour les champs de dimensions/ratios (pour basculer entre TextField et Spinner)
    private JPanel largeurPanel;
    private JPanel longueurPanel;
    // Labels pour les unités ft et in
    private JLabel lblLargeurFt;
    private JLabel lblLargeurIn;
    private JLabel lblLongueurFt;
    private JLabel lblLongueurIn;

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
    private JPanel panelThermostat;

    // =================== THERMOSTAT ===================

    private JSpinner spThermoOffset;
    private JComboBox<org.example.domain.services.OptionsApplication.UniteImperiale> cbThermoOffsetUnit;

    private JComboBox<Integer> cbThermoMur;
    private JButton btnPlacerThermostat;
    private JButton btnThermoAppliquer;


    private static final class MurItem {
        final int index;
        final org.example.domain.models.piece.Mur mur;

        MurItem(int index, org.example.domain.models.piece.Mur mur) {
            this.index = index;
            this.mur = mur;
        }

        @Override
        public String toString() {
            return "Mur " + index;
        }
    }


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

    // --- Unités du meuble (pour position X/Y uniquement) ---
    private JComboBox<String> cbMeubleXUnit;
    private JComboBox<String> cbMeubleYUnit;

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
        setPreferredSize(new Dimension(300, 0));

        // Conteneur principal qui va défiler dans un JScrollPane
        JPanel contenu = new JPanel();
        contenu.setOpaque(false);
        contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
        contenu.setBorder(BorderFactory.createEmptyBorder(20, 5, 20, 5));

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
        panelMeuble.setMaximumSize(new Dimension(290, Integer.MAX_VALUE));
        panelMeuble.setAlignmentX(Component.CENTER_ALIGNMENT);
        panelMeuble.setMinimumSize(new Dimension(290, 200));
        panelMeuble.setPreferredSize(new Dimension(290, 200));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 3, 2, 3);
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

        // --- Champs de dimensions du meuble (largeur, longueur) en pieds/pouces ---
        txtMeubleLargeurFt = new JTextField(3);
        txtMeubleLargeurFt.setHorizontalAlignment(JTextField.CENTER);
        txtMeubleLargeurIn = new JTextField(5);
        txtMeubleLargeurIn.setHorizontalAlignment(JTextField.CENTER);

        txtMeubleLongueurFt = new JTextField(3);
        txtMeubleLongueurFt.setHorizontalAlignment(JTextField.CENTER);
        txtMeubleLongueurIn = new JTextField(5);
        txtMeubleLongueurIn.setHorizontalAlignment(JTextField.CENTER);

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

        // ----- Ligne Largeur (pieds/pouces) -----
        c.gridx = 0;
        c.gridy = row;
        c.insets = new Insets(2, 3, 2, 25); // Augmenter l'espacement à droite du label
        c.weightx = 0.0; // Ne pas étirer le label
        c.anchor = GridBagConstraints.WEST; // Label aligné à gauche
        c.fill = GridBagConstraints.NONE; // Ne pas étirer le label
        panelMeuble.add(new JLabel("Largeur :"), c);

        c.gridx = 1;
        c.insets = new Insets(2, 3, 2, 3); // Réinitialiser pour les champs
        c.weightx = 1.0; // Étirer les champs
        c.anchor = GridBagConstraints.EAST; // Champs alignés à droite
        c.fill = GridBagConstraints.HORIZONTAL; // Étirer horizontalement pour prendre tout l'espace
        JPanel largRight = new JPanel();
        largRight.setOpaque(false);
        largRight.setLayout(new BoxLayout(largRight, BoxLayout.X_AXIS));
        largRight.add(Box.createHorizontalGlue()); // Pousse les champs vers la droite
        largRight.add(txtMeubleLargeurFt);
        largRight.add(new JLabel("ft"));
        largRight.add(Box.createHorizontalStrut(4));
        largRight.add(txtMeubleLargeurIn);
        largRight.add(new JLabel("in"));

        panelMeuble.add(largRight, c);
        row++;

        // ----- Ligne Longueur (pieds/pouces) -----
        c.gridx = 0;
        c.gridy = row;
        c.insets = new Insets(2, 3, 2, 25); // Augmenter l'espacement à droite du label
        c.weightx = 0.0; // Ne pas étirer le label
        c.anchor = GridBagConstraints.WEST; // Label aligné à gauche
        c.fill = GridBagConstraints.NONE; // Ne pas étirer le label
        panelMeuble.add(new JLabel("Longueur :"), c);

        c.gridx = 1;
        c.insets = new Insets(2, 3, 2, 3); // Réinitialiser pour les champs
        c.weightx = 1.0; // Étirer les champs
        c.anchor = GridBagConstraints.EAST; // Champs alignés à droite
        c.fill = GridBagConstraints.HORIZONTAL; // Étirer horizontalement pour prendre tout l'espace
        JPanel longRight = new JPanel();
        longRight.setOpaque(false);
        longRight.setLayout(new BoxLayout(longRight, BoxLayout.X_AXIS));
        longRight.add(Box.createHorizontalGlue()); // Pousse les champs vers la droite
        longRight.add(txtMeubleLongueurFt);
        longRight.add(new JLabel("ft"));
        longRight.add(Box.createHorizontalStrut(4));
        longRight.add(txtMeubleLongueurIn);
        longRight.add(new JLabel("in"));

        panelMeuble.add(longRight, c);
        row++;

        // ----- Bouton appliquer au meuble -----
        btnAppliquerMeuble = new JButton("Appliquer");
        btnAppliquerMeuble.addActionListener(e -> appliquerModifsMeuble());
        c.gridx = 0; c.gridy = row; c.gridwidth = 2;
        panelMeuble.add(btnAppliquerMeuble, c);
        row++;

        // ----- Bouton supprimer le meuble -----
        btnSupprimerMeuble = new JButton("Supprimer");
        btnSupprimerMeuble.addActionListener(e -> supprimerMeubleSelectionne());
        c.gridx = 0; c.gridy = row; c.gridwidth = 2;
        panelMeuble.add(btnSupprimerMeuble, c);
        row++;

        // Composant invisible pour combler l'espace vertical et égaliser la hauteur avec le panel Pièce
        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 2;
        c.weighty = 1.0; // Prendre tout l'espace vertical restant
        c.fill = GridBagConstraints.VERTICAL;
        JPanel spacerMeuble = new JPanel();
        spacerMeuble.setOpaque(false);
        panelMeuble.add(spacerMeuble, c);

        // =========================================================
        // ================  PANEL PIÈCE SÉLECTIONNÉE  =============
        // =========================================================
        panelPiece = new JPanel();
        panelPiece.setOpaque(false);
        panelPiece.setLayout(new GridBagLayout());
        panelPiece.setBorder(BorderFactory.createTitledBorder("Pièce sélectionnée"));
        panelPiece.setMaximumSize(new Dimension(290, Integer.MAX_VALUE));
        panelPiece.setAlignmentX(Component.CENTER_ALIGNMENT);
        panelPiece.setMinimumSize(new Dimension(290, 200));
        panelPiece.setPreferredSize(new Dimension(290, 200));

        GridBagConstraints cp = new GridBagConstraints();
        cp.insets = new Insets(2, 3, 2, 3);
        cp.anchor = GridBagConstraints.WEST;
        cp.fill = GridBagConstraints.HORIZONTAL;
        cp.weightx = 1.0;

        int rowP = 0;

        // ----- Mode de redimensionnement -----
        cp.gridx = 0;
        cp.gridy = rowP;
        cp.gridwidth = 2; // S'étendre sur les deux colonnes
        cp.weightx = 1.0;
        cp.fill = GridBagConstraints.HORIZONTAL;
        cp.anchor = GridBagConstraints.WEST;
        cp.insets = new Insets(2, 3, 2, 3);
        cbModeRedimensionnement = new JComboBox<>(new String[] { "Dimensions absolues", "Redimensionnement proportionnel" });
        cbModeRedimensionnement.addActionListener(e -> mettreAJourInterfacePiece());
        panelPiece.add(cbModeRedimensionnement, cp);
        rowP++;

        // Réinitialiser les contraintes pour les lignes suivantes
        cp.gridwidth = 1;
        cp.weightx = 1.0;
        cp.fill = GridBagConstraints.HORIZONTAL;

        // Champs pieds/pouces pour les dimensions de la pièce
        txtPieceLargeurFt = new JTextField(3);
        txtPieceLargeurFt.setHorizontalAlignment(JTextField.CENTER);
        txtPieceLargeurIn = new JTextField(5);
        txtPieceLargeurIn.setHorizontalAlignment(JTextField.CENTER);

        txtPieceLongueurFt = new JTextField(3);
        txtPieceLongueurFt.setHorizontalAlignment(JTextField.CENTER);
        txtPieceLongueurIn = new JTextField(5);
        txtPieceLongueurIn.setHorizontalAlignment(JTextField.CENTER);

        // Spinners pour les facteurs de redimensionnement proportionnel
        spPieceLargeurRatio = new JSpinner(new SpinnerNumberModel(1.0, 0.01, 100.0, 0.1));
        JSpinner.DefaultEditor editorLargeurRatio = (JSpinner.DefaultEditor) spPieceLargeurRatio.getEditor();
        editorLargeurRatio.getTextField().setHorizontalAlignment(JTextField.CENTER);

        spPieceLongueurRatio = new JSpinner(new SpinnerNumberModel(1.0, 0.01, 100.0, 0.1));
        JSpinner.DefaultEditor editorLongueurRatio = (JSpinner.DefaultEditor) spPieceLongueurRatio.getEditor();
        editorLongueurRatio.getTextField().setHorizontalAlignment(JTextField.CENTER);

        // ----- Ligne largeur pièce / facteur X -----
        cp.gridx = 0;
        cp.gridy = rowP;
        cp.insets = new Insets(2, 3, 2, 25); // Augmenter l'espacement à droite du label
        cp.ipadx = 0;
        cp.weightx = 0.0; // Ne pas étirer le label
        cp.anchor = GridBagConstraints.WEST; // Label aligné à gauche
        cp.fill = GridBagConstraints.NONE; // Ne pas étirer le label
        lblPieceLargeur = new JLabel("Largeur :");
        panelPiece.add(lblPieceLargeur, cp);
        cp.gridx = 1;
        cp.insets = new Insets(2, 3, 2, 3); // Réinitialiser pour les champs
        cp.ipadx = 0;
        cp.weightx = 1.0; // Étirer les champs
        cp.anchor = GridBagConstraints.EAST; // Champs alignés à droite
        cp.fill = GridBagConstraints.HORIZONTAL; // Étirer horizontalement pour prendre tout l'espace
        largeurPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        largeurPanel.setOpaque(false);
        // Champs pieds/pouces pour mode dimensions
        largeurPanel.add(txtPieceLargeurFt);
        lblLargeurFt = new JLabel("ft");
        largeurPanel.add(lblLargeurFt);
        largeurPanel.add(Box.createHorizontalStrut(4));
        largeurPanel.add(txtPieceLargeurIn);
        lblLargeurIn = new JLabel("in");
        largeurPanel.add(lblLargeurIn);
        // Spinner pour mode ratio
        largeurPanel.add(spPieceLargeurRatio);
        spPieceLargeurRatio.setVisible(false); // Caché par défaut
        panelPiece.add(largeurPanel, cp);
        rowP++;

        // ----- Ligne longueur pièce / facteur Y -----
        cp.gridx = 0;
        cp.gridy = rowP;
        cp.insets = new Insets(2, 3, 2, 25); // Augmenter l'espacement à droite du label
        cp.ipadx = 0;
        cp.weightx = 0.0; // Ne pas étirer le label
        cp.anchor = GridBagConstraints.WEST; // Label aligné à gauche
        cp.fill = GridBagConstraints.NONE; // Ne pas étirer le label
        lblPieceLongueur = new JLabel("Longueur :");
        panelPiece.add(lblPieceLongueur, cp);
        cp.gridx = 1;
        cp.insets = new Insets(2, 3, 2, 3); // Réinitialiser pour les champs
        cp.ipadx = 0;
        cp.weightx = 1.0; // Étirer les champs
        cp.anchor = GridBagConstraints.EAST; // Champs alignés à droite
        cp.fill = GridBagConstraints.HORIZONTAL; // Étirer horizontalement pour prendre tout l'espace
        longueurPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        longueurPanel.setOpaque(false);
        // Champs pieds/pouces pour mode dimensions
        longueurPanel.add(txtPieceLongueurFt);
        lblLongueurFt = new JLabel("ft");
        longueurPanel.add(lblLongueurFt);
        longueurPanel.add(Box.createHorizontalStrut(4));
        longueurPanel.add(txtPieceLongueurIn);
        lblLongueurIn = new JLabel("in");
        longueurPanel.add(lblLongueurIn);
        // Spinner pour mode ratio
        longueurPanel.add(spPieceLongueurRatio);
        spPieceLongueurRatio.setVisible(false); // Caché par défaut
        panelPiece.add(longueurPanel, cp);
        rowP++;

        // ----- Bouton appliquer à la pièce -----
        btnAppliquerPiece = new JButton("Appliquer");
        btnAppliquerPiece.addActionListener(e -> appliquerModifsPiece());
        cp.gridx = 0;
        cp.gridy = rowP;
        cp.gridwidth = 2;
        cp.fill = GridBagConstraints.HORIZONTAL;
        cp.anchor = GridBagConstraints.WEST;
        cp.insets = new Insets(2, 3, 2, 3);
        panelPiece.add(btnAppliquerPiece, cp);
        rowP++;

        // Initialiser l'interface
        mettreAJourInterfacePiece();

        // =====================
        // THERMOSTAT
        // =====================
        this.panelThermostat = new JPanel(new GridBagLayout());
        this.panelThermostat.setOpaque(false);
        this.panelThermostat.setBorder(BorderFactory.createTitledBorder("Thermostat"));
        this.panelThermostat.setMaximumSize(new Dimension(290, Integer.MAX_VALUE));
        this.panelThermostat.setAlignmentX(Component.CENTER_ALIGNMENT);

        GridBagConstraints t = new GridBagConstraints();
        t.insets = new Insets(4, 6, 4, 6);
        t.fill = GridBagConstraints.HORIZONTAL;
        t.weightx = 1.0;

        // Offset label
        t.gridx = 0;
        t.gridy = 0;
        this.panelThermostat.add(new JLabel("Offset sur mur :"), t);

        // Offset spinner + unité (à droite)
        spThermoOffset = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10000.0, 0.5));
        cbThermoOffsetUnit = new JComboBox<>(OptionsApplication.UniteImperiale.values());

        JPanel thermoOffsetRight = new JPanel();
        thermoOffsetRight.setOpaque(false);
        thermoOffsetRight.setLayout(new BoxLayout(thermoOffsetRight, BoxLayout.X_AXIS));
        thermoOffsetRight.add(spThermoOffset);
        thermoOffsetRight.add(Box.createHorizontalStrut(6));
        thermoOffsetRight.add(cbThermoOffsetUnit);

        t.gridx = 1;
        this.panelThermostat.add(thermoOffsetRight, t);

        // Mur label
        t.gridy++;
        t.gridx = 0;
        this.panelThermostat.add(new JLabel("Mur :"), t);

        // Mur combo
        cbThermoMur = new JComboBox<>();
        t.gridx = 1;
        this.panelThermostat.add(cbThermoMur, t);

        // Bouton placer
        t.gridy++;
        t.gridx = 0;
        t.gridwidth = 2;

        JButton btnPlacerThermo = new JButton("Placer thermostat");
        btnPlacerThermo.addActionListener(e -> placerThermostatDepuisUI());
        this.panelThermostat.add(btnPlacerThermo, t);

        // Remplir la liste des murs maintenant (si piece existe déjà)
        refreshThermostatMurs();

        // Caché par défaut
        this.panelThermostat.setVisible(false);

        // =========================================================
        // ================  PANEL DRAIN SÉLECTIONNÉ  ==============
        // =========================================================
        panelDrain = new JPanel();
        panelDrain.setOpaque(false);
        panelDrain.setLayout(new GridBagLayout());
        panelDrain.setBorder(BorderFactory.createTitledBorder("Drain sélectionné"));
        panelDrain.setMaximumSize(new Dimension(290, Integer.MAX_VALUE));
        panelDrain.setAlignmentX(Component.CENTER_ALIGNMENT);
        panelDrain.setMinimumSize(new Dimension(290, 200));
        panelDrain.setPreferredSize(new Dimension(290, 200));

        GridBagConstraints cd = new GridBagConstraints();
        cd.insets = new Insets(2, 3, 2, 3);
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
        spDrainX = new JSpinner(new SpinnerNumberModel(0.0, -10000.0, 10000.0, 0.1));
        JSpinner.DefaultEditor editorDrainX = (JSpinner.DefaultEditor) spDrainX.getEditor();
        editorDrainX.getTextField().setHorizontalAlignment(JTextField.CENTER);
        cbDrainXUnit = createUnitCombo();

        JPanel panelX = new JPanel();
        panelX.setOpaque(false);
        panelX.setLayout(new BoxLayout(panelX, BoxLayout.X_AXIS));
        panelX.add(spDrainX);
        panelX.add(Box.createHorizontalStrut(4));
        panelX.add(cbDrainXUnit);

        cd.gridx = 0;
        cd.gridy = rowD;
        cd.insets = new Insets(2, 3, 2, 25); // Augmenter l'espacement à droite du label
        cd.weightx = 0.0; // Ne pas étirer le label
        cd.anchor = GridBagConstraints.WEST; // Label aligné à gauche
        cd.fill = GridBagConstraints.NONE; // Ne pas étirer le label
        JLabel labelDrainX = new JLabel("X :");
        labelDrainX.setToolTipText("Coordonnée X relative au coin supérieur gauche du meuble");
        panelDrain.add(labelDrainX, cd);
        cd.gridx = 1;
        cd.insets = new Insets(2, 3, 2, 3); // Réinitialiser pour les champs
        cd.weightx = 1.0; // Étirer les champs
        cd.anchor = GridBagConstraints.EAST; // Champs alignés à droite
        cd.fill = GridBagConstraints.HORIZONTAL; // Étirer horizontalement pour prendre tout l'espace
        panelDrain.add(panelX, cd);
        rowD++;

        // --- Y ---
        spDrainY = new JSpinner(new SpinnerNumberModel(0.0, -10000.0, 10000.0, 0.1));
        JSpinner.DefaultEditor editorDrainY = (JSpinner.DefaultEditor) spDrainY.getEditor();
        editorDrainY.getTextField().setHorizontalAlignment(JTextField.CENTER);
        cbDrainYUnit = createUnitCombo();

        JPanel panelY = new JPanel();
        panelY.setOpaque(false);
        panelY.setLayout(new BoxLayout(panelY, BoxLayout.X_AXIS));
        panelY.add(spDrainY);
        panelY.add(Box.createHorizontalStrut(4));
        panelY.add(cbDrainYUnit);

        cd.gridx = 0;
        cd.gridy = rowD;
        cd.insets = new Insets(2, 3, 2, 25); // Augmenter l'espacement à droite du label
        cd.weightx = 0.0; // Ne pas étirer le label
        cd.anchor = GridBagConstraints.WEST; // Label aligné à gauche
        cd.fill = GridBagConstraints.NONE; // Ne pas étirer le label
        JLabel labelDrainY = new JLabel("Y :");
        labelDrainY.setToolTipText("Coordonnée Y relative au coin supérieur gauche du meuble");
        panelDrain.add(labelDrainY, cd);
        cd.gridx = 1;
        cd.insets = new Insets(2, 3, 2, 3); // Réinitialiser pour les champs
        cd.weightx = 1.0; // Étirer les champs
        cd.anchor = GridBagConstraints.EAST; // Champs alignés à droite
        cd.fill = GridBagConstraints.HORIZONTAL; // Étirer horizontalement pour prendre tout l'espace
        panelDrain.add(panelY, cd);
        rowD++;

        // --- Diamètre ---
        spDrainDiametre = new JSpinner(new SpinnerNumberModel(2.0, 0.1, 1000.0, 0.1));
        JSpinner.DefaultEditor editorDrainD = (JSpinner.DefaultEditor) spDrainDiametre.getEditor();
        editorDrainD.getTextField().setHorizontalAlignment(JTextField.CENTER);
        cbDrainDiamUnit = createUnitCombo();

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
        btnAppliquerDrain.setPreferredSize(new Dimension(240, 30));
        btnAppliquerDrain.setMaximumSize(new Dimension(240, 30));

        cd.gridx = 0;
        cd.gridy = rowD;
        cd.gridwidth = 2;
        panelDrain.add(btnAppliquerDrain, cd);
        rowD++;

        // Composant invisible pour combler l'espace vertical et égaliser la hauteur
        cd.gridx = 0;
        cd.gridy = rowD;
        cd.gridwidth = 2;
        cd.weighty = 1.0; // Prendre tout l'espace vertical restant
        cd.fill = GridBagConstraints.VERTICAL;
        JPanel spacerDrain = new JPanel();
        spacerDrain.setOpaque(false);
        panelDrain.add(spacerDrain, cd);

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
        panelPoint.setMaximumSize(new Dimension(290, Integer.MAX_VALUE));
        panelPoint.setAlignmentX(Component.CENTER_ALIGNMENT);
        panelPoint.setMinimumSize(new Dimension(290, 200));
        panelPoint.setPreferredSize(new Dimension(290, 200));

        GridBagConstraints cpt = new GridBagConstraints();
        cpt.insets = new Insets(2, 3, 2, 3);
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
        rowPt++;

        // Composant invisible pour combler l'espace vertical et égaliser la hauteur
        cpt.gridx = 0;
        cpt.gridy = rowPt;
        cpt.gridwidth = 2;
        cpt.weighty = 1.0; // Prendre tout l'espace vertical restant
        cpt.fill = GridBagConstraints.VERTICAL;
        JPanel spacerPoint = new JPanel();
        spacerPoint.setOpaque(false);
        panelPoint.add(spacerPoint, cpt);

        contenu.add(Box.createVerticalStrut(15));
        contenu.add(panelPiece);
        contenu.add(Box.createVerticalStrut(15));
        contenu.add(panelDrain);
        contenu.add(Box.createVerticalStrut(15));
        contenu.add(panelPoint);
        contenu.add(Box.createVerticalStrut(15));
        contenu.add(panelThermostat);

        add(new JScrollPane(
                        contenu,
                        JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                        JScrollPane.HORIZONTAL_SCROLLBAR_NEVER),
                BorderLayout.CENTER);
    }

    private JComboBox<String> createUnitCombo() {
        return new JComboBox<>(new String[] { "Pouces", "Pieds" });
    }

    private void refreshThermostatMurs() {
        if (cbThermoMur == null) return;
        cbThermoMur.removeAllItems();

        if (controleur == null) return;

        org.example.domain.models.piece.Piece p = controleur.getPieceReelle();
        if (p == null) return;

        java.util.List<org.example.domain.models.piece.Mur> murs = p.getMurs();
        if (murs == null) return;

        for (int i = 0; i < murs.size(); i++) {
            cbThermoMur.addItem(i); // ✅ on stocke l’index
        }

        if (cbThermoMur.getItemCount() > 0) cbThermoMur.setSelectedIndex(0);
    }

    private void placerThermostatDepuisUI() {
        if (controleur == null) return;

        double val = ((Number) spThermoOffset.getValue()).doubleValue();

        String unit = (String) cbThermoOffsetUnit.getSelectedItem();
        if (unit == null) unit = "Pouces";

        double offsetPouces = toPouces(val, unit);

        Integer indexMur = (Integer) cbThermoMur.getSelectedItem();
        if (indexMur == null) indexMur = 0;

        // Sauvegarder l'ancien état pour undo/redo
        Integer ancienIndexMur = null;
        Double ancienOffsetPouces = null;
        var ancienDTO = controleur.getThermostatDTO();
        if (ancienDTO != null) {
            ancienIndexMur = ancienDTO.indexMur();
            ancienOffsetPouces = ancienDTO.distanceDepuisDebut();
        }

        controleur.definirThermostatPouces(indexMur, offsetPouces);
        
        // Enregistrer la commande undo/redo
        if (gestionnaireAnnulation != null) {
            org.example.domain.services.CommandeModifierThermostat cmd = 
                new org.example.domain.services.CommandeModifierThermostat(
                    controleur, ancienIndexMur, ancienOffsetPouces, indexMur, offsetPouces);
            gestionnaireAnnulation.enregistrer(cmd);
        }
    }

    private void afficherThermostatDansSidePanel() {
        refreshThermostatMurs();

        if (controleur == null || !controleur.aUnThermostat()) return;

        // Offset en pouces par défaut
        double[] pos = controleur.getThermostatPositionPouces();
        // Si tu as un getter offset direct c’est mieux, sinon on laisse 0
        // (optionnel) : spThermoOffset.setValue(controleur.getThermostatOffsetPouces());

        cbThermoOffsetUnit.setSelectedItem(POUCES);
    }

    private void appliquerThermostatDepuisSidePanel() {
        if (controleur == null) return;

        Integer murIndex = (Integer) cbThermoMur.getSelectedItem();
        if (murIndex == null) murIndex = 0;

        double val = ((Number) spThermoOffset.getValue()).doubleValue();
        OptionsApplication.UniteImperiale u =
                (OptionsApplication.UniteImperiale) cbThermoOffsetUnit.getSelectedItem();
        if (u == null) u = POUCES;

        double offsetPouces = (u == PIEDS) ? val * 12.0 : val;

        try {
            // Sauvegarder l'ancien état pour undo/redo
            Integer ancienIndexMur = null;
            Double ancienOffsetPouces = null;
            var ancienDTO = controleur.getThermostatDTO();
            if (ancienDTO != null) {
                ancienIndexMur = ancienDTO.indexMur();
                ancienOffsetPouces = ancienDTO.distanceDepuisDebut();
            }

            controleur.definirThermostatPouces(murIndex, offsetPouces);
            
            // Enregistrer la commande undo/redo
            if (gestionnaireAnnulation != null) {
                org.example.domain.services.CommandeModifierThermostat cmd = 
                    new org.example.domain.services.CommandeModifierThermostat(
                        controleur, ancienIndexMur, ancienOffsetPouces, murIndex, offsetPouces);
                gestionnaireAnnulation.enregistrer(cmd);
            }
            
            // si tu as accès à l'editorPanel ici: editorPanel.repaint();
        } catch (Exception ex) {
            // optionnel: afficher dans un label de statut
            System.out.println("Thermostat: " + ex.getMessage());
        }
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
            posLabel.setText(formaterPosition(point.getX(), point.getY()));
            // Vérifier si on est en mode édition ou création
            boolean enModeEdition = (editorPanel != null && editorPanel.estEnModeCreationPieceIrreguliere());
            dimLabel.setText(enModeEdition ? "Mode : édition pièce irrégulière" : "Mode : création pièce irrégulière");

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
     * Modifie directement le sommet dans la pièce existante.
     */
    private void appliquerModifsPoint() {
        if (editorPanel == null || controleur == null) return;

        Integer indexPoint = editorPanel.getPointSélectionnéIndex();
        if (indexPoint == null) return;

        try {
            // Obtenir l'ancien point avant modification
            java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
            if (sommets == null || indexPoint < 0 || indexPoint >= sommets.size()) return;
            org.example.domain.models.piece.Point ancienPoint = sommets.get(indexPoint);

            double xPouces = toPouces(((Number) spPointX.getValue()).doubleValue(),
                    (String) cbPointXUnit.getSelectedItem());
            double yPouces = toPouces(((Number) spPointY.getValue()).doubleValue(),
                    (String) cbPointYUnit.getSelectedItem());

            // Créer le nouveau point
            org.example.domain.models.piece.Point nouveauPoint =
                new org.example.domain.models.piece.Point(xPouces, yPouces);

            // Vérifier si le point a réellement changé
            if (ancienPoint.getX() == nouveauPoint.getX() && ancienPoint.getY() == nouveauPoint.getY()) {
                return; // Pas de changement, pas besoin d'enregistrer de commande
            }

            // Modifier le sommet
            controleur.modifierSommetPiece(indexPoint, nouveauPoint);

            // Enregistrer la commande undo/redo
            if (gestionnaireAnnulation != null) {
                CommandeModifierSommet cmd = new CommandeModifierSommet(
                        controleur,
                        indexPoint,
                        ancienPoint,
                        nouveauPoint
                );
                gestionnaireAnnulation.enregistrer(cmd);
            }

            // Synchroniser le handler avec la pièce réelle après modification
            if (editorPanel.estEnModeCreationPieceIrreguliere()) {
                sommets = controleur.getSommetsPiece();
                if (sommets != null && !sommets.isEmpty()) {
                    // Recharger les sommets dans le handler pour synchronisation
                    editorPanel.synchroniserHandlerAvecPiece();
                }
            }

            // Mettre à jour l'affichage
            mettreÀJourPointSélectionné();

            // Rafraîchir l'éditeur
            if (editorPanel != null) {
                editorPanel.repaint();
            }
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
            if (panelThermostat != null) panelThermostat.setVisible(false);


            // Par défaut, aucun drain sélectionné
            if (nouvelleSelection == null || !(nouvelleSelection instanceof ControleurHeatMyFloor.ResultatRechercheDrain)) {
                indexMeubleDrain = -1;
                indexDrainCourant = -1;
            }
            // indexMeubleDrain = -1;
            // indexDrainCourant = -1;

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

                // Afficher la position dans l'unité du menu Options (pour affichage uniquement)
                posLabel.setText(formaterPosition(m.getX(), m.getY()));

                // Afficher les dimensions dans l'unité du menu Options (pour affichage uniquement)
                dimLabel.setText(formaterDimensions(m.getLargeur(), m.getLongueur()));

                spMeubleX.setValue(m.getX());
                spMeubleY.setValue(m.getY());

                // Remplir les champs pieds/pouces
                txtMeubleLargeurIn.setText(String.format("%.1f",ConvertisseurImperial.inchesRemainder(m.getLargeur())));
                txtMeubleLongueurFt.setText(String.valueOf(ConvertisseurImperial.inchesToFeet(m.getLongueur())));
                txtMeubleLongueurIn.setText(String.format("%.1f",ConvertisseurImperial.inchesRemainder(m.getLongueur())));

                if (cbMeubleXUnit != null) cbMeubleXUnit.setSelectedItem("Pouces");
                if (cbMeubleYUnit != null) cbMeubleYUnit.setSelectedItem("Pouces");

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
                // Afficher les dimensions dans l'unité du menu Options (pour affichage uniquement)
                dimLabel.setText(formaterDimensions(p.getLargeur(), p.getLongueur()));

                // NE PAS mettre à jour les champs directement ici
                // Laisser mettreAJourInterfacePiece() gérer cela selon le mode

                panelPiece.setVisible(true);

                // Mettre à jour l'interface selon le mode sélectionné
                // Cette méthode gère correctement les valeurs selon le mode
                mettreAJourInterfacePiece();

                revalidate();
                repaint();
                return;
            }

            // ====== THERMOSTAT ======
            if (nouvelleSelection instanceof org.example.domain.models.piece.Thermostat t) {

                // Header à droite
                titreSelectionLabel.setText("Sélection : thermostat");
                typeLabel.setText("Type : thermostat");

                org.example.domain.models.piece.Point pos = t.getPosition();
                posLabel.setText(String.format("Position : x=%.1f\", y=%.1f\"", pos.getX(), pos.getY()));
                dimLabel.setText(" ");

                // ---- Afficher uniquement le panel Thermostat ----
//                panelPiece.setVisible(false);
//                panelMeuble.setVisible(false);

                // ---- Pré-remplir l'UI Thermostat depuis l'objet ----
                try {
                    // mur associé: retrouver son index dans la liste des murs de la pièce
                    if (controleur != null && cbThermoMur != null) {
                        var piece = controleur.getPieceReelle();
                        if (piece != null) {
                            var murs = piece.getMurs();
                            var murT = t.getMurAssocie();

                            int idx = 0;
                            for (int i = 0; i < murs.size(); i++) {
                                // si Mur n'a pas equals, compare par coordonnées
                                var m = murs.get(i);
                                if (m.getDebut().getX() == murT.getDebut().getX()
                                        && m.getDebut().getY() == murT.getDebut().getY()
                                        && m.getFin().getX() == murT.getFin().getX()
                                        && m.getFin().getY() == murT.getFin().getY()) {
                                    idx = i;
                                    break;
                                }
                            }
                            cbThermoMur.setSelectedIndex(Math.max(0, Math.min(idx, cbThermoMur.getItemCount()-1)));
                        }
                    }

                    // offset sur mur: le Thermostat garde déjà la distance
                    if (spThermoOffset != null) {
                        spThermoOffset.setValue(t.getDistanceDepuisDebut());
                    }

                    // unité -> pouces (si ton combo est en String)
                    if (cbThermoOffsetUnit != null) {
                        cbThermoOffsetUnit.setSelectedItem("Pouces");
                    }

                } catch (Exception ignore) {
                    // pas bloquant si un champ est null ou si la liste de murs diffère
                }
                panelThermostat.setVisible(true);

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
                            posLabel.setText(formaterPosition(d.getX(), d.getY()));
                            dimLabel.setText("Meuble parent : " + m.getType());

                            double xAbs = d.getX();
                            double yAbs = d.getY();

                            // selon l’origine choisie
                            String origine = (cbDrainOrigine != null)
                                    ? (String) cbDrainOrigine.getSelectedItem()
                                    : "Coin sup. gauche";

                            double xRelPouces;
                            double yRelPouces;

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

            // Lire les dimensions depuis les champs pieds/pouces
            int ftLargeur = Integer.parseInt(txtMeubleLargeurFt.getText().trim().replace(',', '.'));
            double inLargeur = Double.parseDouble(txtMeubleLargeurIn.getText().trim().replace(',', '.'));
            int ftLongueur = Integer.parseInt(txtMeubleLongueurFt.getText().trim().replace(',', '.'));
            double inLongueur = Double.parseDouble(txtMeubleLongueurIn.getText().trim().replace(',', '.'));

            // Conversion -> pouces
            double x = toPouces(xVal, (String) cbMeubleXUnit.getSelectedItem());
            double y = toPouces(yVal, (String) cbMeubleYUnit.getSelectedItem());
            double largeur = ConvertisseurImperial.feetInchesToInches(ftLargeur, inLargeur);
            double longueur = ConvertisseurImperial.feetInchesToInches(ftLongueur, inLongueur);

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

    /**
     * Met à jour les valeurs affichées de la pièce en pieds/pouces.
     */
    private void mettreAJourValeursPiece() {
        if (!(selectionCourante instanceof IVuePiece p)) return;
        if (cbModeRedimensionnement == null) return;

        String mode = (String) cbModeRedimensionnement.getSelectedItem();
        boolean modeRatio = "Redimensionnement proportionnel".equals(mode);

        if (!modeRatio) {
            // En mode dimensions, afficher en pieds/pouces
            txtPieceLargeurFt.setText(String.valueOf(ConvertisseurImperial.inchesToFeet(p.getLargeur())));
            txtPieceLargeurIn.setText(String.format("%.1f",ConvertisseurImperial.inchesRemainder(p.getLargeur())));
            txtPieceLongueurFt.setText(String.valueOf(ConvertisseurImperial.inchesToFeet(p.getLongueur())));
            txtPieceLongueurIn.setText(String.format("%.1f",ConvertisseurImperial.inchesRemainder(p.getLongueur())));
        }
    }

    /**
     * Met à jour l'interface selon le mode de redimensionnement sélectionné.
     */
    private void mettreAJourInterfacePiece() {
        if (cbModeRedimensionnement == null) return;

        // S'assurer que majUIEnCours est true pour éviter les déclenchements automatiques
        boolean wasUpdating = majUIEnCours;
        majUIEnCours = true;

        try {
            String mode = (String) cbModeRedimensionnement.getSelectedItem();
            boolean modeRatio = "Redimensionnement proportionnel".equals(mode);

            // Mettre à jour les labels
            if (lblPieceLargeur != null && lblPieceLongueur != null) {
                if (modeRatio) {
                    lblPieceLargeur.setText(" X :");
                    lblPieceLongueur.setText("Y :");
                } else {
                    lblPieceLargeur.setText("Largeur :");
                    lblPieceLongueur.setText("Longueur :");
                }
            }

            // Mettre à jour les tooltips et basculer entre champs pieds/pouces/Spinner via visibilité
            if (txtPieceLargeurFt != null && txtPieceLargeurIn != null &&
                txtPieceLongueurFt != null && txtPieceLongueurIn != null &&
                spPieceLargeurRatio != null && spPieceLongueurRatio != null) {
                if (modeRatio) {
                    // Mode ratio: afficher spinners, cacher champs pieds/pouces et leurs labels
                    txtPieceLargeurFt.setVisible(false);
                    txtPieceLargeurIn.setVisible(false);
                    txtPieceLongueurFt.setVisible(false);
                    txtPieceLongueurIn.setVisible(false);
                    if (lblLargeurFt != null) lblLargeurFt.setVisible(false);
                    if (lblLargeurIn != null) lblLargeurIn.setVisible(false);
                    if (lblLongueurFt != null) lblLongueurFt.setVisible(false);
                    if (lblLongueurIn != null) lblLongueurIn.setVisible(false);
                    spPieceLargeurRatio.setVisible(true);
                    spPieceLongueurRatio.setVisible(true);

                    spPieceLargeurRatio.setToolTipText("Facteur de multiplication pour X (ex: 2.0 pour doubler)");
                    spPieceLongueurRatio.setToolTipText("Facteur de multiplication pour Y (ex: 1.5 pour multiplier par 1.5)");
                } else {
                    // Mode dimensions: afficher champs pieds/pouces et leurs labels, cacher spinners
                    txtPieceLargeurFt.setVisible(true);
                    txtPieceLargeurIn.setVisible(true);
                    txtPieceLongueurFt.setVisible(true);
                    txtPieceLongueurIn.setVisible(true);
                    if (lblLargeurFt != null) lblLargeurFt.setVisible(true);
                    if (lblLargeurIn != null) lblLargeurIn.setVisible(true);
                    if (lblLongueurFt != null) lblLongueurFt.setVisible(true);
                    if (lblLongueurIn != null) lblLongueurIn.setVisible(true);
                    spPieceLargeurRatio.setVisible(false);
                    spPieceLongueurRatio.setVisible(false);
                }
            }

            // Mettre à jour les valeurs affichées selon le mode
            if (selectionCourante instanceof IVuePiece p) {
                if (modeRatio) {
                    // En mode ratio, TOUJOURS afficher 1.0 par défaut dans les spinners
                    // Les valeurs de dimensions absolues ne sont pas des facteurs valides
                    if (spPieceLargeurRatio != null) spPieceLargeurRatio.setValue(1.0);
                    if (spPieceLongueurRatio != null) spPieceLongueurRatio.setValue(1.0);
                } else {
                    // En mode dimensions, afficher les dimensions actuelles en pieds/pouces
                    txtPieceLargeurFt.setText(String.valueOf(ConvertisseurImperial.inchesToFeet(p.getLargeur())));
                    txtPieceLargeurIn.setText(String.format("%.1f",ConvertisseurImperial.inchesRemainder(p.getLargeur())));
                    txtPieceLongueurFt.setText(String.valueOf(ConvertisseurImperial.inchesToFeet(p.getLongueur())));
                    txtPieceLongueurIn.setText(String.format("%.1f",ConvertisseurImperial.inchesRemainder(p.getLongueur())));
                }
            }
        } finally {
            majUIEnCours = wasUpdating;
        }

        revalidate();
        repaint();
    }

    private void appliquerModifsPiece() {
        // Ne pas appliquer si on est en train de mettre à jour l'UI
        if (majUIEnCours) {
            return;
        }

        try {
            String mode = cbModeRedimensionnement != null ?
                (String) cbModeRedimensionnement.getSelectedItem() : "Dimensions absolues";
            boolean modeRatio = "Redimensionnement proportionnel".equals(mode);

            // Obtenir les dimensions actuelles de la pièce
            IVuePiece pieceActuelle = controleur.getPiece();
            if (pieceActuelle == null) {
                // Ne devrait jamais arriver car il y a toujours une pièce
                return;
            }

            double largeurActuelle = pieceActuelle.getLargeur();  // Y (vertical)
            double longueurActuelle = pieceActuelle.getLongueur(); // X (horizontal)

            double largeurPouces, longueurPouces;

            if (modeRatio) {
                // Mode proportionnel : multiplier les dimensions actuelles par les facteurs
                double facteurX = ((Number) spPieceLargeurRatio.getValue()).doubleValue();
                double facteurY = ((Number) spPieceLongueurRatio.getValue()).doubleValue();

                if (facteurX <= 0 || facteurY <= 0) {
                    JOptionPane.showMessageDialog(this,
                            "Les facteurs doivent être positifs.",
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // Calculer les nouvelles dimensions en multipliant
                // facteurX = facteur pour X (horizontal = longueur)
                // facteurY = facteur pour Y (vertical = largeur)
                longueurPouces = longueurActuelle * facteurX;  // X * facteurX
                largeurPouces = largeurActuelle * facteurY;    // Y * facteurY

            } else {
                // Mode dimensions absolues - lire depuis les champs pieds/pouces
                int ftLargeur = Integer.parseInt(txtPieceLargeurFt.getText().trim().replace(',', '.'));
                double inLargeur = Double.parseDouble(txtPieceLargeurIn.getText().trim().replace(',', '.'));
                int ftLongueur = Integer.parseInt(txtPieceLongueurFt.getText().trim().replace(',', '.'));
                double inLongueur = Double.parseDouble(txtPieceLongueurIn.getText().trim().replace(',', '.'));

                largeurPouces = ConvertisseurImperial.feetInchesToInches(ftLargeur, inLargeur);
                longueurPouces = ConvertisseurImperial.feetInchesToInches(ftLongueur, inLongueur);

                if (largeurPouces <= 0 || longueurPouces <= 0) {
                    JOptionPane.showMessageDialog(this,
                            "Les dimensions doivent être positives.",
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }

            // Utiliser EXACTEMENT la même logique pour les deux modes
            if (editorPanel != null) {
                // setPieceDimensionsPouces gère maintenant les pièces irrégulières et undo/redo
                editorPanel.setPieceDimensionsPouces(largeurPouces, longueurPouces);
            } else {
                // Vérifier si c'est une pièce irrégulière
                org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
                if (forme == org.example.domain.models.piece.FormePiece.IRREGULIERE) {
                    // Pour une pièce irrégulière, sauvegarder les anciens sommets
                    java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
                    if (sommets != null && !sommets.isEmpty()) {
                        java.util.List<org.example.domain.models.piece.Point> anciensSommets = new ArrayList<>();
                        for (org.example.domain.models.piece.Point p : sommets) {
                            anciensSommets.add(new org.example.domain.models.piece.Point(p));
                        }
                        
                        double minX = sommets.get(0).getX();
                        double maxX = sommets.get(0).getX();
                        double minY = sommets.get(0).getY();
                        double maxY = sommets.get(0).getY();
                        for (org.example.domain.models.piece.Point p : sommets) {
                            minX = Math.min(minX, p.getX());
                            maxX = Math.max(maxX, p.getX());
                            minY = Math.min(minY, p.getY());
                            maxY = Math.max(maxY, p.getY());
                        }
                        double largeurActuelleBB = maxX - minX;  // Dimension X (horizontale)
                        double longueurActuelleBB = maxY - minY; // Dimension Y (verticale)
                        if (largeurActuelleBB > 0 && longueurActuelleBB > 0) {
                            // largeurPouces = Y (vertical), longueurPouces = X (horizontal)
                            double facteurX = longueurPouces / largeurActuelleBB;  // X / X
                            double facteurY = largeurPouces / longueurActuelleBB;  // Y / Y
                            controleur.redimensionnerPieceProportionnellement(facteurX, facteurY);
                            
                            // Obtenir les nouveaux sommets et enregistrer la commande undo/redo
                            java.util.List<org.example.domain.models.piece.Point> nouveauxSommets = controleur.getSommetsPiece();
                            if (gestionnaireAnnulation != null && nouveauxSommets != null && !nouveauxSommets.isEmpty()) {
                                CommandeRedimensionnerPiece cmd = new CommandeRedimensionnerPiece(
                                        controleur,
                                        anciensSommets,
                                        nouveauxSommets
                                );
                                gestionnaireAnnulation.enregistrer(cmd);
                            }
                        }
                    }
                } else {
                    // Pièce rectangulaire : sauvegarder les anciennes dimensions
                    double ancienneLongueur = longueurActuelle;
                    double ancienneLargeur = largeurActuelle;
                    
                    controleur.definirPiece(longueurPouces, largeurPouces);
                    
                    // Enregistrer la commande undo/redo
                    if (gestionnaireAnnulation != null && (ancienneLongueur != longueurPouces || ancienneLargeur != largeurPouces)) {
                        CommandeRedimensionnerPiece cmd = new CommandeRedimensionnerPiece(
                                controleur,
                                ancienneLongueur, ancienneLargeur,
                                longueurPouces, largeurPouces
                        );
                        gestionnaireAnnulation.enregistrer(cmd);
                    }
                }
            }

            IVuePiece nouvelleVue = controleur.getPiece();

            // Mettre à jour les valeurs affichées après modification
            if (nouvelleVue != null) {
                mettreAJourValeursPiece();
            }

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
            posLabel.setText(formaterPosition(xAbs, yAbs));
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
        return value;
    }

    private double fromPouces(double pouces, String unit) {
        if ("Pouces".equals(unit)) return pouces;
        if ("Pieds".equals(unit))  return pouces / 12.0;
        return pouces;
    }

    /**
     * Formate une position en pouces selon l'unité sélectionnée dans OptionsApplication (pour affichage uniquement).
     */
    private String formaterPosition(double xPouces, double yPouces) {
        OptionsApplication.UniteImperiale unite = OptionsApplication.getUniteCourante();

        if (unite == OptionsApplication.UniteImperiale.PIEDS_POUCES) {
            // Format impérial avec fractions : X' Y'' Z/W
            String xFormate = ConvertisseurImperial.formaterPiedsPouces(xPouces);
            String yFormate = ConvertisseurImperial.formaterPiedsPouces(yPouces);
            return String.format("Position : x=%s, y=%s", xFormate, yFormate);
        } else {
            double xConverti = OptionsApplication.convertirDepuisPouces(xPouces, unite);
            double yConverti = OptionsApplication.convertirDepuisPouces(yPouces, unite);
            String symbole = unite == POUCES ? "\"" : "ft";
            return String.format("Position : x=%.1f %s, y=%.1f %s", xConverti, symbole, yConverti, symbole);
        }
    }

    /**
     * Formate des dimensions en pouces selon l'unité sélectionnée dans OptionsApplication (pour affichage uniquement).
     */
    private String formaterDimensions(double largeurPouces, double longueurPouces) {
        OptionsApplication.UniteImperiale unite = OptionsApplication.getUniteCourante();

        if (unite == OptionsApplication.UniteImperiale.PIEDS_POUCES) {
            // Format impérial avec fractions : X' Y'' Z/W
            String largeurFormate = ConvertisseurImperial.formaterPiedsPouces(largeurPouces);
            String longueurFormate = ConvertisseurImperial.formaterPiedsPouces(longueurPouces);
            return String.format("Dimensions : %s x %s", largeurFormate, longueurFormate);
        } else {
            double largeurConverti = OptionsApplication.convertirDepuisPouces(largeurPouces, unite);
            double longueurConverti = OptionsApplication.convertirDepuisPouces(longueurPouces, unite);
            String symbole = unite == POUCES ? "\"" : "ft";
            return String.format("Dimensions : %.1f %s x %.1f %s", largeurConverti, symbole, longueurConverti, symbole);
        }
    }

}
