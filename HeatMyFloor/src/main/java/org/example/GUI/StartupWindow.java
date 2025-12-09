package org.example.GUI;

import org.example.domain.models.piece.Point;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static org.example.domain.models.piece.ConvertisseurImperial.*;

/**
 * Fenêtre de démarrage permettant de choisir entre créer une nouvelle pièce
 * ou ouvrir une pièce existante.
 * Utilise CardLayout pour éviter les popups.
 */
public class StartupWindow extends JDialog {
    private static final int WINDOW_WIDTH = 600;
    private static final int WINDOW_HEIGHT = 500;
    
    private StartupResult result = null;
    
    public enum StartupResult {
        CREATE_REGULAR,
        CREATE_IRREGULAR,
        OPEN_EXISTING,
        CANCEL
    }
    
    // Données pour la création
    private double longueurPouces = 144.0;
    private double largeurPouces = 96.0;
    private List<Point> sommetsIrreguliers = null;
    
    // CardLayout pour naviguer entre les panneaux
    private CardLayout cardLayout;
    private JPanel cardPanel;
    
    // Composants pour la création de pièce régulière
    private JSpinner spLongueur;
    private JComboBox<String> cbLongueurUnit;
    private JSpinner spLargeur;
    private JComboBox<String> cbLargeurUnit;
    
    // Composants pour la création de pièce irrégulière
    private DefaultTableModel tableModel;
    private JTable table;
    private JSpinner spX;
    private JSpinner spY;
    private JComboBox<String> cbUnit;
    private List<Point> sommetsEnCours = new ArrayList<>();
    private JLabel errorLabel;
    
    public StartupWindow(Frame parent) {
        super(parent, "HeatMyFloor - Démarrage", true);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setLocationRelativeTo(parent);
        setResizable(true);
        
        buildUI();
    }
    
    private void buildUI() {
        getContentPane().setLayout(new BorderLayout(10, 10));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        // Titre
        JLabel titleLabel = new JLabel("Bienvenue dans HeatMyFloor", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        add(titleLabel, BorderLayout.NORTH);
        
        // Panneau avec CardLayout
        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);
        
        // Créer les différents panneaux
        cardPanel.add(createMainPanel(), "MAIN");
        cardPanel.add(createRegularRoomPanel(), "REGULAR");
        cardPanel.add(createIrregularRoomPanel(), "IRREGULAR");
        
        add(cardPanel, BorderLayout.CENTER);
        
        // Afficher le panneau principal au démarrage
        cardLayout.show(cardPanel, "MAIN");
    }
    
    private JPanel createMainPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        
        // Bouton : Créer une nouvelle pièce
        JButton btnNouvellePiece = new JButton("Créer une nouvelle pièce");
        btnNouvellePiece.setPreferredSize(new Dimension(300, 50));
        btnNouvellePiece.setFont(new Font("Arial", Font.PLAIN, 14));
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(btnNouvellePiece, gbc);
        
        // Bouton : Ouvrir une pièce existante
        JButton btnOuvrir = new JButton("Ouvrir une pièce existante");
        btnOuvrir.setPreferredSize(new Dimension(300, 50));
        btnOuvrir.setFont(new Font("Arial", Font.PLAIN, 14));
        gbc.gridy = 1;
        panel.add(btnOuvrir, gbc);
        
        // Bouton : Annuler
        JButton btnAnnuler = new JButton("Annuler");
        btnAnnuler.setPreferredSize(new Dimension(300, 50));
        btnAnnuler.setFont(new Font("Arial", Font.PLAIN, 14));
        gbc.gridy = 2;
        panel.add(btnAnnuler, gbc);
        
        // Actions des boutons
        btnNouvellePiece.addActionListener(e -> {
            showTypeSelectionPanel();
        });
        
        btnOuvrir.addActionListener(e -> {
            result = StartupResult.OPEN_EXISTING;
            dispose();
        });
        
        btnAnnuler.addActionListener(e -> {
            result = StartupResult.CANCEL;
            dispose();
        });
        
