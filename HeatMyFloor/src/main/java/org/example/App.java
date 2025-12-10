package org.example;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.piece.Piece;
import org.example.domain.models.projet.Projet;
import org.example.domain.services.GestionnaireAnnulation;
import org.example.domain.services.ServicePersistance;
import org.example.domain.services.SelectionService;
import javax.swing.JPopupMenu;
import javax.swing.JMenuItem;

import javax.swing.*;
import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.File;
import java.io.IOException;



public class App {
    private static EditorPanel editorPanel;
    private static ToolPanel toolPanel;
    private static JToggleButton editionModeButton;
    private static JToggleButton visualisationModeButton;
    private static JButton deleteFilButton;

    private static JLabel filInfoLabel;

    private static GestionnaireAnnulation gestionnaireAnnulation;
    private static ControleurHeatMyFloor controleur;
    private static File fichierCourant;

    private static ButtonGroup toolsGroup;
    private static JToggleButton drawButton;



    public static void main(String[] args) {
        SwingUtilities.invokeLater(App::startup);
    }

    private static void startup() {
        JFrame frame = new JFrame("HeatMyFloor - Éditeur de planchers chauffants");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Configuration de la taille de la fenêtre
        frame.setSize(1400, 900);
        frame.setMinimumSize(new Dimension(800, 600));
        frame.setLocationRelativeTo(null);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);

        JMenuBar menuBar = createMenuBar();
        frame.setJMenuBar(menuBar);

        JPanel contentPanel = new JPanel(new BorderLayout());

        JToolBar toolbar = createToolBar();
        contentPanel.add(toolbar, BorderLayout.NORTH);

        // === Barre de statut (coordonnées souris) ===
        JLabel coordLabel = new JLabel("x: -, y: -");
        coordLabel.setBorder(new EmptyBorder(2, 8, 2, 8));

        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.add(coordLabel, BorderLayout.WEST);

        contentPanel.add(statusBar, BorderLayout.SOUTH);

        // === Contrôleur de domaine ===
        controleur = new ControleurHeatMyFloor();

        // Service de sélection (une seule instance)
        SelectionService selectionService = new SelectionService();

        gestionnaireAnnulation = new GestionnaireAnnulation();


        // Panneau d'édition (centre)
        editorPanel = new EditorPanel(controleur, selectionService, gestionnaireAnnulation);
        editorPanel.setCoordLabel(coordLabel);

        // Panneau d'outils (gauche)
        toolPanel = new ToolPanel(editorPanel);

        // Panneau de droite (infos de sélection)
        SidePropertiesPanel sidePropertiesPanel = new SidePropertiesPanel(selectionService, controleur,editorPanel,gestionnaireAnnulation);

        JPanel mainPanel = new JPanel(new BorderLayout());


        filInfoLabel = new JLabel("Aucun fil défini");
        filInfoLabel.setBorder(new EmptyBorder(4, 8, 4, 8));
        mainPanel.add(filInfoLabel, BorderLayout.NORTH);
        mainPanel.add(toolPanel, BorderLayout.WEST);
        mainPanel.add(editorPanel, BorderLayout.CENTER);
        mainPanel.add(sidePropertiesPanel, BorderLayout.EAST);
        contentPanel.add(mainPanel, BorderLayout.CENTER);

        frame.add(contentPanel);
        frame.setVisible(true);

        // Centrer la vue sur la pièce après que la fenêtre soit visible
        SwingUtilities.invokeLater(() -> {
            if (editorPanel != null) {
                editorPanel.centrerVue();
            }
        });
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

        fileMenu.addSeparator();

