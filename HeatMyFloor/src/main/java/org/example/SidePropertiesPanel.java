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

public class SidePropertiesPanel extends JPanel implements SelectionListener {

    private final SelectionService selectionService;
    private final ControleurHeatMyFloor controleur;

    private final GestionnaireAnnulation gestionnaireAnnulation;

    private final EditorPanel editorPanel;

    // Labels d’info
    private JLabel titreSelectionLabel;
    private JLabel typeLabel;
    private JLabel posLabel;
    private JLabel dimLabel;

    // Champs d'édition pour meuble
    private JTextField txtMeubleX;
    private JTextField txtMeubleY;
    private JTextField txtMeubleLargeur;
    private JTextField txtMeubleLongueur;
    private JButton btnAppliquerMeuble;
    private JButton btnSupprimerMeuble;

    // Champs d'édition pour pièce
    private JTextField txtPieceLargeur;
    private JTextField txtPieceLongueur;
    private JButton btnAppliquerPiece;

    // Champs d'édition pour drain
    private JTextField txtDrainX;
    private JTextField txtDrainY;
    private JButton btnAppliquerDrain;
    private JButton btnSupprimerDrain;

    // Pour savoir quoi modifier quand on clique sur Appliquer
    private Object selectionCourante;
    
    // Indices préservés pour les opérations (meuble, drain)
    private int indexMeublePreserve = -1;
    private int indexMeubleDrain = -1;  // index du meuble pour le drain
    private int indexDrainPreserve = -1; // index du drain dans le meuble

    // Panels qu'on va cacher/montrer
    private JPanel panelMeuble;
    private JPanel panelPiece;
    private JPanel panelDrain;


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

