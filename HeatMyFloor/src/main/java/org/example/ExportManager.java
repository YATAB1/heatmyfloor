package org.example;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;

/**
 * Gestionnaire d'export pour les composants Swing.
 * Permet d'exporter le contenu d'un JComponent en PNG.
 */
public class ExportManager {
    
    /**
     * Exporte le contenu d'un composant en fichier PNG.
     * @param component Le composant à exporter
     * @param file Le fichier de destination
     * @throws IOException Si une erreur survient lors de l'écriture
     */
    public static void exportAsPng(JComponent component, File file) throws IOException {
        int w = component.getWidth();
        int h = component.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(component.getBackground());
        g2.fillRect(0, 0, w, h);

        component.printAll(g2);

        g2.dispose();

        ImageIO.write(image, "png", file);
    }
}

