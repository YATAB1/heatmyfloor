package org.example.GUI;

import org.example.domain.vue.IVueMeuble;
import org.example.domain.models.piece.ConvertisseurImperial;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class FormulaireModificationMeuble extends JDialog {
    private boolean confirme = false;
    private double nouvelleLargeur;
    private double nouvelleLongueur;

    private JTextField txtLongueurFt, txtLongueurIn;
    private JTextField txtLargeurFt, txtLargeurIn;

    public FormulaireModificationMeuble(Frame parent, IVueMeuble meuble) {
        super(parent, "Modifier les dimensions du meuble", true);
        setSize(350, 200);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());

        JPanel formPanel = createFormPanel(meuble);
        JPanel buttonPanel = createButtonPanel();

        add(formPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private JPanel createFormPanel(IVueMeuble meuble) {
        JPanel formPanel = new JPanel();
        formPanel.setLayout(new GridBagLayout());
        formPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        // --- Largeur ---
        gbc.gridx = 0; gbc.gridy = 0;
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

        // --- Longueur ---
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

        // --- Préremplir avec les dimensions actuelles ---
        double largeurPouces = meuble.getLargeur();
        double longueurPouces = meuble.getLongueur();

        txtLargeurFt.setText(String.valueOf(ConvertisseurImperial.inchesToFeet(largeurPouces)));
        txtLargeurIn.setText(String.format("%.1f", ConvertisseurImperial.inchesRemainder(largeurPouces)));

        txtLongueurFt.setText(String.valueOf(ConvertisseurImperial.inchesToFeet(longueurPouces)));
        txtLongueurIn.setText(String.format("%.1f", ConvertisseurImperial.inchesRemainder(longueurPouces)));

        return formPanel;
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel();
        JButton okButton = new JButton("Confirmer");
        JButton cancelButton = new JButton("Annuler");

        okButton.addActionListener(e -> {
            try {
                int ftLargeur = Integer.parseInt(txtLargeurFt.getText().replace(',','.').trim());
                double inLargeur = Double.parseDouble(txtLargeurIn.getText().replace(',','.').trim());

                int ftLongueur = Integer.parseInt(txtLongueurFt.getText().replace(',','.').trim());
                double inLongueur = Double.parseDouble(txtLongueurIn.getText().replace(',','.').trim());

                nouvelleLargeur = ConvertisseurImperial.feetInchesToInches(ftLargeur, inLargeur);
                nouvelleLongueur = ConvertisseurImperial.feetInchesToInches(ftLongueur, inLongueur);

                confirme = true;
                dispose();

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Veuillez entrer des dimensions valides (pieds et pouces).", "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        });

        cancelButton.addActionListener(e -> {
            confirme = false;
            dispose();
        });

        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);
        return buttonPanel;
    }

    public boolean showDialog() {
        setVisible(true);
        return confirme;
    }

    public double getNouvelleLargeur() {
        return nouvelleLargeur;
    }

    public double getNouvelleLongueur() {
        return nouvelleLongueur;
    }
}