        // Bande à droite
        setBackground(new Color(191, 217, 227)); // #BFD9E3
        setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(160, 180, 190)));
        setPreferredSize(new Dimension(260, 0));

        JPanel contenu = new JPanel();
        contenu.setOpaque(false);
        contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
        contenu.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // -------- Résumé sélection ----------
        titreSelectionLabel = new JLabel("Sélection : aucune");
        titreSelectionLabel.setFont(new Font("Arial", Font.BOLD, 16));

        typeLabel = new JLabel("Type : -");
        posLabel  = new JLabel("Position : -");
        dimLabel  = new JLabel("Dimensions : -");

        // Centrer horizontalement le texte des labels
        titreSelectionLabel.setHorizontalAlignment(SwingConstants.CENTER);
        typeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        posLabel.setHorizontalAlignment(SwingConstants.CENTER);
        dimLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // Dire à BoxLayout de les centrer dans l'axe X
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

        // ========= PANEL MEUBLE =========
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

        txtMeubleX = new JTextField(8);
        txtMeubleX.setHorizontalAlignment(JTextField.CENTER);

        txtMeubleY = new JTextField(8);
        txtMeubleY.setHorizontalAlignment(JTextField.CENTER);

        txtMeubleLargeur = new JTextField(8);
        txtMeubleLargeur.setHorizontalAlignment(JTextField.CENTER);

        txtMeubleLongueur = new JTextField(8);
        txtMeubleLongueur.setHorizontalAlignment(JTextField.CENTER);

        // X
        c.gridx = 0; c.gridy = row;
        panelMeuble.add(new JLabel("X (\") :"), c);
        c.gridx = 1;
        panelMeuble.add(txtMeubleX, c);
        row++;

        // Y
        c.gridx = 0; c.gridy = row;
        panelMeuble.add(new JLabel("Y (\") :"), c);
        c.gridx = 1;
        panelMeuble.add(txtMeubleY, c);
        row++;

        // Largeur
        c.gridx = 0; c.gridy = row;
        panelMeuble.add(new JLabel("Largeur (\") :"), c);
        c.gridx = 1;
        panelMeuble.add(txtMeubleLargeur, c);
        row++;

        // Longueur
        c.gridx = 0; c.gridy = row;
        panelMeuble.add(new JLabel("Longueur (\") :"), c);
        c.gridx = 1;
        panelMeuble.add(txtMeubleLongueur, c);
        row++;

        // Bouton Appliquer meuble
        btnAppliquerMeuble = new JButton("Appliquer au meuble");
        btnAppliquerMeuble.addActionListener(e -> appliquerModifsMeuble());
        c.gridx = 0; c.gridy = row; c.gridwidth = 2;
        panelMeuble.add(btnAppliquerMeuble, c);
        row++;

        btnSupprimerMeuble = new JButton("Supprimer le meuble");
        btnSupprimerMeuble.addActionListener(e -> supprimerMeubleSelectionne());
        c.gridx = 0; c.gridy = row; c.gridwidth = 2;
        panelMeuble.add(btnSupprimerMeuble, c);

        // ========= PANEL PIÈCE =========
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

        txtDrainX = new JTextField(8);
        txtDrainX.setHorizontalAlignment(JTextField.CENTER);

        txtDrainY = new JTextField(8);
        txtDrainY.setHorizontalAlignment(JTextField.CENTER);

        // X
        cd.gridx = 0; cd.gridy = rowD;
        panelDrain.add(new JLabel("X (\") :"), cd);
        cd.gridx = 1;
        panelDrain.add(txtDrainX, cd);
        rowD++;

        // Y
        cd.gridx = 0; cd.gridy = rowD;
        panelDrain.add(new JLabel("Y (\") :"), cd);
        cd.gridx = 1;
        panelDrain.add(txtDrainY, cd);
        rowD++;

        // Bouton Appliquer drain
        btnAppliquerDrain = new JButton("Appliquer au drain");
        btnAppliquerDrain.addActionListener(e -> appliquerModifsDrain());
        cd.gridx = 0; cd.gridy = rowD; cd.gridwidth = 2;
        panelDrain.add(btnAppliquerDrain, cd);
        rowD++;

        // Bouton Supprimer drain
        btnSupprimerDrain = new JButton("Supprimer le drain");
        btnSupprimerDrain.addActionListener(e -> supprimerDrainSelectionne());
        cd.gridx = 0; cd.gridy = rowD; cd.gridwidth = 2;
        panelDrain.add(btnSupprimerDrain, cd);

        // Par défaut : tout caché
        panelMeuble.setVisible(false);
        panelPiece.setVisible(false);
        panelDrain.setVisible(false);

        // Assemblage
        contenu.add(panelMeuble);
        contenu.add(Box.createVerticalStrut(15));
        contenu.add(panelPiece);
        contenu.add(Box.createVerticalStrut(15));
        contenu.add(panelDrain);

        add(new JScrollPane(
                        contenu,
                        JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                        JScrollPane.HORIZONTAL_SCROLLBAR_NEVER),
                BorderLayout.CENTER);
    }

    @Override
    public void onSelectionChanged(Object nouvelleSelection) {

        this.selectionCourante = nouvelleSelection;

        if (panelMeuble != null) panelMeuble.setVisible(false);
        if (panelPiece != null) panelPiece.setVisible(false);
        if (panelDrain != null) panelDrain.setVisible(false);
        
        if (nouvelleSelection == null || !(nouvelleSelection instanceof IVueMeuble)) {
            indexMeublePreserve = -1;
        }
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

            // Remplir les champs
            txtMeubleX.setText(String.format("%.2f", m.getX()));
            txtMeubleY.setText(String.format("%.2f", m.getY()));
            txtMeubleLargeur.setText(String.format("%.2f", m.getLargeur()));
            txtMeubleLongueur.setText(String.format("%.2f", m.getLongueur()));

            indexMeublePreserve = (selectionService != null)
                    ? selectionService.getIndexDansModele()
                    : -1;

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

                        // Remplir les champs
                        txtDrainX.setText(String.format("%.2f", d.getX()));
                        txtDrainY.setText(String.format("%.2f", d.getY()));

                        panelDrain.setVisible(true);

                        revalidate();
                        repaint();
                        return;
                    }
                } catch (Exception ex) {
                    // Erreur lors de la récupération du drain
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

//    private void appliquerModifsMeuble() {
//        if (!(selectionCourante instanceof IVueMeuble m)) {
//            JOptionPane.showMessageDialog(this,
//                    "Aucun meuble sélectionné.",
//                    "Modification meuble",
//                    JOptionPane.WARNING_MESSAGE);
//            return;
//        }
//
//        try {
//            double x = Double.parseDouble(txtMeubleX.getText().trim().replace(',', '.'));
//            double y = Double.parseDouble(txtMeubleY.getText().trim().replace(',', '.'));
//            double largeur = Double.parseDouble(txtMeubleLargeur.getText().trim().replace(',', '.'));
//            double longueur = Double.parseDouble(txtMeubleLongueur.getText().trim().replace(',', '.'));
//
//            if (largeur <= 0 || longueur <= 0) {
//                JOptionPane.showMessageDialog(this,
//                        "Les dimensions doivent être positives.",
//                        "Erreur",
//                        JOptionPane.ERROR_MESSAGE);
//                return;
//            }
//
//            // Trouver l'index du meuble dans le contrôleur
//            java.util.List<IVueMeuble> meubles = controleur.listerMeubles();
//            int index = -1;
//            for (int i = 0; i < meubles.size(); i++) {
//                if (meubles.get(i) == m) { // on compare la référence
//                    index = i;
//                    break;
//                }
//            }
//
//            if (index < 0) {
//                JOptionPane.showMessageDialog(this,
//                        "Impossible de retrouver ce meuble dans le modèle.",
//                        "Erreur",
//                        JOptionPane.ERROR_MESSAGE);
//                return;
//            }
//
//            // Appliquer les modifications
//            controleur.deplacerMeuble(index, x, y);
//            controleur.redimensionnerMeuble(index, largeur, longueur);
//
//            // Rafraîchir l'affichage de la sélection
//            selectionService.setSelectionCourante(controleur.obtenirVueMeuble(index));
//
//            if (editorPanel != null) {
//                editorPanel.repaint();
//            }
//
//        } catch (NumberFormatException ex) {
//            JOptionPane.showMessageDialog(this,
//                    "Valeurs invalide(s). Utilisez des nombres (ex: 12.5).",
//                    "Erreur de saisie",
//                    JOptionPane.ERROR_MESSAGE);
//        }
//    }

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
            double x = Double.parseDouble(txtMeubleX.getText().trim().replace(',', '.'));
            double y = Double.parseDouble(txtMeubleY.getText().trim().replace(',', '.'));
            double largeur = Double.parseDouble(txtMeubleLargeur.getText().trim().replace(',', '.'));
            double longueur = Double.parseDouble(txtMeubleLongueur.getText().trim().replace(',', '.'));

            if (largeur <= 0 || longueur <= 0) {
                JOptionPane.showMessageDialog(this,
                        "Les dimensions doivent être positives.",
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Anciennes valeurs AVANT modif (pour Undo)
            double oldX        = m.getX();
            double oldY        = m.getY();
            double oldLargeur  = m.getLargeur();
            double oldLongueur = m.getLongueur();

//            // Trouver l'index du meuble dans le contrôleur
//            java.util.List<IVueMeuble> meubles = controleur.listerMeubles();
//            int index = -1;
//            for (int i = 0; i < meubles.size(); i++) {
//                if (meubles.get(i) == m) { // comparaison par référence
//                    index = i;
//                    break;
//                }
//            }

            if (index < 0) {
                JOptionPane.showMessageDialog(this,
                        "Impossible de retrouver ce meuble dans le modèle.",
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Appliquer la nouvelle position + taille
            controleur.deplacerMeuble(index, x, y);
            controleur.redimensionnerMeuble(index, largeur, longueur);

            // Enregistrer les commandes pour Undo/Redo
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

            // Rafraîchir la sélection (la vue peut avoir été recalculée)
            IVueMeuble vueMaj = controleur.obtenirVueMeuble(index);
            if (selectionService != null) {
                selectionService.setSelectionCourante(vueMaj);
            } else {
                onSelectionChanged(vueMaj);
            }

            // Redessiner l'éditeur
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


//    private void appliquerModifsPiece() {
//        if (!(selectionCourante instanceof IVuePiece p)) {
//            JOptionPane.showMessageDialog(this,
//                    "Aucune pièce sélectionnée.",
//                    "Modification pièce",
//                    JOptionPane.WARNING_MESSAGE);
//            return;
//        }
//
//        try {
//            double largeur = Double.parseDouble(txtPieceLargeur.getText().trim());
//            double longueur = Double.parseDouble(txtPieceLongueur.getText().trim());
//
//            if (largeur <= 0 || longueur <= 0) {
//                JOptionPane.showMessageDialog(this,
//                        "Les dimensions doivent être positives.",
//                        "Erreur",
//                        JOptionPane.ERROR_MESSAGE);
//                return;
//            }
//
//            // ⚠ Attention : ton contrôleur prend (longueur, largeur)
//            controleur.definirPiece(longueur, largeur);
//
//            // On récupère la vue mise à jour
//            IVuePiece nouvelleVue = controleur.getPiece();
//            selectionService.setSelectionCourante(nouvelleVue);
//
//        } catch (NumberFormatException ex) {
//            JOptionPane.showMessageDialog(this,
//                    "Valeurs invalide(s). Utilisez des nombres (ex: 120.0).",
//                    "Erreur de saisie",
//                    JOptionPane.ERROR_MESSAGE);
//        }
//    }

    private void appliquerModifsPiece() {
        if (!(selectionCourante instanceof IVuePiece)) {
            JOptionPane.showMessageDialog(this,
                    "Aucune pièce sélectionnée.",
                    "Modification pièce",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            // 2. Lire les valeurs saisies
            double largeur = Double.parseDouble(
                    txtPieceLargeur.getText().trim().replace(',', '.'));
            double longueur = Double.parseDouble(
                    txtPieceLongueur.getText().trim().replace(',', '.'));

            // 3. Validation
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
                // fallback si jamais editorPanel est null
                controleur.definirPiece(longueur, largeur); // attention à l'ordre !
            }

            // 5. Rafraîchir la vue de la pièce et le panneau
            IVuePiece nouvelleVue = controleur.getPiece();
            if (selectionService != null) {
                selectionService.setSelectionCourante(nouvelleVue);
            } else {
                // si pas de SelectionService, on peut appeler directement onSelectionChanged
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

        int index = indexMeublePreserve;
        if (index < 0 && selectionService != null) {
            index = selectionService.getIndexDansModele();
        }
        
        if (index < 0 && controleur != null) {
            java.util.List<IVueMeuble> meubles = controleur.listerMeubles();
            for (int i = 0; i < meubles.size(); i++) {
                IVueMeuble meuble = meubles.get(i);
                if (meuble.getType().equals(m.getType())
                        && Math.abs(meuble.getX() - m.getX()) < 0.1
                        && Math.abs(meuble.getY() - m.getY()) < 0.1
                        && Math.abs(meuble.getLargeur() - m.getLargeur()) < 0.1
                        && Math.abs(meuble.getLongueur() - m.getLongueur()) < 0.1) {
                    index = i;
                    break;
                }
            }
        }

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
            double x = Double.parseDouble(txtDrainX.getText().trim().replace(',', '.'));
            double y = Double.parseDouble(txtDrainY.getText().trim().replace(',', '.'));

            if (controleur != null) {
                IVueMeuble m = controleur.obtenirVueMeuble(indexMeuble);
                double meubleX = m.getX();
                double meubleY = m.getY();
                double meubleLargeur = m.getLargeur();
                double meubleLongueur = m.getLongueur();
                if (x < meubleX || x > meubleX + meubleLargeur || 
                    y < meubleY || y > meubleY + meubleLongueur) {
                    JOptionPane.showMessageDialog(this,
                            "Le drain doit rester dans les limites du meuble.",
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // Récupérer l'ancienne position pour Undo (si nécessaire)
                java.util.List<org.example.domain.models.meubles.Drain> drains = m.getDrains();
                double oldX = 0, oldY = 0;
                if (indexDrain < drains.size()) {
                    org.example.domain.models.meubles.Drain oldDrain = drains.get(indexDrain);
                    oldX = oldDrain.getX();
                    oldY = oldDrain.getY();
                }

                // Appliquer le déplacement
                controleur.deplacerDrainMeuble(indexMeuble, indexDrain, x, y);

                // Rafraîchir la sélection
                ControleurHeatMyFloor.ResultatRechercheDrain nouveauResultat =
                        new ControleurHeatMyFloor.ResultatRechercheDrain(indexMeuble, indexDrain);
                if (selectionService != null) {
                    selectionService.setSelectionCourante(nouveauResultat);
                } else {
                    onSelectionChanged(nouveauResultat);
                }

                // Redessiner l'éditeur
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

    private void supprimerDrainSelectionne() {
        if (!(selectionCourante instanceof ControleurHeatMyFloor.ResultatRechercheDrain)) {
            JOptionPane.showMessageDialog(this,
                    "Aucun drain sélectionné.",
                    "Suppression drain",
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
            // Demander confirmation
            int reponse = JOptionPane.showConfirmDialog(
                    this,
                    "Supprimer ce drain ?",
                    "Confirmation",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE
            );

            if (reponse != JOptionPane.YES_OPTION) {
                return;
            }

            if (controleur != null) {
                controleur.supprimerDrainMeuble(indexMeuble, indexDrain);

                selectionCourante = null;
                if (selectionService != null) {
                    selectionService.clearSelection();
                } else {
                    onSelectionChanged(null);
                }

                // Redessiner l'éditeur
                if (editorPanel != null) {
                    editorPanel.repaint();
                }
            }

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Erreur lors de la suppression du drain : " + ex.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

}