        return panel;
    }
    
    private void showTypeSelectionPanel() {
        JPanel typePanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        
        JLabel label = new JLabel("Choisissez le type de pièce à créer :", JLabel.CENTER);
        label.setFont(new Font("Arial", Font.PLAIN, 14));
        gbc.gridx = 0;
        gbc.gridy = 0;
        typePanel.add(label, gbc);
        
        JButton btnReguliere = new JButton("Pièce régulière (rectangulaire)");
        btnReguliere.setPreferredSize(new Dimension(300, 50));
        gbc.gridy = 1;
        typePanel.add(btnReguliere, gbc);
        
        JButton btnIrreguliere = new JButton("Pièce irrégulière (mode interactif)");
        btnIrreguliere.setPreferredSize(new Dimension(300, 50));
        gbc.gridy = 2;
        typePanel.add(btnIrreguliere, gbc);
        
        JButton btnRetour = new JButton("Retour");
        btnRetour.setPreferredSize(new Dimension(300, 50));
        gbc.gridy = 3;
        typePanel.add(btnRetour, gbc);
        
        btnReguliere.addActionListener(e -> {
            cardLayout.show(cardPanel, "REGULAR");
        });
        
        btnIrreguliere.addActionListener(e -> {
            result = StartupResult.CREATE_IRREGULAR;
            dispose();
        });
        
        btnRetour.addActionListener(e -> {
            cardLayout.show(cardPanel, "MAIN");
        });
        
        cardPanel.add(typePanel, "TYPE_SELECTION");
        cardLayout.show(cardPanel, "TYPE_SELECTION");
    }
    
    private JPanel createRegularRoomPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        // Titre
        JLabel titleLabel = new JLabel("Créer une pièce régulière", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        panel.add(titleLabel, BorderLayout.NORTH);
        
        // Formulaire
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
        
        panel.add(formPanel, BorderLayout.CENTER);
        
        // Boutons
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton btnCreer = new JButton("Créer");
        JButton btnRetour = new JButton("Retour");
        
        btnCreer.addActionListener(e -> {
            try {
                double longVal = ((Number) spLongueur.getValue()).doubleValue();
                double largVal = ((Number) spLargeur.getValue()).doubleValue();
                String longUnit = (String) cbLongueurUnit.getSelectedItem();
                String largUnit = (String) cbLargeurUnit.getSelectedItem();
                
                longueurPouces = toPouces(longVal, longUnit);
                largeurPouces = toPouces(largVal, largUnit);
                
                if (longueurPouces <= 0 || largeurPouces <= 0) {
                    showError("Les dimensions doivent être supérieures à 0.");
                    return;
                }
                
                result = StartupResult.CREATE_REGULAR;
                dispose();
            } catch (Exception ex) {
                showError("Erreur lors de la conversion des dimensions :\n" + ex.getMessage());
            }
        });
        
        btnRetour.addActionListener(e -> {
            cardLayout.show(cardPanel, "MAIN");
        });
        
        buttonPanel.add(btnCreer);
        buttonPanel.add(btnRetour);
        
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    private JPanel createIrregularRoomPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        // Titre
        JLabel titleLabel = new JLabel("Créer une pièce irrégulière", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        panel.add(titleLabel, BorderLayout.NORTH);
        
        // Instructions
        JLabel instructionLabel = new JLabel(
            "<html>Définissez les sommets de votre pièce irrégulière.<br>" +
            "Un minimum de 3 sommets est requis. Les sommets seront connectés dans l'ordre.</html>");
        instructionLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        panel.add(instructionLabel, BorderLayout.NORTH);
        
        // Table des sommets
        String[] columnNames = {"#", "X (pouces)", "Y (pouces)"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(550, 200));
        panel.add(scrollPane, BorderLayout.CENTER);
        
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
        
        // Panneau de contrôle
        JPanel controlPanel = new JPanel(new BorderLayout());
        controlPanel.add(addPanel, BorderLayout.NORTH);
        
        // Label d'erreur
        errorLabel = new JLabel(" ");
        errorLabel.setForeground(Color.RED);
        errorLabel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        controlPanel.add(errorLabel, BorderLayout.CENTER);
        
        // Boutons
        JPanel buttonPanel = new JPanel(new FlowLayout());
        
        JButton btnSupprimer = new JButton("Supprimer sélectionné");
        btnSupprimer.addActionListener(e -> supprimerSommetSelectionne());
        buttonPanel.add(btnSupprimer);
        
        JButton btnVider = new JButton("Vider la liste");
        btnVider.addActionListener(e -> viderListe());
        buttonPanel.add(btnVider);
        
        JButton btnCreer = new JButton("Créer");
        btnCreer.addActionListener(e -> valider());
        buttonPanel.add(btnCreer);
        
        JButton btnRetour = new JButton("Retour");
        btnRetour.addActionListener(e -> {
            cardLayout.show(cardPanel, "MAIN");
        });
        buttonPanel.add(btnRetour);
        
        controlPanel.add(buttonPanel, BorderLayout.SOUTH);
        panel.add(controlPanel, BorderLayout.SOUTH);
        
        return panel;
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
                String.format("%.2f", yPouces)
            });
            
            sommetsEnCours.add(new Point(xPouces, yPouces));
            mettreAJourNumeros();
            clearError();
        } catch (Exception ex) {
            showError("Erreur lors de l'ajout du sommet : " + ex.getMessage());
        }
    }
    
    private void supprimerSommetSelectionne() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow >= 0 && selectedRow < sommetsEnCours.size()) {
            tableModel.removeRow(selectedRow);
            sommetsEnCours.remove(selectedRow);
            mettreAJourNumeros();
            clearError();
        } else {
            showError("Veuillez sélectionner un sommet à supprimer.");
        }
    }
    
    private void viderListe() {
        tableModel.setRowCount(0);
        sommetsEnCours.clear();
        clearError();
    }
    
    private void mettreAJourNumeros() {
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            tableModel.setValueAt(i + 1, i, 0);
        }
    }
    
    private void valider() {
        if (sommetsEnCours.size() < 3) {
            showError("Une pièce irrégulière doit avoir au moins 3 sommets.");
            return;
        }
        
        // Vérifier que les sommets forment un polygone valide
        boolean tousIdentiques = true;
        if (sommetsEnCours.size() > 0) {
            Point premier = sommetsEnCours.get(0);
            for (int i = 1; i < sommetsEnCours.size(); i++) {
                if (sommetsEnCours.get(i).getX() != premier.getX() || 
                    sommetsEnCours.get(i).getY() != premier.getY()) {
                    tousIdentiques = false;
                    break;
                }
            }
        }
        
        if (tousIdentiques && sommetsEnCours.size() > 0) {
            showError("Tous les sommets ne peuvent pas être identiques.");
            return;
        }
        
        sommetsIrreguliers = new ArrayList<>(sommetsEnCours);
        result = StartupResult.CREATE_IRREGULAR;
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
    
    private void showError(String message) {
        if (errorLabel != null) {
            errorLabel.setText(message);
        }
    }
    
    private void clearError() {
        if (errorLabel != null) {
            errorLabel.setText(" ");
        }
    }
    
    public StartupResult showDialog() {
        setVisible(true);
        return result;
    }
    
    public double getLongueurPouces() {
        return longueurPouces;
    }
    
    public double getLargeurPouces() {
        return largeurPouces;
    }
    
    public List<Point> getSommetsIrreguliers() {
        return sommetsIrreguliers;
    }
}
