package org.example.GUI;

import org.example.domain.models.meubles.TypeMeuble;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class FormulaireAjoutMeuble extends JDialog {

    private TypeMeuble typeSelectionne;
    private JComboBox<TypeMeuble> typeCombo;

    private JTextField txtLongueurPouces;
    private JTextField txtLargeurPouces;

    public FormulaireAjoutMeuble(Frame parent) {
        super(parent, "Choisir un meuble", true);
        setSize(300, 160);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());

        JPanel formPanel = createFormPanel();
        JPanel buttonPanel = createButtonPanel();

        add(formPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        // Charger les valeurs par défaut immédiatement
        chargerDimensionsParDefaut();
    }

    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        typeCombo = new JComboBox<>(TypeMeuble.values());

        // Ligne 1 : Type
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Type:"), gbc);
        gbc.gridx = 1;
        formPanel.add(typeCombo, gbc);

        // Ligne 2 : Longueur (pouces)
        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Longueur (pouces):"), gbc);

        gbc.gridx = 1;
        txtLongueurPouces = new JTextField(5);
        formPanel.add(txtLongueurPouces, gbc);

        // Ligne 3 : Largeur (pouces)
        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Largeur (pouces):"), gbc);

        gbc.gridx = 1;
        txtLargeurPouces = new JTextField(5);
        formPanel.add(txtLargeurPouces, gbc);

        // Action sur changement du type
        typeCombo.addActionListener(e -> chargerDimensionsParDefaut());

        return formPanel;
    }

    private void chargerDimensionsParDefaut() {
        TypeMeuble type = (TypeMeuble) typeCombo.getSelectedItem();
        if (type != null) {
            double[] defaut = getDimensionsParDefaut(type);
            txtLongueurPouces.setText(String.valueOf(defaut[0]));
            txtLargeurPouces.setText(String.valueOf(defaut[1]));
        }
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel();
        JButton okButton = new JButton("Ajouter");
        JButton cancelButton = new JButton("Annuler");

        okButton.addActionListener(e -> {
            try {
                typeSelectionne = (TypeMeuble) typeCombo.getSelectedItem();

                double longueur = Double.parseDouble(txtLongueurPouces.getText().trim());
                double largeur  = Double.parseDouble(txtLargeurPouces.getText().trim());

                dispose();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this,
                        "Veuillez entrer des chiffres valides.",
                        "Erreur de saisie",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        cancelButton.addActionListener(e -> dispose());

        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        return buttonPanel;
    }

    public TypeMeuble showDialog() {
        setVisible(true);
        return typeSelectionne;
    }

    public static double[] getDimensionsParDefaut(TypeMeuble type) {
        if (type == null) {
            return new double[]{24, 24};
        }
        switch (type) {
            case Armoire:  return new double[]{24, 18};
            case Placard:  return new double[]{24, 18};
            case Douche:   return new double[]{36, 36};
            case Toilette: return new double[]{20, 28};
            case Bain:     return new double[]{60, 32};
            case Vanite:   return new double[]{24, 21};
            default:       return new double[]{24, 24};
        }
    }
    
    public static double[] getDimensionsParDefaut(String typeString) {
        TypeMeuble type = TypeMeuble.fromString(typeString);
        return getDimensionsParDefaut(type);
    }
}
