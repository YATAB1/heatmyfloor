package org.example;

import org.example.GUI.FormulaireAjoutMeuble;
import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.meubles.Direction;
import org.example.domain.models.piece.Piece;
import org.example.domain.models.projet.Projet;
import org.example.domain.services.ServicePersistance;
import org.example.domain.vue.IVueMeuble;
import org.example.domain.vue.IVuePiece;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.List;

public class App {
    private static EditorPanel editorPanel;
    private static ToolPanel toolPanel;
    private static JToggleButton editionModeButton;
    private static JToggleButton visualisationModeButton;
    private static ControleurHeatMyFloor controleur;
    private static File fichierCourant = null;

    public static void main(String[] args) {
        // Utiliser le look and feel Nimbus (inclus dans Java, design moderne)
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception e) {
            // Si Nimbus n'est pas disponible, utiliser le look système
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        
        SwingUtilities.invokeLater(App::startup);
    }

    private static void startup() {
        JFrame frame = new JFrame("HeatMyFloor - Éditeur de planchers chauffants");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);

        JMenuBar menuBar = createMenuBar();
        frame.setJMenuBar(menuBar);

        JPanel contentPanel = new JPanel(new BorderLayout());

        JToolBar toolbar = createToolBar();
        contentPanel.add(toolbar, BorderLayout.NORTH);

        JPanel mainPanel = new JPanel(new BorderLayout());

        // === Contrôleur de domaine ===
        controleur = new ControleurHeatMyFloor();
        editorPanel = new EditorPanel(controleur);
        
        // Ajouter des meubles de test avec drains pour tester
        try {
            // Ajouter des drains aux meubles (index 0 = Douche, index 1 = Bain)
            IVueMeuble douche = controleur.obtenirVueMeuble(0);
            controleur.ajouterDrainMeuble(0, douche.getX() + douche.getLargeur() / 2, douche.getY() + douche.getLongueur() / 2);
            
            IVueMeuble bain = controleur.obtenirVueMeuble(1);
            controleur.ajouterDrainMeuble(1, bain.getX() + bain.getLargeur() / 2, bain.getY() + bain.getLongueur() / 2);
        } catch (Exception e) {
            System.err.println("Erreur lors de l'ajout des meubles de test: " + e.getMessage());
        }

        toolPanel = new ToolPanel(editorPanel);

        mainPanel.add(toolPanel, BorderLayout.WEST);
        mainPanel.add(editorPanel, BorderLayout.CENTER);
        contentPanel.add(mainPanel, BorderLayout.CENTER);

