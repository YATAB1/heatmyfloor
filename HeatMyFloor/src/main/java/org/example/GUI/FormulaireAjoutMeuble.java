package org.example.GUI;

import org.example.domain.models.meubles.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class FormulaireAjoutMeuble extends JDialog {
    private String typeSelectionne;
    private JComboBox<String> typeCombo;
    
    public FormulaireAjoutMeuble(Frame parent) {
        super(parent, "Choisir un meuble", true);
        setSize(300, 150);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());
        
        JPanel formPanel = createFormPanel();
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
        
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Type de meuble:"), gbc);
        gbc.gridx = 1;
        formPanel.add(typeCombo, gbc);
        
        return formPanel;
    }
    
    private JPanel createButtonPanel() {
        JPanel buttonPanel = new JPanel();
        JButton okButton = new JButton("Ajouter");
        JButton cancelButton = new JButton("Annuler");
        
        okButton.addActionListener(e -> {
            typeSelectionne = (String) typeCombo.getSelectedItem();
            dispose();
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
            case "Armoire":
                return new double[]{24, 18};
            case "Douche":
                return new double[]{36, 36};
            case "Toilette":
                return new double[]{20, 28};
            case "Bain":
                return new double[]{60, 32};
            case "Vanite":
                return new double[]{24, 21};
            default:
                return new double[]{24, 24};
        }
    }
}