        JMenuItem exportPdfItem = new JMenuItem("Exporter en PDF");
        exportPdfItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK));
        exportPdfItem.addActionListener(e -> handleExportPDF());
        fileMenu.add(exportPdfItem);

        fileMenu.addSeparator();
        JMenuItem exportPngItem = new JMenuItem("Exporter en PNG");
        exportPngItem.setAccelerator(
                KeyStroke.getKeyStroke(KeyEvent.VK_P,
                        InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
        exportPngItem.addActionListener(e -> handleExportPNG());
        fileMenu.add(exportPngItem);
        fileMenu.addSeparator();


        JMenuItem exitItem = new JMenuItem("Quitter");
        exitItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        exitItem.addActionListener(e -> System.exit(0));
        fileMenu.add(exitItem);

        menuBar.add(fileMenu);

        JMenu optionsMenu = createOptionsMenu();
        menuBar.add(optionsMenu);

        return menuBar;
    }

    private static JMenu createOptionsMenu() {
        JMenu optionsMenu = new JMenu("Options");
        optionsMenu.setMnemonic(KeyEvent.VK_O);

        JMenuItem configItem = new JMenuItem("Configuration");
        configItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
        configItem.addActionListener(e -> handleConfiguration());
        optionsMenu.add(configItem);

        return optionsMenu;
    }

    private static void handleConfiguration() {
        JFrame parentFrame = (JFrame) SwingUtilities.getWindowAncestor(editorPanel);
        org.example.GUI.ConfigurationWindow configWindow = new org.example.GUI.ConfigurationWindow(parentFrame);
        configWindow.afficher();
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

        editionModeButton = new JToggleButton("✎ Édition");
        editionModeButton.setSelected(true);
        editionModeButton.setFocusPainted(false);
        editionModeButton.setPreferredSize(new Dimension(100, 35));
        editionModeButton.addActionListener(e -> switchToEditionMode());
        modeGroup.add(editionModeButton);
        toolbar.add(editionModeButton);

        toolbar.add(Box.createHorizontalStrut(5));

        visualisationModeButton = new JToggleButton("👁 Visualisation");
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

        //ButtonGroup toolsGroup = new ButtonGroup();
        toolsGroup = new ButtonGroup();
        //JToggleButton drawButton = createToggleToolButton("draw.png", "Dessiner fil chauffant");
        drawButton = createToggleToolButton("draw.png", "Dessiner fil chauffant");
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

        // --- Séparateur avant le menu "Fil" ---
        toolbar.add(Box.createHorizontalStrut(15));
        toolbar.addSeparator();
        toolbar.add(Box.createHorizontalStrut(10));

        // Bouton "Fil" façon onglet Word
        JButton filButton = new JButton("Fil");
        filButton.setFocusPainted(false);
        filButton.setPreferredSize(new Dimension(80, 35));
        filButton.setFont(new Font("Arial", Font.BOLD, 12));
        filButton.setToolTipText("Options du fil chauffant");

        // Petit menu qui s'ouvre sous le bouton
        JPopupMenu filMenu = createFilMenu();

        filButton.addActionListener(e -> {
            Component c = (Component) e.getSource();
            filMenu.show(c, 0, c.getHeight());
        });

        toolbar.add(filButton);

        toolbar.add(Box.createHorizontalGlue());
        return toolbar;
    }

    // --- actions (stubs) ---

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
        if (editorPanel == null || drawButton == null) return;

        // Si on est déjà en mode "draw" → on sort du mode dessin
        if ("draw".equals(editorPanel.getOutilActif())) {
            editorPanel.setOutilActif(null);
            editorPanel.setCursor(Cursor.getDefaultCursor());

            if (toolsGroup != null) {
                toolsGroup.clearSelection();   // aucun bouton sélectionné
            } else {
                drawButton.setSelected(false);
            }
        } else {
            // Sinon, on entre en mode dessin
            editorPanel.setOutilActif("draw");
            editorPanel.setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            drawButton.setSelected(true);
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
        if (editorPanel != null) {
            editorPanel.setMode("Édition");
            toolPanel.setEnabled(true);
        }
    }

    private static void switchToVisualisationMode() {
        if (editorPanel != null) {
            editorPanel.setMode("Visualisation");
            toolPanel.setEnabled(false);
        }
    }

    private static void handleUndo() {
        if (gestionnaireAnnulation != null && gestionnaireAnnulation.peutAnnuler()) {
            gestionnaireAnnulation.annuler();
            if (editorPanel != null) editorPanel.repaint();
        }
    }

    private static void handleRedo() {
        if (gestionnaireAnnulation != null && gestionnaireAnnulation.peutRetablir()) {
            gestionnaireAnnulation.retablir();
            if (editorPanel != null) editorPanel.repaint();
        }
    }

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

    private static void handleExportPDF() {
        if (editorPanel == null) {
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Exporter le plancher en PDF");
        chooser.setSelectedFile(new File("plancher.pdf"));

        int result = chooser.showSaveDialog(editorPanel);
        if (result != JFileChooser.APPROVE_OPTION) {
            return; // l'utilisateur a annulé
        }

        File file = chooser.getSelectedFile();
        // S'assurer qu'il y a bien l'extension .pdf
        String name = file.getName().toLowerCase();
        if (!name.endsWith(".pdf")) {
            file = new File(file.getParentFile(), file.getName() + ".pdf");
        }

            try {
            editorPanel.exportAsPdf(file);
            JOptionPane.showMessageDialog(
                    editorPanel,
                    "Export PDF réussi :\n" + file.getAbsolutePath(),
                    "Export PDF",
                        JOptionPane.INFORMATION_MESSAGE
                );
        } catch (IOException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(
                    editorPanel,
                    "Erreur lors de l'export PDF :\n" + ex.getMessage(),
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE
                );
        }
    }

    private static void handleExportPNG() {
        if (editorPanel == null) {
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Exporter le plancher en PNG");
        chooser.setSelectedFile(new File("plancher.png"));

        int result = chooser.showSaveDialog(editorPanel);
        if (result != JFileChooser.APPROVE_OPTION) {
            return; // l'utilisateur a annulé
        }

        File file = chooser.getSelectedFile();
        // S'assurer qu'il y a bien l'extension .png
        String name = file.getName().toLowerCase();
        if (!name.endsWith(".png")) {
            file = new File(file.getParentFile(), file.getName() + ".png");
        }

        try {
            editorPanel.exportAsPng(file);
            JOptionPane.showMessageDialog(
                    editorPanel,
                    "Export PNG réussi :\n" + file.getAbsolutePath(),
                    "Export PNG",
                        JOptionPane.INFORMATION_MESSAGE
                );
        } catch (IOException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(
                    editorPanel,
                    "Erreur lors de l'export PNG :\n" + ex.getMessage(),
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE
                );
        }
    }
    // Menu qui apparaît quand on clique sur le bouton "Fil"
    private static JPopupMenu createFilMenu() {
        JPopupMenu menu = new JPopupMenu();

        // 1) Infos du fil (pour l'instant, simple popup)
        JMenuItem infoItem = new JMenuItem("Infos du fil");
        infoItem.addActionListener(e -> {
            if (controleur != null && controleur.aUnFil()) {
                double longueur = controleur.getFil().getLongueurTotalePouces();
                JOptionPane.showMessageDialog(
                        null,
                        String.format("Longueur du fil : %.2f pouces", longueur),
                        "Fil chauffant",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                JOptionPane.showMessageDialog(
                        null,
                        "Aucun fil n'est défini pour l'instant.",
                        "Fil chauffant",
                        JOptionPane.INFORMATION_MESSAGE
                );
            }
        });
        menu.add(infoItem);

        // 2) Supprimer le fil
        JMenuItem deleteItem = new JMenuItem("Supprimer le fil");
        deleteItem.addActionListener(e -> {
            if (controleur != null) {
                controleur.supprimerFil();
            }
            if (editorPanel != null) {
                editorPanel.repaint();
            }
        });
        menu.add(deleteItem);
        // 3) Générer un fil de TEST (ligne simple pour démo)
        JMenuItem testItem = new JMenuItem("Générer un fil de test");
        testItem.addActionListener(e -> {

            if (editorPanel != null) {
                editorPanel.repaint();
            }
            if (filInfoLabel != null && controleur != null && controleur.aUnFil()) {
                double longueur = controleur.getFil().getLongueurTotalePouces();
                filInfoLabel.setText(
                        String.format("Fil TEST : %.2f pouces de longueur", longueur)
                );
            }
        });
        menu.add(testItem);

        return menu;
    }
}
