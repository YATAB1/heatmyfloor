package org.example;

import com.formdev.flatlaf.FlatLightLaf;
import org.example.GUI.FormulaireAjoutMeuble;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.*;

public class App
{
    private static EditorPanel editorPanel;
    private static ToolPanel toolPanel;
    private static JToggleButton editionModeButton;
    private static JToggleButton visualisationModeButton;

    public static void main( String[] args )
    {
        FlatLightLaf.setup();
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

        editorPanel = new EditorPanel();
        toolPanel = new ToolPanel(editorPanel);
        mainPanel.add(toolPanel, BorderLayout.WEST);
        mainPanel.add(editorPanel, BorderLayout.CENTER);

        contentPanel.add(mainPanel, BorderLayout.CENTER);

        frame.add(contentPanel);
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
        if(icon != null){
            button.setIcon(icon);
        }

        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(45, 35));
        button.setToolTipText(tooltip);
        button.setFont(new Font("Arial", Font.PLAIN, 18));
        return button;
    }

    private static JToggleButton createToggleToolButton(String iconPath, String tooltip) {
        JToggleButton button = new JToggleButton();
        ImageIcon icon = loadIcon(iconPath);
        if(icon != null){
            button.setIcon(icon);
        }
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
        // TODO: Activer l'outil de dessin de fil chauffant
    }

    private static void handleMoveTool() {
        // TODO: Activer l'outil de déplacement
    }

    private static void handleEraseTool() {
        // TODO: Activer l'outil de suppression
    }

    private static void handleBufferZone() {
        // TODO: Activer l'outil de zone tampon
    }

    private static void handleForbiddenZone() {
        // TODO: Activer l'outil de zone interdite
    }

    private static void switchToEditionMode() {
        editorPanel.setMode("Édition");
        toolPanel.setEnabled(true);
    }

    private static void switchToVisualisationMode() {
        editorPanel.setMode("Visualisation");
        toolPanel.setEnabled(false);
    }

    private static void handleUndo() {
        // TODO: Implémenter l'annulation
    }

    private static void handleRedo() {
        // TODO: Implémenter le rétablissement
    }

    private static void handleNew() {
        int result = JOptionPane.showConfirmDialog(
            null,
            "Créer un nouveau projet ? Les modifications non sauvegardées seront perdues.",
            "Nouveau projet",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );

        if (result == JOptionPane.YES_OPTION) {
            // TODO: Implémenter la création d'un nouveau projet
        }
    }

    private static void handleOpen() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Ouvrir un projet");

        int result = fileChooser.showOpenDialog(null);
        if (result == JFileChooser.APPROVE_OPTION) {
            // TODO: Implémenter l'ouverture de fichier
        }
    }

    private static void handleSave() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Sauvegarder le projet");

        int result = fileChooser.showSaveDialog(null);
        if (result == JFileChooser.APPROVE_OPTION) {
            // TODO: Implémenter la sauvegarde
        }
    }

    private static void handleExportPDF() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Exporter en PDF");

        int result = fileChooser.showSaveDialog(null);
        if (result == JFileChooser.APPROVE_OPTION) {
            // TODO: Implémenter l'export PDF
        }
    }
}



class ToolPanel extends JPanel {
    private JToggleButton selectedButton;
    private EditorPanel editorPanel;

    public ToolPanel(EditorPanel editorPanel) {
        this.editorPanel = editorPanel;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setPreferredSize(new Dimension(250, 600));
        setBorder(new EmptyBorder(10, 10, 10, 10));
        setBackground(new Color(245, 245, 245));

        JLabel titleLabel = new JLabel("Outils");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(titleLabel);
        add(Box.createRigidArea(new Dimension(0, 15)));

        add(createSection("Meubles", new String[]{
            "Meuble avec drain",
            "Meuble sans drain"
        }, true));

        add(Box.createRigidArea(new Dimension(0, 10)));

        add(createSection("Thermostats", new String[]{
            "Thermostat mural",
            "Thermostat programmable"
        }, true));

        add(Box.createRigidArea(new Dimension(0, 10)));

        add(createSection("Zones", new String[]{
            "Zone tampon",
        }, false));

        add(Box.createVerticalGlue());
    }

    private JPanel createSection(String title, String[] items) {
        return createSection(title, items, false);
    }
    
