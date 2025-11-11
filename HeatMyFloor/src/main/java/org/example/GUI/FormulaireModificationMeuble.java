package org.example.GUI;

import org.example.domain.vue.IVueMeuble;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class FormulaireModificationMeuble extends JDialog {
    private boolean confirme = false;
    private double nouvelleLargeur;
    private double nouvelleLongueur;
    private JSpinner largeurSpinner;
    private JSpinner longueurSpinner;

    public FormulaireModificationMeuble(Frame parent, IVueMeuble meuble) {
        super(parent, "Modifier les dimensions du meuble", true);
        setSize(300, 150);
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

        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Largeur (pouces):"), gbc);
        gbc.gridx = 1;
        largeurSpinner = new JSpinner(new SpinnerNumberModel(meuble.getLargeur(), 1.0, 1000.0, 1.0));
        formPanel.add(largeurSpinner, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Longueur (pouces):"), gbc);
        gbc.gridx = 1;
        longueurSpinner = new JSpinner(new SpinnerNumberModel(meuble.getLongueur(), 1.0, 1000.0, 1.0));
        formPanel.add(longueurSpinner, gbc);

        return formPanel;
    }

    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel();
        JButton okButton = new JButton("Confirmer");
        JButton cancelButton = new JButton("Annuler");

        okButton.addActionListener(e -> {
            nouvelleLargeur = ((Number) largeurSpinner.getValue()).doubleValue();
            nouvelleLongueur = ((Number) longueurSpinner.getValue()).doubleValue();
            confirme = true;
            dispose();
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

