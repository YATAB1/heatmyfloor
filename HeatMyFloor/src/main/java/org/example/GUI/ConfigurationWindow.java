package org.example.GUI;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class ConfigurationWindow extends JFrame {
    private ConfigurationPanel configPanel;
    private Runnable onCloseCallback;
    
    public ConfigurationWindow(Frame parent) {
        super("Configuration");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(400, 300);
        setLocationRelativeTo(parent);
        setResizable(false);
        
        configPanel = new ConfigurationPanel();
        add(configPanel, BorderLayout.CENTER);
        
        // Ajouter un listener pour rafraîchir la sidebar quand on ferme la fenêtre
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (onCloseCallback != null) {
                    onCloseCallback.run();
                }
            }
        });
    }
    
    public void setOnCloseCallback(Runnable callback) {
        this.onCloseCallback = callback;
    }
    
    public void afficher() {
        setVisible(true);
    }
}

