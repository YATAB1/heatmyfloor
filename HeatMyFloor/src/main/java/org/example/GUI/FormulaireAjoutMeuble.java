package org.example.GUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class FormulaireAjoutMeuble extends JDialog {

    private String typeSelectionne;
    private JComboBox<String> typeCombo;

    private JTextField txtLongueurFt, txtLongueurIn;
    private JTextField txtLargeurFt, txtLargeurIn;

    public FormulaireAjoutMeuble(Frame parent) {
        super(parent, "Choisir un meuble", true);
        setSize(300, 180);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());

        JPanel formPanel = createFormPanel();

        // 🔥 Important : forcer la sélection du premier type AVANT le chargement
        typeCombo.setSelectedIndex(0);
        chargerDimensionsParDefaut();

        JPanel buttonPanel = createButtonPanel();

        add(formPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private JPanel createFormPanel() {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new GridBagLayout());
        formPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        String[] typesMeubles = {"Armoire", "Douche", "Toilette", "Bain", "Vanite"};
        typeCombo = new JComboBox<>(typesMeubles);

        // ---- Type ----
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Type de meuble:"), gbc);
        gbc.gridx = 1;
        formPanel.add(typeCombo, gbc);

        // ---- Longueur ----
        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Longueur (ft / in):"), gbc);
        gbc.gridx = 1;

        txtLongueurFt = new JTextField(3);
        txtLongueurIn = new JTextField(3);
        JPanel panelLongueur = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        panelLongueur.add(txtLongueurFt);
        panelLongueur.add(new JLabel("ft"));
        panelLongueur.add(txtLongueurIn);
        panelLongueur.add(new JLabel("in"));
        formPanel.add(panelLongueur, gbc);

        // ---- Largeur ----
        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Largeur (ft / in):"), gbc);
        gbc.gridx = 1;

        txtLargeurFt = new JTextField(3);
        txtLargeurIn = new JTextField(3);
        JPanel panelLargeur = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        panelLargeur.add(txtLargeurFt);
        panelLargeur.add(new JLabel("ft"));
        panelLargeur.add(txtLargeurIn);
        panelLargeur.add(new JLabel("in"));
        formPanel.add(panelLargeur, gbc);

        // ---- Mise à jour automatique si l’utilisateur change le type ----
        typeCombo.addActionListener(e -> chargerDimensionsParDefaut());

        return formPanel;
    }

    private void chargerDimensionsParDefaut() {
        String type = (String) typeCombo.getSelectedItem();
        double[] defaut = getDimensionsParDefaut(type);

        int ftLong = (int) (defaut[0] / 12);
        double inLong = defaut[0] % 12;

        int ftLarg = (int) (defaut[1] / 12);
        double inLarg = defaut[1] % 12;

        txtLongueurFt.setText(String.valueOf(ftLong));
        txtLongueurIn.setText(String.format("%.1f", inLong));

        txtLargeurFt.setText(String.valueOf(ftLarg));
        txtLargeurIn.setText(String.format("%.1f", inLarg));
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel();
        JButton okButton = new JButton("Ajouter");
        JButton cancelButton = new JButton("Annuler");

        okButton.addActionListener(e -> {
            try {
                typeSelectionne = (String) typeCombo.getSelectedItem();

                int longueurFt = Integer.parseInt(txtLongueurFt.getText().trim());
                double longueurIn = Double.parseDouble(txtLongueurIn.getText().trim());
                int largeurFt = Integer.parseInt(txtLargeurFt.getText().trim());
                double largeurIn = Double.parseDouble(txtLargeurIn.getText().trim());

                double longueurTotale = org.example.domain.utils.ConvertisseurImperial
                        .feetInchesToInches(longueurFt, longueurIn);

                double largeurTotale = org.example.domain.utils.ConvertisseurImperial
                        .feetInchesToInches(largeurFt, largeurIn);

                // Debug temporaire
                System.out.println("Type: " + typeSelectionne);
                System.out.println("Dimensions: " + longueurTotale + " x " + largeurTotale + " pouces");

                dispose();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this,
                        "Veuillez entrer des dimensions valides (pieds et pouces).",
                        "Erreur de saisie",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        cancelButton.addActionListener(e -> {
            typeSelectionne = null;
            dispose();
        });

        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        return buttonPanel;
    }

    public String showDialog() {
        setVisible(true);
        return typeSelectionne;
    }

    public static double[] getDimensionsParDefaut(String type) {
        switch (type) {
            case "Armoire":  return new double[]{24, 18};
            case "Douche":   return new double[]{36, 36};
            case "Toilette": return new double[]{20, 28};
            case "Bain":     return new double[]{60, 32};
            case "Vanite":   return new double[]{24, 21};
            default:         return new double[]{24, 24};
        }
    }
}
