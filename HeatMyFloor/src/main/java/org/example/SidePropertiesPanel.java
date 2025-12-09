package org.example;

import org.example.domain.controleur.ControleurHeatMyFloor;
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
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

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
    private int indexDrainPreserve = -1;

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

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(new Color(191, 217, 227));
        setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(160, 180, 190)));
        setPreferredSize(new Dimension(260, 0));

        JPanel contenu = new JPanel();
        contenu.setOpaque(false);
        contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
        contenu.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        titreSelectionLabel = new JLabel("Sélection : aucune");
        titreSelectionLabel.setFont(new Font("Arial", Font.BOLD, 16));
        typeLabel = new JLabel("Type : -");
        posLabel  = new JLabel("Position : -");
        dimLabel  = new JLabel("Dimensions : -");

        titreSelectionLabel.setHorizontalAlignment(SwingConstants.CENTER);
        typeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        posLabel.setHorizontalAlignment(SwingConstants.CENTER);
        dimLabel.setHorizontalAlignment(SwingConstants.CENTER);

        titreSelectionLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        typeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        posLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        dimLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        contenu.add(titreSelectionLabel);
        contenu.add(Box.createVerticalStrut(10));
        contenu.add(typeLabel);
        contenu.add(Box.createVerticalStrut(5));
        contenu.add(posLabel);
        contenu.add(Box.createVerticalStrut(5));
        contenu.add(dimLabel);
        contenu.add(Box.createVerticalStrut(20));

        panelMeuble = new JPanel();
        panelMeuble.setOpaque(false);
        panelMeuble.setLayout(new GridBagLayout());
        panelMeuble.setBorder(BorderFactory.createTitledBorder("Meuble sélectionné"));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 2, 2, 2);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;

        int row = 0;

        spMeubleX = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10000.0, 0.1));
        JSpinner.DefaultEditor editorX = (JSpinner.DefaultEditor) spMeubleX.getEditor();
        editorX.getTextField().setHorizontalAlignment(JTextField.CENTER);

        spMeubleY = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10000.0, 0.1));
        JSpinner.DefaultEditor editorY = (JSpinner.DefaultEditor) spMeubleY.getEditor();
        editorY.getTextField().setHorizontalAlignment(JTextField.CENTER);

        txtMeubleLargeur = new JTextField(8);
        txtMeubleLargeur.setHorizontalAlignment(JTextField.CENTER);

        txtMeubleLongueur = new JTextField(8);
        txtMeubleLongueur.setHorizontalAlignment(JTextField.CENTER);

//        c.gridx = 0; c.gridy = row;
//        panelMeuble.add(new JLabel("X (\") :"), c);
//        c.gridx = 1;
//        panelMeuble.add(spMeubleX, c);
//        row++;
        c.gridx = 0; c.gridy = row;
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

//        c.gridx = 0; c.gridy = row;
//        panelMeuble.add(new JLabel("Y (\") :"), c);
//        c.gridx = 1;
//        panelMeuble.add(spMeubleY, c);
//        row++;

        c.gridx = 0; c.gridy = row;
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

//        c.gridx = 0; c.gridy = row;
//        panelMeuble.add(new JLabel("Largeur (\") :"), c);
//        c.gridx = 1;
//        panelMeuble.add(txtMeubleLargeur, c);
//        row++;
        c.gridx = 0; c.gridy = row;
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

