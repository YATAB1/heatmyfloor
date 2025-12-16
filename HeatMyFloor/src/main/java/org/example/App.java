package org.example;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.piece.Piece;
import org.example.domain.models.projet.Projet;
import org.example.domain.services.GestionnaireAnnulation;
import org.example.domain.services.ServicePersistance;
import org.example.domain.services.SelectionService;
import org.example.GUI.StartupWindow;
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
    private static SidePropertiesPanel sidePropertiesPanel;
    private static JToggleButton visualisationModeButton;

    private static JLabel filInfoLabel;

    private static GestionnaireAnnulation gestionnaireAnnulation;
    static ControleurHeatMyFloor controleur;
    private static SelectionService selectionService;
    private static File fichierCourant;
    private static JFrame mainFrame;

    private static ButtonGroup toolsGroup;
    private static JToggleButton drawButton;

    static FilPanel filPanel;




    public static void main(String[] args) {
        SwingUtilities.invokeLater(App::startup);
    }

    private static void startup() {
        // Créer la fenêtre principale d'abord
        mainFrame = new JFrame("HeatMyFloor - Éditeur de planchers chauffants");
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // Configuration de la taille de la fenêtre
        mainFrame.setSize(1400, 900);
        mainFrame.setMinimumSize(new Dimension(800, 600));
        mainFrame.setLocationRelativeTo(null);
        mainFrame.setExtendedState(JFrame.MAXIMIZED_BOTH);

        JMenuBar menuBar = createMenuBar();
        mainFrame.setJMenuBar(menuBar);

        JPanel contentPanel = new JPanel(new BorderLayout());

        JToolBar toolbar = createToolBar();
        contentPanel.add(toolbar, BorderLayout.NORTH);

        // === Contrôleur de domaine ===
        controleur = new ControleurHeatMyFloor();
        SelectionService selectionService = new SelectionService();
        selectionService = new SelectionService();
        gestionnaireAnnulation = new GestionnaireAnnulation();

        // Panneau d'édition (centre)
        editorPanel = new EditorPanel(controleur, selectionService, gestionnaireAnnulation);

        // === Barre de statut (coordonnées souris) ===
        JLabel coordLabel = new JLabel("x: -, y: -");
        coordLabel.setBorder(new EmptyBorder(2, 6, 2, 6));   // un peu de marge interne
        JPanel coordPanel = new JPanel(new BorderLayout());
        coordPanel.add(coordLabel, BorderLayout.CENTER);
        coordPanel.setBorder(BorderFactory.createLineBorder(new Color(180, 180, 180)));
        coordPanel.setOpaque(true);
        coordPanel.setBackground(Color.GRAY);

        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(200, 200, 200))); // petite ligne grise en haut
        statusBar.add(coordLabel, BorderLayout.WEST);


        // === Label d'info pour le fil (en haut du mainPanel) ===
        JLabel filInfoLabel = new JLabel("Aucun fil défini");
        filInfoLabel.setBorder(new EmptyBorder(4, 8, 4, 8));

        // === Fil Panel ===
        filPanel = new FilPanel(controleur, editorPanel, filInfoLabel, gestionnaireAnnulation);
        statusBar.add(filPanel, BorderLayout.CENTER);
        statusBar.add(filInfoLabel, BorderLayout.EAST);


        contentPanel.add(statusBar, BorderLayout.SOUTH);

        editorPanel.setCoordLabel(coordLabel);

        // Panneau d'outils (gauche)
        toolPanel = new ToolPanel(editorPanel,controleur);

        // Panneau de droite (infos de sélection)
        sidePropertiesPanel = new SidePropertiesPanel(selectionService, controleur,editorPanel,gestionnaireAnnulation);

        // Écouter les changements de sélection de point pour mettre à jour la sidebar
        editorPanel.addPointSelectionListener(() -> sidePropertiesPanel.mettreÀJourPointSélectionné());

        JPanel mainPanel = new JPanel(new BorderLayout());
        //mainPanel.add(filInfoLabel, BorderLayout.NORTH);
        mainPanel.add(toolPanel, BorderLayout.WEST);
        mainPanel.add(editorPanel, BorderLayout.CENTER);
        mainPanel.add(sidePropertiesPanel, BorderLayout.EAST);
        contentPanel.add(mainPanel, BorderLayout.CENTER);

        mainFrame.add(contentPanel);
        mainFrame.setVisible(true);

        // Afficher la fenêtre de démarrage par-dessus la fenêtre principale
        StartupWindow startupWindow = new StartupWindow(mainFrame);
        StartupWindow.StartupResult result = startupWindow.showDialog();

        // Traiter le résultat de la fenêtre de démarrage
        if (result == StartupWindow.StartupResult.CANCEL) {
            System.exit(0);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            if (result == StartupWindow.StartupResult.CREATE_REGULAR) {
                // Créer une pièce régulière
                double longueur = startupWindow.getLongueurPouces();
                double largeur = startupWindow.getLargeurPouces();
                Projet nouveauProjet = new Projet(new Piece(longueur, largeur));
                controleur.chargerProjet(nouveauProjet);
                fichierCourant = null;
                mettreAJourTitreFenetre();
                editorPanel.setPieceDimensionsPouces(largeur, longueur);
            } else if (result == StartupWindow.StartupResult.CREATE_IRREGULAR) {
                // Créer une pièce irrégulière
                java.util.List<org.example.domain.models.piece.Point> sommets = startupWindow.getSommetsIrreguliers();
                if (sommets != null && sommets.size() >= 3) {
                    // Mode dialogue : utiliser les sommets du dialogue
                    editorPanel.nouvellePieceIrreguliere(sommets);
                    fichierCourant = null;
                } else {
                    // Mode interactif : activer le mode création
                    editorPanel.activerModeCreationPieceIrreguliere();
                    fichierCourant = null;
                }
                mettreAJourTitreFenetre();
            } else if (result == StartupWindow.StartupResult.OPEN_EXISTING) {
                // Ouvrir un fichier existant
                handleOpen();
            }

            // Centrer la vue sur la pièce
            if (editorPanel != null) {
                editorPanel.centrerVue();
            }
        });
    }

    private static JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("Fichier");
        fileMenu.setMnemonic(KeyEvent.VK_F);

        // Menu "Nouveau" avec sous-menu
        JMenu newMenu = new JMenu("Nouveau");
        newMenu.setMnemonic(KeyEvent.VK_N);

        newMenu.addSeparator();

        JMenuItem createRegularRoomItem = new JMenuItem("Pièce rectangulaire");
        createRegularRoomItem.addActionListener(e -> handleCreateRegularRoom());
        newMenu.add(createRegularRoomItem);

        JMenuItem createIrregularRoomItem = new JMenuItem("Pièce irrégulière");
        createIrregularRoomItem.addActionListener(e -> handleCreateIrregularRoom());
        newMenu.add(createIrregularRoomItem);

        fileMenu.add(newMenu);

        fileMenu.addSeparator();

        JMenuItem openItem = new JMenuItem("Ouvrir");
        openItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
        openItem.addActionListener(e -> handleOpen());
        fileMenu.add(openItem);

        fileMenu.addSeparator();

        JMenuItem saveItem = new JMenuItem("Enregistrer");
        saveItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
        saveItem.addActionListener(e -> handleSave());
        fileMenu.add(saveItem);

        JMenuItem saveAsItem = new JMenuItem("Enregistrer sous..");
        saveAsItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK));
        saveAsItem.addActionListener(e -> handleSaveAs());
        fileMenu.add(saveAsItem);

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
        org.example.GUI.ConfigurationWindow configWindow = new org.example.GUI.ConfigurationWindow(mainFrame);
        // Rafraîchir la sidebar quand on ferme la fenêtre de configuration
        configWindow.setOnCloseCallback(() -> {
            if (sidePropertiesPanel != null) {
                // Rafraîchir l'affichage de la sélection courante
                Object selection = selectionService != null ? selectionService.getSelectionCourante() : null;
                if (selection != null) {
                    sidePropertiesPanel.onSelectionChanged(selection);
                }
            }
        });
        configWindow.afficher();
    }

    /**
     * Met à jour le titre de la fenêtre principale avec le nom du fichier courant.
     */
    private static void mettreAJourTitreFenetre() {
        if (mainFrame == null) return;

        String titreBase = "HeatMyFloor - Éditeur de planchers chauffants";
        if (fichierCourant != null) {
            String nomFichier = fichierCourant.getName();
            mainFrame.setTitle(titreBase + " - " + nomFichier);
        } else {
            mainFrame.setTitle(titreBase);
        }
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

        JToggleButton editionModeButton = new JToggleButton("✎ Édition");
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
        JButton modifyVertexButton = new JButton("Modifier sommet");
        modifyVertexButton.setFocusPainted(false);
        modifyVertexButton.setPreferredSize(new Dimension(130, 35));
        modifyVertexButton.addActionListener(e -> handleModifyVertex());
        toolbar.add(modifyVertexButton);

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
        if (editorPanel == null) return;

        if (EditorPanel.OUTIL_FIL.equals(editorPanel.getOutilActif())) {
            // 2ᵉ clic → on désactive le fil
            editorPanel.setOutilActif("");
            toolsGroup.clearSelection();

            if (filPanel != null) {
                filPanel.showPanel(false);
                filPanel.getParent().revalidate();
                filPanel.getParent().repaint();
            }
        } else {
            // 1er clic → on active le fil
            editorPanel.setOutilActif(EditorPanel.OUTIL_FIL);

            if (filPanel != null) {
                filPanel.showPanel(true);
                filPanel.getParent().revalidate();
                filPanel.getParent().repaint();
            }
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
            // Synchroniser le handler avec la pièce réelle après undo
            if (editorPanel != null) {
                editorPanel.synchroniserHandlerAvecPiece();
                editorPanel.repaint();
            }
        }
    }

    private static void handleRedo() {
        if (gestionnaireAnnulation != null && gestionnaireAnnulation.peutRetablir()) {
            gestionnaireAnnulation.retablir();
            // Synchroniser le handler avec la pièce réelle après redo
            if (editorPanel != null) {
                editorPanel.synchroniserHandlerAvecPiece();
                editorPanel.repaint();
            }
        }
    }

    private static void handleOpen() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Ouvrir un projet");
        // Mettre .hmf en premier pour qu'il soit le filtre par défaut
        fileChooser.setFileFilter(new FileNameExtensionFilter("Fichiers HeatMyFloor (*.hmf)", "hmf"));
        fileChooser.addChoosableFileFilter(new FileNameExtensionFilter("Fichiers JSON (*.json)", "json"));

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
                mettreAJourTitreFenetre();

                // Initialiser l'affichage de la pièce (gère rectangulaire et irrégulière)
                editorPanel.initialiserAffichagePiece();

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
                mettreAJourTitreFenetre();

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

            // Déterminer l'extension selon le filtre sélectionné
            javax.swing.filechooser.FileFilter filtreSelectionne = fileChooser.getFileFilter();
            String extension = ".hmf"; // par défaut
            if (filtreSelectionne instanceof FileNameExtensionFilter) {
                FileNameExtensionFilter filter = (FileNameExtensionFilter) filtreSelectionne;
                String[] extensions = filter.getExtensions();
                if (extensions.length > 0) {
                    extension = "." + extensions[0];
                }
            }

            // Ajouter l'extension si elle n'est pas présente
            if (!fichier.getName().endsWith(".hmf") && !fichier.getName().endsWith(".json")) {
                fichier = new File(fichier.getParent(), fichier.getName() + extension);
            } else {
                // Si l'extension existe mais ne correspond pas au filtre, la remplacer
                String nomFichier = fichier.getName();
                if (nomFichier.endsWith(".hmf") && extension.equals(".json")) {
                    fichier = new File(fichier.getParent(),
                        nomFichier.substring(0, nomFichier.length() - 4) + ".json");
                } else if (nomFichier.endsWith(".json") && extension.equals(".hmf")) {
                    fichier = new File(fichier.getParent(),
                        nomFichier.substring(0, nomFichier.length() - 5) + ".hmf");
                }
            }

            try {
                Projet projet = controleur.obtenirProjet();
                ServicePersistance.sauvegarder(projet, fichier);
                fichierCourant = fichier;
                mettreAJourTitreFenetre();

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

    /**
     * Gère la création d'une pièce régulière via le menu.
     */
    private static void handleCreateRegularRoom() {
        if (editorPanel == null || controleur == null) return;

        // Créer un dialogue pour demander les dimensions
        JDialog dialog = new JDialog(mainFrame, "Pièce rectangulaire", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(350, 200);
        dialog.setLocationRelativeTo(mainFrame);

        JPanel contentPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        // Longueur
        gbc.gridx = 0;
        gbc.gridy = 0;
        contentPanel.add(new JLabel("Longueur (X):"), gbc);
        gbc.gridx = 1;
        JSpinner spLongVal = new JSpinner(new SpinnerNumberModel(12.0, 1.0, 500.0, 0.5));
        contentPanel.add(spLongVal, gbc);
        gbc.gridx = 2;
        JComboBox<String> cbLongUnit = new JComboBox<>(new String[]{"Pouces", "Pieds"});
        cbLongUnit.setSelectedItem("Pieds");
        contentPanel.add(cbLongUnit, gbc);

        // Largeur
        gbc.gridx = 0;
        gbc.gridy = 1;
        contentPanel.add(new JLabel("Largeur (Y):"), gbc);
        gbc.gridx = 1;
        JSpinner spLargVal = new JSpinner(new SpinnerNumberModel(8.0, 1.0, 500.0, 0.5));
        contentPanel.add(spLargVal, gbc);
        gbc.gridx = 2;
        JComboBox<String> cbLargUnit = new JComboBox<>(new String[]{"Pouces", "Pieds"});
        cbLargUnit.setSelectedItem("Pieds");
        contentPanel.add(cbLargUnit, gbc);

        // Boutons
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton okButton = new JButton("Créer");
        JButton cancelButton = new JButton("Annuler");
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        dialog.add(contentPanel, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        okButton.addActionListener(e -> {
            double longVal = ((Number) spLongVal.getValue()).doubleValue();
            double largVal = ((Number) spLargVal.getValue()).doubleValue();
            String longUnit = (String) cbLongUnit.getSelectedItem();
            String largUnit = (String) cbLargUnit.getSelectedItem();

            double longueurFt = toFeet(longVal, longUnit);
            double largeurFt = toFeet(largVal, largUnit);

            if (longueurFt <= 0 || largeurFt <= 0) {
                JOptionPane.showMessageDialog(
                        dialog,
                        "Les dimensions doivent être > 0.",
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }

            editorPanel.nouvellePieceRectangulairePieds(longueurFt, largeurFt);
            fichierCourant = null;
            mettreAJourTitreFenetre();
            dialog.dispose();
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        dialog.setVisible(true);
    }

    /**
     * Gère la création d'une pièce irrégulière via le menu.
     */
    private static void handleCreateIrregularRoom() {
        if (editorPanel == null) return;

        int reponse = JOptionPane.showConfirmDialog(
                mainFrame,
                "La création d'une nouvelle pièce irrégulière effacera tous les meubles et éléments chauffants actuels.\n" +
                "Voulez-vous continuer ?",
                "Pièce irrégulière",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (reponse == JOptionPane.YES_OPTION) {
            editorPanel.activerModeCreationPieceIrreguliere();
            fichierCourant = null;
            mettreAJourTitreFenetre();
        }
    }

    /**
     * Gère le bouton "Modifier sommet" dans la barre d'outils.
     */
    private static void handleModifyVertex() {
        if (editorPanel == null || controleur == null) return;

        // Vérifier qu'une pièce est sélectionnée
        org.example.domain.vue.IVuePiece piece = controleur.getPiece();
        if (piece == null) {
            JOptionPane.showMessageDialog(
                    mainFrame,
                    "Aucune pièce sélectionnée.",
                    "Édition des sommets",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        // Vérifier que c'est une pièce irrégulière
        org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
        if (forme != org.example.domain.models.piece.FormePiece.IRREGULIERE) {
            JOptionPane.showMessageDialog(
                    mainFrame,
                    "L'édition des sommets n'est disponible que pour les pièces irrégulières.",
                    "Information",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        // Activer le mode édition
        editorPanel.activerModeEditionPieceIrreguliere();
    }

    /**
     * Convertit une valeur en pieds selon l'unité.
     */
    private static double toFeet(double value, String unit) {
        switch (unit) {
            case "Pouces":
                return value / 12.0;
            case "Pieds":
            default:
                return value;
        }
    }


}
