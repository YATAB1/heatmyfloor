package org.example.GUI;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.meubles.Direction;
import org.example.domain.models.meubles.TypeMeuble;
import org.example.EditorPanel;
import org.example.domain.vue.IVuePiece;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;

import static org.example.domain.models.piece.ConvertisseurImperial.cmVersPouces;

/**
 * Panneau dédié à l'ajout de meubles.
 * Sépare la logique d'ajout de meubles du ToolPanel pour éviter les conflits.
 */
public class MeubleAddPanel extends JPanel {
    private final EditorPanel editorPanel;
    
    // Widgets UI
    private JComboBox<TypeMeuble> cbTypeMeuble;

    // Position du meuble
    private JSpinner spPosX;
    private JComboBox<String> cbPosXUnit;
    private JSpinner spPosY;
    private JComboBox<String> cbPosYUnit;

    private JSpinner spLargeur;
    private JComboBox<String> cbLargeurUnit;

    private JSpinner spLongueur;
    private JComboBox<String> cbLongueurUnit;

    private JButton btAjouter;

    public MeubleAddPanel(EditorPanel editorPanel) {
        this.editorPanel = editorPanel;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setBackground(Color.WHITE);
        setBorder(createTitledBorder("Ajouter un meuble"));
        // Largeur maximale = largeur ToolPanel (350) - marges (20) = 330
        setMaximumSize(new Dimension(330, Integer.MAX_VALUE));

        buildUI();
    }

    private void buildUI() {
        // Type de meuble
        JPanel typeRow = createRowWithLabel("Type");
        cbTypeMeuble = new JComboBox<>(TypeMeuble.values());
        cbTypeMeuble.setAlignmentX(Component.LEFT_ALIGNMENT);
        cbTypeMeuble.setPreferredSize(new Dimension(200, 28));
        cbTypeMeuble.setMaximumSize(new Dimension(310, 28));
        cbTypeMeuble.addActionListener(e -> chargerDimensionsParDefaut());
        typeRow.add(cbTypeMeuble, BorderLayout.EAST);
        add(typeRow);
        add(Box.createVerticalStrut(6));

        // ====== Position X ======
//        JPanel xRow = createRowWithLabel("X (\")");
//        spX = createSpinner(0.0, -5000.0, 5000.0, 0.5);
//        xRow.add(spX, BorderLayout.EAST);
//        add(xRow);
//        add(Box.createVerticalStrut(4));
        JPanel posXRow = createRowWithLabel("X (\")");
        spPosX = createSpinner(0.0, 0.0, 5000.0, 0.5);
        cbPosXUnit = createUnitCombo();
        posXRow.add(createPair(spPosX, cbPosXUnit), BorderLayout.EAST);
        add(posXRow);
        add(Box.createVerticalStrut(4));
        // ====== Position Y ======
//        JPanel yRow = createRowWithLabel("Y (\")");
//        spY = createSpinner(0.0, -5000.0, 5000.0, 0.5);
//        yRow.add(spY, BorderLayout.EAST);
//        add(yRow);
//        add(Box.createVerticalStrut(6));
        JPanel posYRow = createRowWithLabel("Y (\")");
        spPosY = createSpinner(0.0, 0.0, 5000.0, 0.5);
        cbPosYUnit = createUnitCombo();
        posYRow.add(createPair(spPosY, cbPosYUnit), BorderLayout.EAST);
        add(posYRow);
        add(Box.createVerticalStrut(6));

        // Largeur + unité
        JPanel largeurRow = createRowWithLabel("Largeur");
        spLargeur = createSpinner(24.0, 1.0, 5000.0, 0.5);
        cbLargeurUnit = createUnitCombo();
        largeurRow.add(createPair(spLargeur, cbLargeurUnit), BorderLayout.EAST);
        add(largeurRow);
        add(Box.createVerticalStrut(4));

        // Longueur + unité
        JPanel longueurRow = createRowWithLabel("Longueur");
        spLongueur = createSpinner(24.0, 1.0, 5000.0, 0.5);
        cbLongueurUnit = createUnitCombo();
        longueurRow.add(createPair(spLongueur, cbLongueurUnit), BorderLayout.EAST);
        add(longueurRow);
        add(Box.createVerticalStrut(6));

        // Bouton d'ajout
        btAjouter = createPrimaryButton("+ Ajouter meuble", this::ajouterMeuble);
        add(btAjouter);

        // Charger les dimensions par défaut pour le type sélectionné
        chargerDimensionsParDefaut();

        // unités par défaut : pouces
        cbPosXUnit.setSelectedIndex(0);
        cbPosYUnit.setSelectedIndex(0);

    }

//    private void chargerDimensionsParDefaut() {
//        TypeMeuble type = (TypeMeuble) cbTypeMeuble.getSelectedItem();
//        if (type != null) {
//            double[] dims = FormulaireAjoutMeuble.getDimensionsParDefaut(type);
//
//            double longueurPouces = dims[0];
//            double largeurPouces  = dims[1];
//
//            spLongueur.setValue(dims[0]);  // longueur en pouces
//            spLargeur.setValue(dims[1]);   // largeur en pouces
//            cbLongueurUnit.setSelectedIndex(0); // pouces
//            cbLargeurUnit.setSelectedIndex(0);  // pouces
//
//            // centrer automatiquement X/Y si on a une pièce
//            try {
//                ControleurHeatMyFloor controleur = editorPanel.getControleur();
//                if (controleur != null) {
//                    IVuePiece piece = controleur.getPiece();
//                    if (piece != null) {
//                        double xCentre = Math.max(0, (piece.getLongueur() - longueurPouces) / 2.0);
//                        double yCentre = Math.max(0, (piece.getLargeur()  - largeurPouces)  / 2.0);
//                        spX.setValue(xCentre);
//                        spY.setValue(yCentre);
//                    }
//                }
//            } catch (Exception ignored) {
//                // si on ne peut pas calculer, on garde X=0 / Y=0
//            }
//
//        }
//    }

