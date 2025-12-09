package org.example.GUI;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import static org.example.domain.models.piece.ConvertisseurImperial.*;

/**
 * Dialog pour créer une pièce régulière (rectangulaire).
 */
public class RegularRoomDialog extends JDialog {
    private boolean confirmed = false;
    private double longueurPouces = 144.0;
    private double largeurPouces = 96.0;
    
    private JSpinner spLongueur;
    private JComboBox<String> cbLongueurUnit;
    private JSpinner spLargeur;
    private JComboBox<String> cbLargeurUnit;
    
    public RegularRoomDialog(Frame parent) {
        super(parent, "Créer une pièce régulière", true);
        setSize(400, 250);
        setLocationRelativeTo(parent);
        setResizable(false);
        
        buildUI();
    }
    
    private void buildUI() {
        setLayout(new BorderLayout(10, 10));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        
        // Longueur
        gbc.gridx = 0;
        gbc.gridy = 0;
        formPanel.add(new JLabel("Longueur :"), gbc);
        
        spLongueur = new JSpinner(new SpinnerNumberModel(12.0, 0.1, 1000.0, 0.1));
        spLongueur.setPreferredSize(new Dimension(100, 25));
        gbc.gridx = 1;
        formPanel.add(spLongueur, gbc);
        
        cbLongueurUnit = new JComboBox<>(new String[]{"Pieds", "Pouces", "cm"});
        cbLongueurUnit.setSelectedItem("Pieds");
        gbc.gridx = 2;
        formPanel.add(cbLongueurUnit, gbc);
        
        // Largeur
        gbc.gridx = 0;
        gbc.gridy = 1;
        formPanel.add(new JLabel("Largeur :"), gbc);
        
        spLargeur = new JSpinner(new SpinnerNumberModel(8.0, 0.1, 1000.0, 0.1));
        spLargeur.setPreferredSize(new Dimension(100, 25));
        gbc.gridx = 1;
        formPanel.add(spLargeur, gbc);
        
        cbLargeurUnit = new JComboBox<>(new String[]{"Pieds", "Pouces", "cm"});
        cbLargeurUnit.setSelectedItem("Pieds");
        gbc.gridx = 2;
        formPanel.add(cbLargeurUnit, gbc);
        
        add(formPanel, BorderLayout.CENTER);
        
        // Boutons
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton btnOK = new JButton("Créer");
        JButton btnCancel = new JButton("Annuler");
        
        btnOK.addActionListener(e -> {
            try {
                double longVal = ((Number) spLongueur.getValue()).doubleValue();
                double largVal = ((Number) spLargeur.getValue()).doubleValue();
                String longUnit = (String) cbLongueurUnit.getSelectedItem();
                String largUnit = (String) cbLargeurUnit.getSelectedItem();
                
                longueurPouces = toPouces(longVal, longUnit);
                largeurPouces = toPouces(largVal, largUnit);
                
                if (longueurPouces <= 0 || largeurPouces <= 0) {
                    JOptionPane.showMessageDialog(this,
                        "Les dimensions doivent être supérieures à 0.",
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                confirmed = true;
                dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                    "Erreur lors de la conversion des dimensions :\n" + ex.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE);
            }
        });
        
        btnCancel.addActionListener(e -> dispose());
        
        buttonPanel.add(btnOK);
        buttonPanel.add(btnCancel);
        
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private double toPouces(double value, String unit) {
        switch (unit) {
            case "Pouces":
                return value;
            case "cm":
                return cmVersPouces(value);
            case "Pieds":
            default:
                return value * 12.0;
        }
    }
    
    public boolean isConfirmed() {
        return confirmed;
    }
    
    public double getLongueurPouces() {
        return longueurPouces;
    }
    
    public double getLargeurPouces() {
        return largeurPouces;
    }
}

