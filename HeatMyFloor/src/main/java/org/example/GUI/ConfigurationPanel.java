package org.example.GUI;

import org.example.domain.services.OptionsApplication;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;

public class ConfigurationPanel extends JPanel {
    private ButtonGroup uniteGroup;
    private JRadioButton poucesRadio;
    private JRadioButton piedsRadio;
    private JRadioButton piedsPoucesRadio;
    
    public ConfigurationPanel() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(20, 20, 20, 20));
        
        JPanel contentPanel = createContentPanel();
        add(contentPanel, BorderLayout.CENTER);
        
        chargerOptions();
    }
    
    private JPanel createContentPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        
        JPanel unitePanel = createUnitePanel();
        panel.add(unitePanel);
        
        panel.add(Box.createVerticalGlue());
        
        return panel;
    }
    
    private JPanel createUnitePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new TitledBorder("Unités impériales"));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        uniteGroup = new ButtonGroup();
        
        poucesRadio = new JRadioButton(OptionsApplication.UniteImperiale.POUCES.getLabel());
        piedsRadio = new JRadioButton(OptionsApplication.UniteImperiale.PIEDS.getLabel());
        piedsPoucesRadio = new JRadioButton(OptionsApplication.UniteImperiale.PIEDS_POUCES.getLabel());
        
        uniteGroup.add(poucesRadio);
        uniteGroup.add(piedsRadio);
        uniteGroup.add(piedsPoucesRadio);
        
        poucesRadio.addActionListener(e -> sauvegarderOptions());
        piedsRadio.addActionListener(e -> sauvegarderOptions());
        piedsPoucesRadio.addActionListener(e -> sauvegarderOptions());
        
        panel.add(poucesRadio);
        panel.add(Box.createVerticalStrut(5));
        panel.add(piedsRadio);
        panel.add(Box.createVerticalStrut(5));
        panel.add(piedsPoucesRadio);
        
        return panel;
    }
    
    private void chargerOptions() {
        OptionsApplication.UniteImperiale unite = OptionsApplication.getUniteCourante();
        
        switch (unite) {
            case POUCES:
                poucesRadio.setSelected(true);
                break;
            case PIEDS:
                piedsRadio.setSelected(true);
                break;
            case PIEDS_POUCES:
                piedsPoucesRadio.setSelected(true);
                break;
        }
    }
    
    private void sauvegarderOptions() {
        if (poucesRadio.isSelected()) {
            OptionsApplication.setUniteCourante(OptionsApplication.UniteImperiale.POUCES);
        } else if (piedsRadio.isSelected()) {
            OptionsApplication.setUniteCourante(OptionsApplication.UniteImperiale.PIEDS);
        } else if (piedsPoucesRadio.isSelected()) {
            OptionsApplication.setUniteCourante(OptionsApplication.UniteImperiale.PIEDS_POUCES);
        }
    }
}

