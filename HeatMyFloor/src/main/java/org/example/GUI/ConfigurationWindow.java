package org.example.GUI;

import javax.swing.*;
import java.awt.*;

public class ConfigurationWindow extends JFrame {
    private ConfigurationPanel configPanel;
    
    public ConfigurationWindow(Frame parent) {
        super("Configuration");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(400, 300);
        setLocationRelativeTo(parent);
        setResizable(false);
        
        configPanel = new ConfigurationPanel();
        add(configPanel, BorderLayout.CENTER);
    }
    
    public void afficher() {
        setVisible(true);
    }
}