    private JPanel createSection(String title, String[] items, boolean hasAddButton) {
        JPanel sectionPanel = new JPanel();
        sectionPanel.setLayout(new BoxLayout(sectionPanel, BoxLayout.Y_AXIS));
        sectionPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        sectionPanel.setMaximumSize(new Dimension(230, Integer.MAX_VALUE));
        sectionPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200)),
            title,
            TitledBorder.LEFT,
            TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 12)
        ));
        sectionPanel.setBackground(Color.WHITE);

        ButtonGroup buttonGroup = new ButtonGroup();

        for (String item : items) {
            JToggleButton button = new JToggleButton(item);
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setMaximumSize(new Dimension(220, 40));
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setMargin(new Insets(5, 10, 5, 10));
            button.setFocusPainted(false);

            button.addActionListener(e -> {
                if (button.isSelected()) {
                    selectedButton = button;
                }
            });

            buttonGroup.add(button);
            sectionPanel.add(button);
            sectionPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        }
        
        if (hasAddButton) {
            sectionPanel.add(Box.createRigidArea(new Dimension(0, 5)));
            
            String buttonText = title.equals("Meubles") ? "+ Ajouter meuble" : "+ Ajouter thermostat";
            JButton addButton = new JButton(buttonText);
            addButton.setAlignmentX(Component.LEFT_ALIGNMENT);
            addButton.setMaximumSize(new Dimension(220, 40));
            addButton.setFocusPainted(false);
            addButton.setBackground(new Color(70, 130, 180));
            addButton.setForeground(Color.WHITE);
            addButton.setFont(new Font("Arial", Font.BOLD, 12));
            addButton.addActionListener(e -> showAddDialog(title));
            
            sectionPanel.add(addButton);
            sectionPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        }

        return sectionPanel;
    }
    
    private void showAddDialog(String sectionTitle) {
        if (sectionTitle.equals("Meubles")) {
            FormulaireAjoutMeuble formulaire = new FormulaireAjoutMeuble((Frame) SwingUtilities.getWindowAncestor(this));
            String type = formulaire.showDialog();
            if (type != null) {
                editorPanel.ajouterMeuble(type);
            }
        } else {
            String itemType = "thermostat";
            JOptionPane.showMessageDialog(
                this,
                "Formulaire d'ajout de " + itemType + " (à implémenter)",
                "Nouveau " + itemType,
                JOptionPane.INFORMATION_MESSAGE
            );
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        for (Component component : getComponents()) {
            enableComponents(component, enabled);
        }
    }

    private void enableComponents(Component component, boolean enabled) {
        component.setEnabled(enabled);
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                enableComponents(child, enabled);
            }
        }
    }
}

class EditorPanel extends JPanel {
    private static final int GRID_SIZE = 20;
    private static final double POUCES_PAR_PIXEL = 1.0;
    private static final double SNAP_SIZE_POUCES = 1.0;
    private Color gridColor = new Color(220, 220, 220);
    private double zoomLevel = 1.0;
    private String currentMode = "Édition";
    private java.util.List<org.example.domain.models.meubles.Meuble> meubles;
    private org.example.domain.models.meubles.Meuble meubleEnDeplacement;
    private int offsetX, offsetY;
    private boolean enModeDrag;
    private int viewOffsetX = 0;
    private int viewOffsetY = 0;
    private int lastPanX, lastPanY;
    private boolean enModePan;
    
    private double snapToGrid(double valeur) {
        return Math.round(valeur / SNAP_SIZE_POUCES) * SNAP_SIZE_POUCES;
    }

