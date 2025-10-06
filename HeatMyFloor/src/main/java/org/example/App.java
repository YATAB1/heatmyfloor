package org.example;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;

/**
 * Hello world!
 *
 */
public class App 
{
    public static void main( String[] args )
    {
        FlatLightLaf.setup();

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("My Swing App");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(400, 300);
            frame.setLocationRelativeTo(null);

            JPanel panel = new JPanel();
            JLabel label = new JLabel("Hello, Swing!");
            JButton button = new JButton("Click Me!");

            panel.add(label);
            panel.add(button);
            frame.add(panel);

            frame.setVisible(true);
        });
    }
}