    private void chargerDimensionsParDefaut() {
        TypeMeuble type = (TypeMeuble) cbTypeMeuble.getSelectedItem();
        if (type != null) {
            double[] dims = FormulaireAjoutMeuble.getDimensionsParDefaut(type);
            spLongueur.setValue(dims[0]);  // longueur en pouces
            spLargeur.setValue(dims[1]);   // largeur en pouces
            cbLongueurUnit.setSelectedIndex(0); // pouces
            cbLargeurUnit.setSelectedIndex(0);  // pouces
        }
    }

//    private void ajouterMeuble() {
//        try {
//            TypeMeuble type = (TypeMeuble) cbTypeMeuble.getSelectedItem();
//            if (type == null) {
//                JOptionPane.showMessageDialog(this, "Veuillez sélectionner un type de meuble.",
//                        "Erreur", JOptionPane.ERROR_MESSAGE);
//                return;
//            }
//
//            String typeString = type.name();
//
//            // Dimensions -> pouces
//            double largeurPouces = convertirVersPouces(
//                    ((Number) spLargeur.getValue()).doubleValue(),
//                    (String) cbLargeurUnit.getSelectedItem());
//            double longueurPouces = convertirVersPouces(
//                    ((Number) spLongueur.getValue()).doubleValue(),
//                    (String) cbLongueurUnit.getSelectedItem());
//
//            if (largeurPouces <= 0 || longueurPouces <= 0) {
//                JOptionPane.showMessageDialog(this, "Les dimensions doivent être positives.",
//                        "Erreur", JOptionPane.ERROR_MESSAGE);
//                return;
//            }
//
//            // Position X / Y saisis (déjà en pouces)
//            double x = ((Number) spX.getValue()).doubleValue();
//            double y = ((Number) spY.getValue()).doubleValue();
//
//            ControleurHeatMyFloor controleur = editorPanel.getControleur();
//            if (controleur != null) {
//                IVuePiece piece = controleur.getPiece();
//
//                // Si une pièce existe, on peut éventuellement contraindre un peu
//                if (piece != null) {
//                    // optionnel : empêcher les valeurs ultra négatives
//                    x = Math.max(-largeurPouces, x);
//                    y = Math.max(-longueurPouces, y);
//                }
//
//                // Ajout avec les coordonnées choisies
//                controleur.ajouterMeubleParType(
//                        typeString,
//                        x,
//                        y,
//                        largeurPouces,
//                        longueurPouces,
//                        Direction.Haut
//                );
//
//                editorPanel.repaint();
//            }
//        } catch (Exception ex) {
//            JOptionPane.showMessageDialog(this,
//                    "Erreur lors de l'ajout du meuble :\n" + ex.getMessage(),
//                    "Erreur", JOptionPane.ERROR_MESSAGE);
//        }
//    }