        frame.add(contentPanel);
        frame.setSize(1200, 700); 
        frame.setVisible(true);
    }

    private static JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("Fichier");
        fileMenu.setMnemonic(KeyEvent.VK_F);

        JMenuItem newItem = new JMenuItem("Nouveau");
        newItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
        newItem.addActionListener(e -> handleNew());
        fileMenu.add(newItem);

        JMenuItem openItem = new JMenuItem("Ouvrir");
        openItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
        openItem.addActionListener(e -> handleOpen());
        fileMenu.add(openItem);

        fileMenu.addSeparator();

        JMenuItem saveItem = new JMenuItem("Sauvegarder");
        saveItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
        saveItem.addActionListener(e -> handleSave());
        fileMenu.add(saveItem);

        JMenuItem saveAsItem = new JMenuItem("Sauvegarder sous...");
        saveAsItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
        saveAsItem.addActionListener(e -> handleSaveAs());
        fileMenu.add(saveAsItem);

        fileMenu.addSeparator();

        JMenuItem exportPdfItem = new JMenuItem("Exporter en PDF");
        exportPdfItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK));
        exportPdfItem.addActionListener(e -> handleExportPDF());
        fileMenu.add(exportPdfItem);

        fileMenu.addSeparator();

        JMenuItem exitItem = new JMenuItem("Quitter");
        exitItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        exitItem.addActionListener(e -> System.exit(0));
        fileMenu.add(exitItem);

        menuBar.add(fileMenu);
        return menuBar;
    }

    private static JToolBar createToolBar() {
        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(200, 200, 200)));
        toolbar.setBackground(new Color(250, 250, 250));

        toolbar.add(Box.createHorizontalStrut(10));

        JLabel modeLabel = new JLabel("Mode:");
        modeLabel.setFont(new Font("Arial", Font.BOLD, 12));
        toolbar.add(modeLabel);

        toolbar.add(Box.createHorizontalStrut(10));

        ButtonGroup modeGroup = new ButtonGroup();

        editionModeButton = new JToggleButton("Édition");
        editionModeButton.setSelected(true);
        editionModeButton.setFocusPainted(false);
        editionModeButton.setPreferredSize(new Dimension(100, 35));
        editionModeButton.addActionListener(e -> switchToEditionMode());
        modeGroup.add(editionModeButton);
        toolbar.add(editionModeButton);

        toolbar.add(Box.createHorizontalStrut(5));

        visualisationModeButton = new JToggleButton("Visualisation");
        visualisationModeButton.setFocusPainted(false);
        visualisationModeButton.setPreferredSize(new Dimension(140, 35));
        visualisationModeButton.addActionListener(e -> switchToVisualisationMode());
        modeGroup.add(visualisationModeButton);
        toolbar.add(visualisationModeButton);

        toolbar.add(Box.createHorizontalStrut(20));
        toolbar.addSeparator();
        toolbar.add(Box.createHorizontalStrut(10));

        JButton undoButton = createToolButton("undo.png", "Annuler");
        undoButton.addActionListener(e -> handleUndo());
        toolbar.add(undoButton);

        toolbar.add(Box.createHorizontalStrut(5));

        JButton redoButton = createToolButton("redo.png", "Refaire");
        redoButton.addActionListener(e -> handleRedo());
        toolbar.add(redoButton);

        toolbar.add(Box.createHorizontalStrut(15));
        toolbar.addSeparator();
        toolbar.add(Box.createHorizontalStrut(10));

        JLabel toolsLabel = new JLabel();
        toolsLabel.setFont(new Font("Arial", Font.BOLD, 12));
        toolbar.add(toolsLabel);

        toolbar.add(Box.createHorizontalStrut(10));

        ButtonGroup toolsGroup = new ButtonGroup();

        JToggleButton drawButton = createToggleToolButton("draw.png", "Dessiner fil chauffant");
        drawButton.addActionListener(e -> handleDrawTool());
        toolsGroup.add(drawButton);
        toolbar.add(drawButton);

        toolbar.add(Box.createHorizontalStrut(5));

        JToggleButton moveButton = createToggleToolButton("move.png", "Déplacer");
        moveButton.addActionListener(e -> handleMoveTool());
        toolsGroup.add(moveButton);
        toolbar.add(moveButton);

        toolbar.add(Box.createHorizontalStrut(5));

        JToggleButton eraseButton = createToggleToolButton("delete.png", "Supprimer");
        eraseButton.addActionListener(e -> handleEraseTool());
        toolsGroup.add(eraseButton);
        toolbar.add(eraseButton);

        toolbar.add(Box.createHorizontalStrut(15));
        toolbar.addSeparator();
        toolbar.add(Box.createHorizontalStrut(10));

        JToggleButton bufferZoneButton = createToggleToolButton("buffer_zone.png", "Zone tampon");
        bufferZoneButton.addActionListener(e -> handleBufferZone());
        toolsGroup.add(bufferZoneButton);
        toolbar.add(bufferZoneButton);

        toolbar.add(Box.createHorizontalStrut(5));

        JToggleButton deadZoneButton = createToggleToolButton("dead_zone.png", "Zone interdite");
        deadZoneButton.addActionListener(e -> handleForbiddenZone());
        toolsGroup.add(deadZoneButton);
        toolbar.add(deadZoneButton);

        toolbar.add(Box.createHorizontalGlue());
        return toolbar;
    }

    private static JButton createToolButton(String iconPath, String tooltip) {
        JButton button = new JButton();
        ImageIcon icon = loadIcon(iconPath);
        if (icon != null) button.setIcon(icon);
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(45, 35));
        button.setToolTipText(tooltip);
        button.setFont(new Font("Arial", Font.PLAIN, 18));
        return button;
    }

    private static JToggleButton createToggleToolButton(String iconPath, String tooltip) {
        JToggleButton button = new JToggleButton();
        ImageIcon icon = loadIcon(iconPath);
        if (icon != null) button.setIcon(icon);
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(45, 35));
        button.setToolTipText(tooltip);
        return button;
    }

    private static ImageIcon loadIcon(String iconPath) {
        try {
            java.net.URL imgURL = App.class.getResource("/icons/" + iconPath);
            if (imgURL != null) {
                ImageIcon icon = new ImageIcon(imgURL);
                Image img = icon.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH);
                return new ImageIcon(img);
            } else {
                System.err.println("Icône introuvable: " + iconPath);
                return null;
            }
        } catch (Exception e) {
            System.err.println("Erreur lors du chargement de l'icône: " + iconPath);
            e.printStackTrace();
            return null;
        }
    }

    private static void handleDrawTool() {
        if (editorPanel != null) {
            editorPanel.setOutilActif("draw");
        }
    }

    private static void handleMoveTool() {
        if (editorPanel != null) {
            editorPanel.setOutilActif("move");
        }
    }

    private static void handleEraseTool() {
        if (editorPanel != null) {
            editorPanel.setOutilActif("delete");
        }
    }

    private static void handleBufferZone() {
        if (editorPanel != null) {
            editorPanel.setOutilActif("buffer");
        }
    }

    private static void handleForbiddenZone() {
        if (editorPanel != null) {
            editorPanel.setOutilActif("forbidden");
        }
    }

    private static void switchToEditionMode() {
        editorPanel.setMode("Édition");
        toolPanel.setEnabled(true);
    }

    private static void switchToVisualisationMode() {
        editorPanel.setMode("Visualisation");
        toolPanel.setEnabled(false);
    }

    private static void handleUndo() {}
    private static void handleRedo() {}

    private static void handleNew() {
        int reponse = JOptionPane.showConfirmDialog(
            null,
            "Voulez-vous créer un nouveau projet ? Les modifications non sauvegardées seront perdues.",
            "Nouveau projet",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );
        
        if (reponse == JOptionPane.YES_OPTION) {
            // Créer un nouveau projet avec une pièce par défaut
            Projet nouveauProjet = new Projet(new Piece(144, 96));
            controleur.chargerProjet(nouveauProjet);
            fichierCourant = null;
            
            // Mettre à jour les dimensions de la pièce dans l'EditorPanel
            editorPanel.setPieceDimensionsPouces(96, 144);
            
            // Rafraîchir l'affichage
            editorPanel.repaint();
        
        }
    }

    private static void handleOpen() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Ouvrir un projet");
        fileChooser.setFileFilter(new FileNameExtensionFilter("Fichiers HeatMyFloor (*.hmf)", "hmf"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("Fichiers JSON (*.json)", "json"));
        
        // Si un fichier est déjà ouvert, commencer dans le même répertoire
        if (fichierCourant != null) {
            fileChooser.setCurrentDirectory(fichierCourant.getParentFile());
        }
        
        int resultat = fileChooser.showOpenDialog(null);
        
        if (resultat == JFileChooser.APPROVE_OPTION) {
            File fichier = fileChooser.getSelectedFile();
            
            try {
                Projet projet = ServicePersistance.charger(fichier);
                controleur.chargerProjet(projet);
                fichierCourant = fichier;
                
                // Mettre à jour les dimensions de la pièce dans l'EditorPanel
                var vuePiece = controleur.getPiece();
                if (vuePiece != null) {
                    editorPanel.setPieceDimensionsPouces(vuePiece.getLargeur(), vuePiece.getLongueur());
                }
                
                // Rafraîchir l'affichage
                editorPanel.repaint();
                
                JOptionPane.showMessageDialog(
                    null,
                    "Projet chargé avec succès.",
                    "Information",
                    JOptionPane.INFORMATION_MESSAGE
                );
            } catch (Exception e) {
                JOptionPane.showMessageDialog(
                    null,
                    "Erreur lors du chargement du projet :\n" + e.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE
                );
                e.printStackTrace();
            }
        }
    }

    private static void handleSave() {
        if (fichierCourant != null) {
            // Sauvegarder dans le fichier courant
            try {
                Projet projet = controleur.obtenirProjet();
                ServicePersistance.sauvegarder(projet, fichierCourant);
                
                JOptionPane.showMessageDialog(
                    null,
                    "Projet sauvegardé avec succès.",
                    "Information",
                    JOptionPane.INFORMATION_MESSAGE
                );
            } catch (Exception e) {
                JOptionPane.showMessageDialog(
                    null,
                    "Erreur lors de la sauvegarde :\n" + e.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE
                );
                e.printStackTrace();
            }
        } else {
            // Demander où sauvegarder
            handleSaveAs();
        }
    }

    private static void handleSaveAs() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Sauvegarder le projet");
        fileChooser.setFileFilter(new FileNameExtensionFilter("Fichiers HeatMyFloor (*.hmf)", "hmf"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("Fichiers JSON (*.json)", "json"));
        
        // Si un fichier est déjà ouvert, commencer dans le même répertoire
        if (fichierCourant != null) {
            fileChooser.setCurrentDirectory(fichierCourant.getParentFile());
            fileChooser.setSelectedFile(fichierCourant);
        }
        
        int resultat = fileChooser.showSaveDialog(null);
        
        if (resultat == JFileChooser.APPROVE_OPTION) {
            File fichier = fileChooser.getSelectedFile();
            
            // Ajouter l'extension si elle n'est pas présente
            if (!fichier.getName().endsWith(".hmf") && !fichier.getName().endsWith(".json")) {
                fichier = new File(fichier.getParent(), fichier.getName() + ".hmf");
            }
            
            try {
                Projet projet = controleur.obtenirProjet();
                ServicePersistance.sauvegarder(projet, fichier);
                fichierCourant = fichier;
                
                JOptionPane.showMessageDialog(
                    null,
                    "Projet sauvegardé avec succès.",
                    "Information",
                    JOptionPane.INFORMATION_MESSAGE
                );
            } catch (Exception e) {
                JOptionPane.showMessageDialog(
                    null,
                    "Erreur lors de la sauvegarde :\n" + e.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE
                );
                e.printStackTrace();
            }
        }
    }

    private static void handleExportPDF() {}
}
