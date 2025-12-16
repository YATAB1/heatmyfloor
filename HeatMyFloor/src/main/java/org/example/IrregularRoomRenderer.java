package org.example;

import org.example.domain.models.piece.Point;

import java.awt.*;
import java.awt.geom.*;
import java.util.List;

/**
 * Renderer pour dessiner la création de pièce irrégulière.
 * Gère uniquement le rendu visuel, pas la logique.
 */
public class IrregularRoomRenderer {
    private final IrregularRoomCreationHandler handler;
    
    public IrregularRoomRenderer(IrregularRoomCreationHandler handler) {
        this.handler = handler;
    }
    
    /**
     * Dessine la création de pièce irrégulière en cours.
     * @param g2 Graphics2D pour le dessin
     * @param viewOffsetX offset X de la vue en pixels
     * @param viewOffsetY offset Y de la vue en pixels
     * @param pixelsParPouce nombre de pixels par pouce
     */
    public void render(Graphics2D g2, int viewOffsetX, int viewOffsetY, double pixelsParPouce) {
        if (!handler.isActive()) return;
        
        List<Point> sommetsEnCours = handler.getSommetsEnCours();
        if (sommetsEnCours.isEmpty()) return;
        
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        // Récupérer les états une seule fois
        Integer arêteSurvolée = handler.getArêteSurvolée();
        Integer pointSurvolé = handler.getPointSurvolé();
        Integer pointSélectionné = handler.getPointSélectionnéIndex();
        
        // Dessiner les segments entre les points
        if (sommetsEnCours.size() > 1) {
            for (int i = 0; i < sommetsEnCours.size(); i++) {
                int j = (i + 1) % sommetsEnCours.size();
                Point p1 = sommetsEnCours.get(i);
                Point p2 = sommetsEnCours.get(j);
                int x1 = (int) Math.round(viewOffsetX + p1.getX() * pixelsParPouce);
                int y1 = (int) Math.round(viewOffsetY + p1.getY() * pixelsParPouce);
                int x2 = (int) Math.round(viewOffsetX + p2.getX() * pixelsParPouce);
                int y2 = (int) Math.round(viewOffsetY + p2.getY() * pixelsParPouce);
                
                // Mettre en évidence l'arête survolée
                if (arêteSurvolée != null && arêteSurvolée == i) {
                    g2.setColor(new Color(255, 200, 0, 220));
                    g2.setStroke(new BasicStroke(4f));
                } else {
                    g2.setColor(new Color(100, 150, 255, 180));
                    g2.setStroke(new BasicStroke(2f));
                }
                g2.drawLine(x1, y1, x2, y2);
            }
        }
        
        // Dessiner les points
        g2.setStroke(new BasicStroke(1f));
        int rayon = 6;
        
        for (int i = 0; i < sommetsEnCours.size(); i++) {
            Point p = sommetsEnCours.get(i);
            int x = (int) Math.round(viewOffsetX + p.getX() * pixelsParPouce);
            int y = (int) Math.round(viewOffsetY + p.getY() * pixelsParPouce);
            
            boolean estSurvolé = (pointSurvolé != null && pointSurvolé == i);
            boolean estSélectionné = (pointSélectionné != null && pointSélectionné == i);
            
            if (estSurvolé || estSélectionné) {
                // Point survolé ou sélectionné en jaune
                g2.setColor(new Color(255, 220, 0, 200));
                g2.fillOval(x - rayon - 2, y - rayon - 2, (rayon + 2) * 2, (rayon + 2) * 2);
                g2.setColor(new Color(255, 200, 0));
                g2.fillOval(x - rayon, y - rayon, rayon * 2, rayon * 2);
                g2.setColor(new Color(200, 150, 0));
                g2.setStroke(new BasicStroke(estSélectionné ? 3f : 2f));
                g2.drawOval(x - rayon, y - rayon, rayon * 2, rayon * 2);
            } else {
                // Point normal en bleu
                g2.setColor(new Color(100, 150, 255, 200));
                g2.fillOval(x - rayon - 2, y - rayon - 2, (rayon + 2) * 2, (rayon + 2) * 2);
                g2.setColor(new Color(50, 100, 200));
                g2.fillOval(x - rayon, y - rayon, rayon * 2, rayon * 2);
                g2.setColor(new Color(0, 50, 150));
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(x - rayon, y - rayon, rayon * 2, rayon * 2);
            }
        }
        
        // Dessiner un aperçu transparent du point à ajouter si on survole une arête
        if (arêteSurvolée != null && arêteSurvolée >= 0 && arêteSurvolée < sommetsEnCours.size()) {
            double projX = handler.getPositionCurseurSurArêteX();
            double projY = handler.getPositionCurseurSurArêteY();
            int x = (int) Math.round(viewOffsetX + projX * pixelsParPouce);
            int y = (int) Math.round(viewOffsetY + projY * pixelsParPouce);
            
            // Dessiner un point transparent (aperçu)
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
            g2.setColor(new Color(100, 150, 255, 150));
            g2.fillOval(x - rayon - 2, y - rayon - 2, (rayon + 2) * 2, (rayon + 2) * 2);
            g2.setColor(new Color(50, 100, 200, 150));
            g2.fillOval(x - rayon, y - rayon, rayon * 2, rayon * 2);
            g2.setColor(new Color(0, 50, 150, 150));
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(x - rayon, y - rayon, rayon * 2, rayon * 2);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        }
        
        // Afficher un message d'aide
        g2.setColor(new Color(50, 50, 50, 200));
        g2.setFont(new Font("Arial", Font.PLAIN, 12));
        String msg = "Cliquez sur une arête pour ajouter un point | Glissez un point pour le déplacer";
        FontMetrics fm = g2.getFontMetrics();
        Rectangle clipBounds = g2.getClipBounds();
        int msgX = clipBounds != null ? (clipBounds.width - fm.stringWidth(msg)) / 2 : 400;
        g2.drawString(msg, msgX, 30);
    }
}