    private void ajouterMeuble() {
        try {
            TypeMeuble type = (TypeMeuble) cbTypeMeuble.getSelectedItem();
            if (type == null) {
                JOptionPane.showMessageDialog(this, "Veuillez sélectionner un type de meuble.",
                        "Erreur", JOptionPane.ERROR_MESSAGE);
                return;
            }

            String typeString = type.name();

            // ====== Récupérer dimensions (converties en pouces) ======
            double largeurPouces = convertirVersPouces(
                    ((Number) spLargeur.getValue()).doubleValue(),
                    (String) cbLargeurUnit.getSelectedItem());
            double longueurPouces = convertirVersPouces(
                    ((Number) spLongueur.getValue()).doubleValue(),
                    (String) cbLongueurUnit.getSelectedItem());

            if (largeurPouces <= 0 || longueurPouces <= 0) {
                JOptionPane.showMessageDialog(this, "Les dimensions doivent être positives.",
                        "Erreur", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // ====== Récupérer position (convertie en pouces) ======
            double xVal = ((Number) spPosX.getValue()).doubleValue();
            double yVal = ((Number) spPosY.getValue()).doubleValue();

            double xPouces = convertirVersPouces(xVal,
                    (String) cbPosXUnit.getSelectedItem());
            double yPouces = convertirVersPouces(yVal,
                    (String) cbPosYUnit.getSelectedItem());

            ControleurHeatMyFloor controleur = editorPanel.getControleur();
            if (controleur != null) {
                org.example.domain.vue.IVuePiece piece = controleur.getPiece();

//                // Si X = 0 et Y = 0 ⇒ on centre le meuble dans la pièce
//                if (piece != null && xVal == 0.0 && yVal == 0.0) {
//                    double centreX = Math.max(0, (piece.getLongueur() - largeurPouces) / 2.0);
//                    double centreY = Math.max(0, (piece.getLargeur() - longueurPouces) / 2.0);
//                    xPouces = centreX;
//                    yPouces = centreY;
//                }

                // Ajout réel
                if (piece != null) {
                    controleur.ajouterMeubleParType(
                            typeString,
                            xPouces,
                            yPouces,
                            largeurPouces,
                            longueurPouces,
                            Direction.Haut
                    );
                } else {
                    // Fallback si pas de pièce
                    controleur.ajouterMeubleCentre(typeString);
                }

                editorPanel.repaint();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Erreur lors de l'ajout du meuble :\n" + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private double convertirVersPouces(double valeur, String unite) {
        if (unite == null) return valeur;
        switch (unite) {
            case "Pieds":
                return valeur * 12.0;
            case "cm":
                return cmVersPouces(valeur);
            case "Pouces":
            default:
                return valeur;
        }
    }

    // ====================== Helpers UI ======================

    private TitledBorder createTitledBorder(String title) {
        return BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                title, TitledBorder.LEFT, TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 12)
        );
    }

    private JPanel createRowWithLabel(String label) {
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel ll = new JLabel(label);
        ll.setBorder(new EmptyBorder(2, 8, 2, 8));
        row.add(ll, BorderLayout.WEST);
        return row;
    }

    private JPanel createPair(JComponent left, JComponent right) {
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

    private JSpinner createSpinner(double value, double min, double max, double step) {
        JSpinner sp = new JSpinner(new SpinnerNumberModel(value, min, max, step));
        sp.setAlignmentX(Component.LEFT_ALIGNMENT);
        sp.setPreferredSize(new Dimension(100, 28));
        sp.setMaximumSize(new Dimension(120, 28));
        return sp;
    }

    private JComboBox<String> createUnitCombo() {
        JComboBox<String> cb = new JComboBox<>(new String[]{"Pouces", "Pieds", "cm"});
        cb.setAlignmentX(Component.LEFT_ALIGNMENT);
        cb.setPreferredSize(new Dimension(90, 28));
        cb.setMaximumSize(new Dimension(110, 28));
        return cb;
    }

    private JButton createPrimaryButton(String text, Runnable action) {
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
}

