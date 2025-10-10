package org.example;

import com.formdev.flatlaf.FlatLightLaf;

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

        toolPanel = new ToolPanel();
        mainPanel.add(toolPanel, BorderLayout.WEST);

        editorPanel = new EditorPanel();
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

        JButton undoButton = new JButton("↶ Annuler");
        undoButton.setFocusPainted(false);
        undoButton.setPreferredSize(new Dimension(100, 35));
        undoButton.addActionListener(e -> handleUndo());
        toolbar.add(undoButton);

        toolbar.add(Box.createHorizontalStrut(5));

        JButton redoButton = new JButton("↷ Refaire");
        redoButton.setFocusPainted(false);
        redoButton.setPreferredSize(new Dimension(100, 35));
        redoButton.addActionListener(e -> handleRedo());
        toolbar.add(redoButton);

        toolbar.add(Box.createHorizontalGlue());

        return toolbar;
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

    public ToolPanel() {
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
            "Canapé",
            "Lit",
            "Chaise",
            "Meuble avec drain",
            "Meuble sans drain"
        }));

        add(Box.createRigidArea(new Dimension(0, 10)));

        add(createSection("Thermostats", new String[]{
            "Thermostat mural",
            "Thermostat programmable"
        }));

        add(Box.createRigidArea(new Dimension(0, 10)));

        add(createSection("Zones", new String[]{
            "Zone interdite",
            "Zone tampon",
            "Élément chauffant"
        }));

        add(Box.createVerticalGlue());
    }

    private JPanel createSection(String title, String[] items) {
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

        return sectionPanel;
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
    private Color gridColor = new Color(220, 220, 220);
    private double zoomLevel = 1.0;
    private String currentMode = "Édition";

    public EditorPanel() {
        setBackground(Color.WHITE);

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
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawGrid(g2d);
        drawInfo(g2d);
    }

    private void drawGrid(Graphics2D g2d) {
        int width = getWidth();
        int height = getHeight();
        int gridSize = (int) (GRID_SIZE * zoomLevel);

        g2d.setColor(gridColor);
        g2d.setStroke(new BasicStroke(1));

        for (int x = 0; x < width; x += gridSize) {
            g2d.drawLine(x, 0, x, height);
        }

        for (int y = 0; y < height; y += gridSize) {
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