    public EditorPanel() {
        setBackground(Color.WHITE);
        meubles = new java.util.ArrayList<>();
        enModeDrag = false;
        enModePan = false;

        addMouseWheelListener(e -> {
            if (e.isControlDown()) {
                if (e.getWheelRotation() < 0) {
                    zoomLevel *= 1.1;
                } else {
                    zoomLevel /= 1.1;
                }
                zoomLevel = Math.max(0.1, Math.min(5.0, zoomLevel));
                repaint();
            }
        });
        
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    enModePan = true;
                    lastPanX = e.getX();
                    lastPanY = e.getY();
                } else if (SwingUtilities.isLeftMouseButton(e)) {
                    double pixelsParPouce = zoomLevel * GRID_SIZE / POUCES_PAR_PIXEL;
                    double xPouces = (e.getX() - viewOffsetX) / pixelsParPouce;
                    double yPouces = (e.getY() - viewOffsetY) / pixelsParPouce;
                    
                    for (org.example.domain.models.meubles.Meuble m : meubles) {
                        if (m.contientPoint(xPouces, yPouces)) {
                            meubleEnDeplacement = m;
                            offsetX = (int) (xPouces - m.getX());
                            offsetY = (int) (yPouces - m.getY());
                            enModeDrag = true;
                            repaint();
                            break;
                        }
                    }
                }
            }
            
            @Override
            public void mouseReleased(java.awt.event.MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    enModePan = false;
                } else if (SwingUtilities.isLeftMouseButton(e)) {
                    if (meubleEnDeplacement != null && enModeDrag) {
                        enModeDrag = false;
                        meubleEnDeplacement = null;
                        repaint();
                    }
                }
            }
        });
        
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseDragged(java.awt.event.MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e) && enModePan) {
                    int dx = e.getX() - lastPanX;
                    int dy = e.getY() - lastPanY;
                    viewOffsetX += dx;
                    viewOffsetY += dy;
                    lastPanX = e.getX();
                    lastPanY = e.getY();
                    repaint();
                } else if (SwingUtilities.isLeftMouseButton(e) && meubleEnDeplacement != null && enModeDrag) {
                    double pixelsParPouce = zoomLevel * GRID_SIZE / POUCES_PAR_PIXEL;
                    double xPouces = (e.getX() - viewOffsetX) / pixelsParPouce;
                    double yPouces = (e.getY() - viewOffsetY) / pixelsParPouce;
                    double newX = snapToGrid(xPouces - offsetX);
                    double newY = snapToGrid(yPouces - offsetY);
                    meubleEnDeplacement.setX(newX);
                    meubleEnDeplacement.setY(newY);
                    repaint();
                }
            }
        });
    }

    public void ajouterMeuble(String type) {
        if (type == null) return;
        
        double[] dimensions = org.example.GUI.FormulaireAjoutMeuble.getDimensionsParDefaut(type);
        double largeur = dimensions[0];
        double longueur = dimensions[1];
        
        double pixelsParPouce = zoomLevel * GRID_SIZE / POUCES_PAR_PIXEL;
        double x = (getWidth() / 2.0) / pixelsParPouce - largeur / 2;
        double y = (getHeight() / 2.0) / pixelsParPouce - longueur / 2;
        
        x = snapToGrid(x);
        y = snapToGrid(y);
        
        org.example.domain.models.meubles.Meuble meuble = createMeuble(type, x, y, largeur, longueur, 
            org.example.domain.models.meubles.Direction.Haut);
        
        if (meuble != null) {
            meubles.add(meuble);
            repaint();
        }
    }
    
    private org.example.domain.models.meubles.Meuble createMeuble(String type, double x, double y, 
                                                                   double largeur, double longueur, 
                                                                   org.example.domain.models.meubles.Direction direction) {
        switch (type) {
            case "Armoire":
                return new org.example.domain.models.meubles.Armoire(x, y, largeur, longueur, direction);
            case "Douche":
                return new org.example.domain.models.meubles.Douche(x, y, largeur, longueur, direction);
            case "Toilette":
                return new org.example.domain.models.meubles.Toilette(x, y, largeur, longueur, direction);
            case "Bain":
                return new org.example.domain.models.meubles.Bain(x, y, largeur, longueur, direction);
            case "Vanite":
                return new org.example.domain.models.meubles.Vanite(x, y, largeur, longueur, direction);
            default:
                return null;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawGrid(g2d);
        drawMeubles(g2d);
        drawInfo(g2d);
    }
    
    private void drawMeubles(Graphics2D g2d) {
        double pixelsParPouce = zoomLevel * GRID_SIZE / POUCES_PAR_PIXEL;
        
        for (org.example.domain.models.meubles.Meuble meuble : meubles) {
            int x = (int) (meuble.getX() * pixelsParPouce) + viewOffsetX;
            int y = (int) (meuble.getY() * pixelsParPouce) + viewOffsetY;
            int largeur = (int) (meuble.getLargeur() * pixelsParPouce);
            int longueur = (int) (meuble.getLongueur() * pixelsParPouce);
            
            boolean estSelectionne = (meuble == meubleEnDeplacement);
            
            if (estSelectionne) {
                g2d.setColor(new Color(150, 200, 255));
            } else {
                g2d.setColor(new Color(100, 150, 200));
            }
            g2d.fillRect(x, y, largeur, longueur);
            
            g2d.setColor(estSelectionne ? new Color(0, 100, 200) : new Color(50, 100, 150));
            g2d.setStroke(new BasicStroke(estSelectionne ? 3 : 2));
            g2d.drawRect(x, y, largeur, longueur);
            
            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Arial", Font.PLAIN, Math.max(8, (int)(10 * zoomLevel))));
            String type = meuble.getType();
            FontMetrics fm = g2d.getFontMetrics();
            int textWidth = fm.stringWidth(type);
            int textX = x + (largeur - textWidth) / 2;
            int textY = y + longueur / 2 + fm.getAscent() / 2;
            g2d.drawString(type, textX, textY);
        }
    }

    private void drawGrid(Graphics2D g2d) {
        int width = getWidth();
        int height = getHeight();
        int gridSize = (int) (GRID_SIZE * zoomLevel);

        g2d.setColor(gridColor);
        g2d.setStroke(new BasicStroke(1));

        int startX = (viewOffsetX % gridSize + gridSize) % gridSize;
        int startY = (viewOffsetY % gridSize + gridSize) % gridSize;

        for (int x = startX; x < width; x += gridSize) {
            g2d.drawLine(x, 0, x, height);
        }

        for (int y = startY; y < height; y += gridSize) {
            g2d.drawLine(0, y, width, y);
        }
    }

    private void drawInfo(Graphics2D g2d) {
        g2d.setColor(Color.DARK_GRAY);
        g2d.setFont(new Font("Arial", Font.PLAIN, 12));
        g2d.drawString("Mode: " + currentMode, 10, 20);
        g2d.drawString("Zoom: " + String.format("%.0f%%", zoomLevel * 100), 10, 40);
        g2d.drawString("Ctrl + Molette pour zoomer", 10, 60);
    }

    public void setMode(String mode) {
        this.currentMode = mode;
        repaint();
    }
}