//        c.gridx = 0; c.gridy = row;
//        panelMeuble.add(new JLabel("Longueur (\") :"), c);
//        c.gridx = 1;
//        panelMeuble.add(txtMeubleLongueur, c);
//        row++;

        c.gridx = 0; c.gridy = row;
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


        btnAppliquerMeuble = new JButton("Appliquer au meuble");
        btnAppliquerMeuble.addActionListener(e -> appliquerModifsMeuble());
        c.gridx = 0; c.gridy = row; c.gridwidth = 2;
        panelMeuble.add(btnAppliquerMeuble, c);
        row++;

        btnSupprimerMeuble = new JButton("Supprimer le meuble");
        btnSupprimerMeuble.addActionListener(e -> supprimerMeubleSelectionne());
        c.gridx = 0; c.gridy = row; c.gridwidth = 2;
        panelMeuble.add(btnSupprimerMeuble, c);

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


        cp.gridx = 0; cp.gridy = rowP;
        panelPiece.add(new JLabel("Largeur (\") :"), cp);
        cp.gridx = 1;
        panelPiece.add(txtPieceLargeur, cp);
        rowP++;

        cp.gridx = 0; cp.gridy = rowP;
        panelPiece.add(new JLabel("Longueur (\") :"), cp);
        cp.gridx = 1;
        panelPiece.add(txtPieceLongueur, cp);
        rowP++;

        btnAppliquerPiece = new JButton("Appliquer à la pièce");
        btnAppliquerPiece.addActionListener(e -> appliquerModifsPiece());
        cp.gridx = 0; cp.gridy = rowP; cp.gridwidth = 2;
        panelPiece.add(btnAppliquerPiece, cp);

        // ========= PANEL DRAIN =========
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

        spDrainX = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 1000.0, 0.1));
        JSpinner.DefaultEditor editorDrainX = (JSpinner.DefaultEditor) spDrainX.getEditor();
        editorDrainX.getTextField().setHorizontalAlignment(JTextField.CENTER);
        editorDrainX.getTextField().setToolTipText("Coordonnée X relative au coin supérieur gauche du meuble");
        spDrainX.addChangeListener(e -> appliquerModifsDrain());

        spDrainY = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 1000.0, 0.1));
        JSpinner.DefaultEditor editorDrainY = (JSpinner.DefaultEditor) spDrainY.getEditor();
        editorDrainY.getTextField().setHorizontalAlignment(JTextField.CENTER);
        editorDrainY.getTextField().setToolTipText("Coordonnée Y relative au coin supérieur gauche du meuble");
        spDrainY.addChangeListener(e -> appliquerModifsDrain());

        spDrainDiametre = new JSpinner(new SpinnerNumberModel(3.0, 0.5, 100.0, 0.1));
        JSpinner.DefaultEditor editorDrainD = (JSpinner.DefaultEditor) spDrainDiametre.getEditor();
        editorDrainD.getTextField().setHorizontalAlignment(JTextField.CENTER);
        editorDrainD.getTextField().setToolTipText("Diamètre du drain (en pouces)");
        spDrainDiametre.addChangeListener(e -> appliquerModifsDrain());


        cd.gridx = 0; cd.gridy = rowD;
        JLabel labelDrainX = new JLabel("X (\") :");
        labelDrainX.setToolTipText("Coordonnée X relative au coin supérieur gauche du meuble");
        panelDrain.add(labelDrainX, cd);
        cd.gridx = 1;
        panelDrain.add(spDrainX, cd);
        rowD++;

        cd.gridx = 0; cd.gridy = rowD;
        JLabel labelDrainY = new JLabel("Y (\") :");
        labelDrainY.setToolTipText("Coordonnée Y relative au coin supérieur gauche du meuble");
        panelDrain.add(labelDrainY, cd);
        cd.gridx = 1;
        panelDrain.add(spDrainY, cd);
        rowD++;

        cd.gridx = 0; cd.gridy = rowD;
        JLabel labelDiam = new JLabel("Diamètre (\") :");
        labelDiam.setToolTipText("Diamètre du drain");
        panelDrain.add(labelDiam, cd);

        cd.gridx = 1;
        panelDrain.add(spDrainDiametre, cd);


        panelMeuble.setVisible(false);
        panelPiece.setVisible(false);
        panelDrain.setVisible(false);

        // Assemblage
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

    private double toPouces(double value, String unit) {
        if (unit == null) return value;
        switch (unit) {
            case "Pieds":
                return value * 12.0;
            case "cm":
                return cmVersPouces(value);
            case "Pouces":
            default:
                return value;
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

        this.selectionCourante = nouvelleSelection;

        if (panelMeuble != null) panelMeuble.setVisible(false);
        if (panelPiece != null) panelPiece.setVisible(false);
        if (panelDrain != null) panelDrain.setVisible(false);
        if (panelPoint != null) panelPoint.setVisible(false);
        
        if (nouvelleSelection == null || !(nouvelleSelection instanceof ControleurHeatMyFloor.ResultatRechercheDrain)) {
            indexMeubleDrain = -1;
            indexDrainPreserve = -1;
        }

        if (nouvelleSelection == null) {
            titreSelectionLabel.setText("Sélection : aucune");
            typeLabel.setText("Type : -");
            posLabel.setText("Position : -");
            dimLabel.setText("Dimensions : -");

            revalidate();
            repaint();
            return;
        }

        // ====== Meuble ======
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

        // ====== Pièce ======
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

            panelPiece.setVisible(true);

            revalidate();
            repaint();
            return;
        }

        // ====== Drain ======
        if (nouvelleSelection instanceof ControleurHeatMyFloor.ResultatRechercheDrain resultatDrain) {
            indexMeubleDrain = resultatDrain.indexMeuble;
            indexDrainPreserve = resultatDrain.indexDrain;

            // Récupérer les infos du drain
            if (controleur != null) {
                try {
                    IVueMeuble m = controleur.obtenirVueMeuble(resultatDrain.indexMeuble);
                    java.util.List<org.example.domain.models.meubles.Drain> drains = m.getDrains();
                    if (resultatDrain.indexDrain < drains.size()) {
                        org.example.domain.models.meubles.Drain d = drains.get(resultatDrain.indexDrain);
                        
                        titreSelectionLabel.setText("Sélection : drain");
                        typeLabel.setText("Type : drain");
                        posLabel.setText(String.format(
                                "Position : x=%.1f\", y=%.1f\"",
                                d.getX(), d.getY()
                        ));
                        dimLabel.setText("Meuble parent : " + m.getType());

                        double meubleX = m.getX();
                        double meubleY = m.getY();
                        double meubleLargeur = m.getLargeur();
                        double meubleLongueur = m.getLongueur();
                        double xRelatif = d.getX() - meubleX;
                        double yRelatif = d.getY() - meubleY;
                        //double diametre = d.getDiametre();
                        double maxDiam = Math.min(meubleLargeur, meubleLongueur);

//                        // On met un modèle avec bornes
//                        spDrainDiametre.setModel(new SpinnerNumberModel(
//                                diametre,
//                                0.5,           // min
//                                maxDiam,       // max
//                                0.1            // pas
//                        ));

                        spDrainX.setModel(new SpinnerNumberModel(xRelatif, 0.0, meubleLargeur, 0.1));
                        spDrainY.setModel(new SpinnerNumberModel(yRelatif, 0.0, meubleLongueur, 0.1));

                        panelDrain.setVisible(true);

                        revalidate();
                        repaint();
                        return;
                    }
                } catch (Exception ex) {
                }
            }
        }

        // ====== Autres types (zones, fil, thermostat...) ======
        titreSelectionLabel.setText("Sélection : " + nouvelleSelection.getClass().getSimpleName());
        typeLabel.setText("Type : (non géré encore)");
        posLabel.setText("Position : -");
        dimLabel.setText("Dimensions : -");

        revalidate();
        repaint();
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

    private void appliquerModifsDrain() {
        if (!(selectionCourante instanceof ControleurHeatMyFloor.ResultatRechercheDrain)) {
            JOptionPane.showMessageDialog(this,
                    "Aucun drain sélectionné.",
                    "Modification drain",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int indexMeuble = indexMeubleDrain;
        int indexDrain = indexDrainPreserve;

        if (indexMeuble < 0 || indexDrain < 0) {
            JOptionPane.showMessageDialog(this,
                    "Impossible de retrouver ce drain dans le modèle.",
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            double xRelatif = ((Number) spDrainX.getValue()).doubleValue();
            double yRelatif = ((Number) spDrainY.getValue()).doubleValue();
            double diametre = ((Number) spDrainDiametre.getValue()).doubleValue();
            if (diametre <= 0) {
                JOptionPane.showMessageDialog(this,
                        "Le diamètre doit être positif.",
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }


            if (controleur != null) {
                IVueMeuble m = controleur.obtenirVueMeuble(indexMeuble);
                double meubleX = m.getX();
                double meubleY = m.getY();
                double meubleLargeur = m.getLargeur();
                double meubleLongueur = m.getLongueur();
                
                if (xRelatif < 0 || xRelatif > meubleLargeur || 
                    yRelatif < 0 || yRelatif > meubleLongueur) {
                    JOptionPane.showMessageDialog(this,
                            "Le drain doit rester dans les limites du meuble.",
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                double x = meubleX + xRelatif;
                double y = meubleY + yRelatif;

                // Le diamètre doit aussi rentrer dans le meuble
                double maxDiam = Math.min(meubleLargeur, meubleLongueur);
                if (diametre > maxDiam) {
                    JOptionPane.showMessageDialog(this,
                            "Le diamètre du drain est trop grand pour ce meuble.",
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }

                //controleur.changerDiametreDrainMeuble(indexMeuble, indexDrain, diametre);


                controleur.deplacerDrainMeuble(indexMeuble, indexDrain, x, y);

                ControleurHeatMyFloor.ResultatRechercheDrain nouveauResultat =
                        new ControleurHeatMyFloor.ResultatRechercheDrain(indexMeuble, indexDrain);
                if (selectionService != null) {
                    selectionService.setSelectionCourante(nouveauResultat);
                } else {
                    onSelectionChanged(nouveauResultat);
                }

                if (editorPanel != null) {
                    editorPanel.repaint();
                }
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Valeurs invalide(s). Utilisez des nombres (ex : 12.5).",
                    "Erreur de saisie",
                    JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Erreur lors de la modification du drain : " + ex.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
