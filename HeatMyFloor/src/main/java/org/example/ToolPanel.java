package org.example;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;

public class ToolPanel extends JPanel {
    private JToggleButton selectedButton;
    private final EditorPanel editorPanel;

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

        add(createPieceSection());
        add(Box.createRigidArea(new Dimension(0, 10)));

        add(createSection("Meubles", new String[]{
                "Meuble avec drain", "Meuble sans drain"
        }, true));
        add(Box.createRigidArea(new Dimension(0, 10)));

        add(createSection("Thermostats", new String[]{
                "Thermostat mural", "Thermostat programmable"
        }, true));
        add(Box.createRigidArea(new Dimension(0, 10)));

        add(createSection("Zones", new String[]{ "Zone tampon" }, false));
        add(Box.createVerticalGlue());
    }

    private JPanel createPieceSection() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(230, Integer.MAX_VALUE));
        p.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                "Pièce (pouces)", TitledBorder.LEFT, TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 12)
        ));
        p.setBackground(Color.WHITE);

        JPanel rowW = new JPanel(new BorderLayout());
        rowW.setOpaque(false);
        JLabel lw = new JLabel("Largeur");
        lw.setBorder(new EmptyBorder(2, 8, 2, 8));
        final JSpinner spW = new JSpinner(new SpinnerNumberModel(
                editorPanel.getPieceLargeurPouces(), 12.0, 2000.0, 1.0));
        spW.addChangeListener(e -> {
            double w = ((Number) spW.getValue()).doubleValue();
            editorPanel.setPieceDimensionsPouces(w, editorPanel.getPieceLongueurPouces());
        });
        rowW.add(lw, BorderLayout.WEST);
        rowW.add(spW, BorderLayout.EAST);

        JPanel rowL = new JPanel(new BorderLayout());
        rowL.setOpaque(false);
        JLabel ll = new JLabel("Longueur");
        ll.setBorder(new EmptyBorder(2, 8, 2, 8));
        final JSpinner spL = new JSpinner(new SpinnerNumberModel(
                editorPanel.getPieceLongueurPouces(), 12.0, 2000.0, 1.0));
        spL.addChangeListener(e -> {
            double l = ((Number) spL.getValue()).doubleValue();
            editorPanel.setPieceDimensionsPouces(editorPanel.getPieceLargeurPouces(), l);
        });
        rowL.add(ll, BorderLayout.WEST);
        rowL.add(spL, BorderLayout.EAST);

        p.add(rowW);
        p.add(Box.createRigidArea(new Dimension(0, 6)));
        p.add(rowL);
        return p;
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
                title, TitledBorder.LEFT, TitledBorder.TOP,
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
            button.addActionListener(e -> { if (button.isSelected()) selectedButton = button; });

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
        if ("Meubles".equals(sectionTitle)) {
            org.example.GUI.FormulaireAjoutMeuble f =
                    new org.example.GUI.FormulaireAjoutMeuble(
                            (Frame) SwingUtilities.getWindowAncestor(this));
            String type = f.showDialog();
            if (type != null) editorPanel.ajouterMeuble(type);
        } else {
            JOptionPane.showMessageDialog(
                    this, "Formulaire d'ajout de thermostat (à implémenter)",
                    "Nouveau thermostat", JOptionPane.INFORMATION_MESSAGE
            );
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        for (Component component : getComponents()) enableComponents(component, enabled);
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
