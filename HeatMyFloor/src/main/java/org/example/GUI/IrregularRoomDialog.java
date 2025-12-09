package org.example.GUI;

import org.example.domain.models.piece.Point;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

import static org.example.domain.models.piece.ConvertisseurImperial.*;

/**
 * Dialog pour créer une pièce irrégulière en définissant les sommets.
 */
public class IrregularRoomDialog extends JDialog {
    private boolean confirmed = false;
    private List<Point> sommets = new ArrayList<>();
    
    private DefaultTableModel tableModel;
    private JTable table;
    private JSpinner spX;
    private JSpinner spY;
    private JComboBox<String> cbUnit;
    
    public IrregularRoomDialog(Frame parent) {
        super(parent, "Créer une pièce irrégulière", true);
        setSize(600, 500);
        setLocationRelativeTo(parent);
        setResizable(true);
        
        buildUI();
    }
    
    private void buildUI() {
        setLayout(new BorderLayout(10, 10));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        // Instructions
        JLabel instructionLabel = new JLabel(
            "<html>Définissez les sommets de votre pièce irrégulière.<br>" +
            "Un minimum de 3 sommets est requis. Les sommets seront connectés dans l'ordre.</html>");
        instructionLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        add(instructionLabel, BorderLayout.NORTH);
        
        // Table des sommets
        String[] columnNames = {"#", "X (pouces)", "Y (pouces)"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Table en lecture seule
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSelectionAllowed(true);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(550, 200));
        add(scrollPane, BorderLayout.CENTER);
        
        // Panneau pour ajouter un sommet
        JPanel addPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        addPanel.setBorder(BorderFactory.createTitledBorder("Ajouter un sommet"));
        
        addPanel.add(new JLabel("X :"));
        spX = new JSpinner(new SpinnerNumberModel(0.0, -10000.0, 10000.0, 1.0));
        spX.setPreferredSize(new Dimension(80, 25));
        addPanel.add(spX);
        
        addPanel.add(new JLabel("Y :"));
        spY = new JSpinner(new SpinnerNumberModel(0.0, -10000.0, 10000.0, 1.0));
        spY.setPreferredSize(new Dimension(80, 25));
        addPanel.add(spY);
        
        cbUnit = new JComboBox<>(new String[]{"Pouces", "Pieds", "cm"});
        cbUnit.setSelectedItem("Pouces");
        addPanel.add(cbUnit);
        
        JButton btnAjouter = new JButton("Ajouter");
        btnAjouter.addActionListener(e -> ajouterSommet());
        addPanel.add(btnAjouter);
        
        add(addPanel, BorderLayout.SOUTH);
        
        // Boutons de contrôle
        JPanel buttonPanel = new JPanel(new FlowLayout());
        
        JButton btnSupprimer = new JButton("Supprimer sélectionné");
        btnSupprimer.addActionListener(e -> supprimerSommetSelectionne());
        buttonPanel.add(btnSupprimer);
        
        JButton btnVider = new JButton("Vider la liste");
        btnVider.addActionListener(e -> viderListe());
        buttonPanel.add(btnVider);
        
        JButton btnOK = new JButton("Créer");
        btnOK.addActionListener(e -> valider());
        buttonPanel.add(btnOK);
        
        JButton btnCancel = new JButton("Annuler");
        btnCancel.addActionListener(e -> dispose());
        buttonPanel.add(btnCancel);
        
        // Panneau pour les boutons de contrôle
        JPanel controlPanel = new JPanel(new BorderLayout());
        controlPanel.add(addPanel, BorderLayout.NORTH);
        controlPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(controlPanel, BorderLayout.SOUTH);
    }
    
    private void ajouterSommet() {
        try {
            double xVal = ((Number) spX.getValue()).doubleValue();
            double yVal = ((Number) spY.getValue()).doubleValue();
            String unit = (String) cbUnit.getSelectedItem();
            
            double xPouces = toPouces(xVal, unit);
            double yPouces = toPouces(yVal, unit);
            
            int row = tableModel.getRowCount();
            tableModel.addRow(new Object[]{
                row + 1,
                String.format("%.2f", xPouces),
                String.format("%.2f", yPouces),
                "Supprimer"
            });
            
            sommets.add(new Point(xPouces, yPouces));
            
            // Mettre à jour les numéros de ligne
            mettreAJourNumeros();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Erreur lors de l'ajout du sommet :\n" + ex.getMessage(),
                "Erreur",
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void supprimerSommetSelectionne() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow >= 0 && selectedRow < sommets.size()) {
            tableModel.removeRow(selectedRow);
            sommets.remove(selectedRow);
            mettreAJourNumeros();
        } else {
            JOptionPane.showMessageDialog(this,
                "Veuillez sélectionner un sommet à supprimer.",
                "Aucune sélection",
                JOptionPane.WARNING_MESSAGE);
        }
    }
    
    private void viderListe() {
        int reponse = JOptionPane.showConfirmDialog(this,
            "Voulez-vous vraiment vider toute la liste des sommets ?",
            "Confirmation",
            JOptionPane.YES_NO_OPTION);
        
        if (reponse == JOptionPane.YES_OPTION) {
            tableModel.setRowCount(0);
            sommets.clear();
        }
    }
    
    private void mettreAJourNumeros() {
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            tableModel.setValueAt(i + 1, i, 0);
        }
    }
    
    private void valider() {
        if (sommets.size() < 3) {
            JOptionPane.showMessageDialog(this,
                "Une pièce irrégulière doit avoir au moins 3 sommets.",
                "Erreur",
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Vérifier que les sommets forment un polygone valide
        // (vérification basique : au moins 3 points distincts)
        boolean tousIdentiques = true;
        if (sommets.size() > 0) {
            Point premier = sommets.get(0);
            for (int i = 1; i < sommets.size(); i++) {
                if (sommets.get(i).getX() != premier.getX() || 
                    sommets.get(i).getY() != premier.getY()) {
                    tousIdentiques = false;
                    break;
                }
            }
        }
        
        if (tousIdentiques && sommets.size() > 0) {
            JOptionPane.showMessageDialog(this,
                "Tous les sommets ne peuvent pas être identiques.",
                "Erreur",
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        confirmed = true;
        dispose();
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
    
    public List<Point> getSommets() {
        return new ArrayList<>(sommets);
    }
}

