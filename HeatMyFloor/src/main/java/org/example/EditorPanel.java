package org.example;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.vue.IVueMeuble;
import org.example.GUI.FormulaireModificationMeuble;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;

public class EditorPanel extends JPanel {
    private static final int GRID_SIZE_PX = 20;          // 1 case = 20 px
    private static final double POUCES_PAR_CASE = 1.0;   // 1 case = 1 pouce

    private final ControleurHeatMyFloor controleur;

    // Vue / navigation
    private final Color gridColor = new Color(205, 205, 205);
    private double zoomLevel = 1.0;
    private String currentMode = "Édition";
    private int viewOffsetX = 40;
    private int viewOffsetY = 40;
    private int lastPanX, lastPanY;
    private boolean enModePan;

    // Pièce (en pouces)
    private double pieceLargeurPouces  = 96;   // 8 ft
    private double pieceLongueurPouces = 144;  // 12 ft

    // Interaction avec meubles
    private int meubleEnDeplacementIndex = -1;
    private double dragOffsetX, dragOffsetY;
    private boolean enModeDrag;
    private String outilActif = "move";
    
    // Interaction avec drains
    private ControleurHeatMyFloor.ResultatRechercheDrain drainSelectionne = null;
    private ControleurHeatMyFloor.ResultatRechercheDrain drainEnDeplacement = null;
    private double drainDragOffsetX, drainDragOffsetY;
    private static final double RAYON_SELECTION_DRAIN = 0.5; // Rayon de sélection en pouces

    /* ---------- Constructeurs ---------- */
    public EditorPanel() { this(null); }

    public EditorPanel(ControleurHeatMyFloor controleur) {
        this.controleur = controleur;
        setBackground(new Color(250, 247, 242));
        
        if (controleur != null) {
            org.example.domain.vue.IVuePiece vuePiece = controleur.getPiece();
            if (vuePiece != null) {
                this.pieceLargeurPouces = vuePiece.getLargeur();
                this.pieceLongueurPouces = vuePiece.getLongueur();
            }
        }

        addMouseWheelListener(e -> {
            if (e.isControlDown()) {
                double oldZoom = zoomLevel;
                zoomLevel = (e.getWheelRotation() < 0) ? zoomLevel * 1.1 : zoomLevel / 1.1;
                zoomLevel = Math.max(0.1, Math.min(5.0, zoomLevel));

                double factor = zoomLevel / oldZoom;
                int mx = e.getX(), my = e.getY();
                viewOffsetX = (int) Math.round(mx - (mx - viewOffsetX) * factor);
                viewOffsetY = (int) Math.round(my - (my - viewOffsetY) * factor);
                repaint();
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    double xPouces = screenToWorldX(e.getX());
                    double yPouces = screenToWorldY(e.getY());
                    
                    if (controleur != null) {
                        int index = controleur.trouverMeubleAu(xPouces, yPouces);
                        if (index >= 0) {
                            IVueMeuble vueMeuble = controleur.obtenirVueMeuble(index);
                            
                            FormulaireModificationMeuble form = new FormulaireModificationMeuble(
                                (Frame) SwingUtilities.getWindowAncestor(EditorPanel.this), vueMeuble);
                            if (form.showDialog()) {
                                controleur.redimensionnerMeuble(index, 
                                    form.getNouvelleLargeur(), form.getNouvelleLongueur());
                                repaint();
                            }
                        } else {
                            enModePan = true;
                            lastPanX = e.getX();
                            lastPanY = e.getY();
                        }
                    } else {
                        enModePan = true;
                        lastPanX = e.getX();
                        lastPanY = e.getY();
                    }
                } else if (SwingUtilities.isLeftMouseButton(e) && controleur != null) {
                    double xPouces = screenToWorldX(e.getX());
                    double yPouces = screenToWorldY(e.getY());
                    
                    ControleurHeatMyFloor.ResultatRechercheDrain resultatDrain = 
                        controleur.trouverDrainAu(xPouces, yPouces, RAYON_SELECTION_DRAIN);
                    
                    if (resultatDrain != null) {
                        if ("delete".equals(outilActif)) {
                            try {
                                controleur.supprimerDrainMeuble(resultatDrain.indexMeuble, resultatDrain.indexDrain);
                                repaint();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(EditorPanel.this, 
                                    "Erreur lors de la suppression du drain: " + ex.getMessage(),
                                    "Erreur", JOptionPane.ERROR_MESSAGE);
                            }
                        } else {
                            drainSelectionne = resultatDrain;
                            drainEnDeplacement = resultatDrain;
                            IVueMeuble m = controleur.obtenirVueMeuble(resultatDrain.indexMeuble);
                            java.util.List<org.example.domain.models.meubles.Drain> drains = m.getDrains();
                            if (resultatDrain.indexDrain < drains.size()) {
                                org.example.domain.models.meubles.Drain d = drains.get(resultatDrain.indexDrain);
                                drainDragOffsetX = xPouces - d.getX();
                                drainDragOffsetY = yPouces - d.getY();
                            }
                            enModeDrag = true;
                            repaint();
                        }
                    } else {
                        int index = controleur.trouverMeubleAu(xPouces, yPouces);
                        
                        if (index >= 0) {
                            if ("delete".equals(outilActif)) {
                                try {
                                    controleur.supprimerMeuble(index);
                                    repaint();
                                } catch (IllegalStateException ex) {
                                    JOptionPane.showMessageDialog(EditorPanel.this, 
                                        ex.getMessage(),
                                        "Impossible de supprimer", JOptionPane.WARNING_MESSAGE);
                                }
                            } else {
                                IVueMeuble m = controleur.obtenirVueMeuble(index);
                                meubleEnDeplacementIndex = index;
                                drainSelectionne = null; // Désélectionner le drain
                                dragOffsetX = xPouces - m.getX();
                                dragOffsetY = yPouces - m.getY();
                                enModeDrag = true;
                                repaint();
                            }
                        } else {
                            drainSelectionne = null;
                            repaint();
                        }
                    }
                }
            }
            
            @Override public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    enModePan = false;
                } else if (SwingUtilities.isLeftMouseButton(e)) {
                    enModeDrag = false;
                    meubleEnDeplacementIndex = -1;
                    drainEnDeplacement = null;
                    repaint();
                }
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e) && enModePan) {
                    int dx = e.getX() - lastPanX;
                    int dy = e.getY() - lastPanY;
                    viewOffsetX += dx;
                    viewOffsetY += dy;
                    lastPanX = e.getX();
                    lastPanY = e.getY();
                    repaint();
                } else if (SwingUtilities.isLeftMouseButton(e) && enModeDrag && controleur != null) {
                    if (drainEnDeplacement != null) {
                        double newX = screenToWorldX(e.getX()) - drainDragOffsetX;
                        double newY = screenToWorldY(e.getY()) - drainDragOffsetY;
                        controleur.deplacerDrainMeuble(
                            drainEnDeplacement.indexMeuble, 
                            drainEnDeplacement.indexDrain, 
                            newX, newY);
                        repaint();
                    } else if (meubleEnDeplacementIndex >= 0) {
                        double newX = screenToWorldX(e.getX()) - dragOffsetX;
                        double newY = screenToWorldY(e.getY()) - dragOffsetY;
                        controleur.deplacerMeuble(meubleEnDeplacementIndex, newX, newY);
                        repaint();
                    }
                }
            }
        });
    }

    /* =============== API utilisée par ToolPanel =============== */
    public void setMode(String mode) { this.currentMode = mode; repaint(); }
    public double getPieceLargeurPouces()  { return pieceLargeurPouces; }
    public double getPieceLongueurPouces() { return pieceLongueurPouces; }

    public void setPieceDimensionsPouces(double largeur, double longueur) {
        if (largeur <= 0 || longueur <= 0 || controleur == null) return;
        controleur.definirPiece(longueur, largeur);
        org.example.domain.vue.IVuePiece vuePiece = controleur.getPiece();
        if (vuePiece != null) {
            this.pieceLargeurPouces = vuePiece.getLargeur();
            this.pieceLongueurPouces = vuePiece.getLongueur();
        }
        SwingUtilities.invokeLater(this::centrerVue);
    }

    public void ajouterMeuble(String type) {
        if (type == null || controleur == null) return;
        controleur.ajouterMeubleCentre(type);
        repaint();
    }

    public void setOutilActif(String outil) {
        this.outilActif = outil;
    }

    public void centrerVue() {
        int width = getWidth();
        int height = getHeight();
        
        if (width <= 0 || height <= 0) return;
        
        double ppi = pixelsParPouce();
        double pieceWidthPx = pieceLargeurPouces * ppi;
        double pieceHeightPx = pieceLongueurPouces * ppi;
        
        viewOffsetX = (int) Math.round((width - pieceWidthPx) / 2.0);
        viewOffsetY = (int) Math.round((height - pieceHeightPx) / 2.0);
        
        repaint();
    }
    /* ========================================================= */

    /* ======================== Rendu ======================== */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawPiece(g2);
        drawGridInsidePiece(g2);
        drawMeubles(g2);
        drawDrains(g2);
        drawInfo(g2);

        g2.dispose();
    }

    private void drawPiece(Graphics2D g2) {
        Rectangle r = pieceRectPixels();

        Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.08f));
        g2.setColor(Color.BLACK);
        g2.fill(r);
        g2.setComposite(old);

        g2.setColor(new Color(120, 120, 120));
        g2.setStroke(new BasicStroke(2f));
        g2.draw(r);
    }

    private void drawGridInsidePiece(Graphics2D g2) {
        Shape oldClip = g2.getClip();
        Rectangle r = pieceRectPixels();
        g2.setClip(r);

        int step = (int) Math.round(GRID_SIZE_PX * zoomLevel);
        if (step < 2) step = 2;

        int width = getWidth(), height = getHeight();
        int startX = ((viewOffsetX % step) + step) % step;
        int startY = ((viewOffsetY % step) + step) % step;

        g2.setColor(gridColor);
        g2.setStroke(new BasicStroke(1f));
        for (int x = startX; x < width; x += step) g2.drawLine(x, 0, x, height);
        for (int y = startY; y < height; y += step) g2.drawLine(0, y, width, y);

        g2.setClip(oldClip);
    }

    private void drawMeubles(Graphics2D g2) {
        if (controleur == null) return;
        
        double ppi = pixelsParPouce();
        java.util.List<IVueMeuble> meubles = controleur.listerMeubles();
        
        for (int i = 0; i < meubles.size(); i++) {
            IVueMeuble m = meubles.get(i);
            int x = (int) Math.round(viewOffsetX + m.getX() * ppi);
            int y = (int) Math.round(viewOffsetY + m.getY() * ppi);
            int w = (int) Math.round(m.getLargeur()  * ppi);
            int h = (int) Math.round(m.getLongueur() * ppi);

            boolean selected = (i == meubleEnDeplacementIndex);

            g2.setColor(selected ? new Color(150, 200, 255) : new Color(100, 150, 200));
            g2.fillRect(x, y, w, h);

            g2.setColor(selected ? new Color(0, 100, 200) : new Color(50, 100, 150));
            g2.setStroke(new BasicStroke(selected ? 3f : 2f));
            g2.drawRect(x, y, w, h);

            String type = m.getType();
            Font f = getFont();
            if (f == null) f = new Font("Arial", Font.PLAIN, 12);
            g2.setFont(f.deriveFont(Font.PLAIN, (float) Math.max(8, 10 * zoomLevel)));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(Color.BLACK);
            g2.drawString(type, x + (w - fm.stringWidth(type)) / 2, y + h / 2 + fm.getAscent() / 2);
        }
    }

    private void drawDrains(Graphics2D g2) {
        if (controleur == null) return;
        
        double ppi = pixelsParPouce();
        java.util.List<IVueMeuble> meubles = controleur.listerMeubles();
        
        for (int i = 0; i < meubles.size(); i++) {
            IVueMeuble m = meubles.get(i);
            
            if (m.aDesDrains()) {
                java.util.List<org.example.domain.models.meubles.Drain> drains = m.getDrains();
                if (drains != null && !drains.isEmpty()) {
                    for (int j = 0; j < drains.size(); j++) {
                        org.example.domain.models.meubles.Drain d = drains.get(j);
                        if (d == null) continue;
                    
                        int x = (int) Math.round(viewOffsetX + d.getX() * ppi);
                        int y = (int) Math.round(viewOffsetY + d.getY() * ppi);
                        int rayonPx = (int) Math.max(8, Math.round(0.75 * ppi));
                        
                        boolean selected = (drainSelectionne != null && 
                                           drainSelectionne.indexMeuble == i && 
                                           drainSelectionne.indexDrain == j) ||
                                          (drainEnDeplacement != null && 
                                           drainEnDeplacement.indexMeuble == i && 
                                           drainEnDeplacement.indexDrain == j);
                        
                        if (selected) {
                            g2.setColor(new Color(255, 200, 200, 150));
                            g2.fillOval(x - rayonPx - 3, y - rayonPx - 3, (rayonPx + 3) * 2, (rayonPx + 3) * 2);
                            g2.setColor(new Color(220, 50, 50));
                            g2.fillOval(x - rayonPx, y - rayonPx, rayonPx * 2, rayonPx * 2);
                            g2.setColor(new Color(255, 0, 0));
                            g2.setStroke(new BasicStroke(3f));
                            g2.drawOval(x - rayonPx, y - rayonPx, rayonPx * 2, rayonPx * 2);
                        } else {
                            g2.setColor(new Color(200, 200, 255, 120));
                            g2.fillOval(x - rayonPx - 2, y - rayonPx - 2, (rayonPx + 2) * 2, (rayonPx + 2) * 2);
                            g2.setColor(new Color(80, 100, 220));
                            g2.fillOval(x - rayonPx, y - rayonPx, rayonPx * 2, rayonPx * 2);
                            g2.setColor(new Color(30, 50, 180));
                            g2.setStroke(new BasicStroke(2.5f));
                            g2.drawOval(x - rayonPx, y - rayonPx, rayonPx * 2, rayonPx * 2);
                        }
                    }
                }
            }
        }
    }

    private void drawInfo(Graphics2D g2) {
        g2.setColor(Color.DARK_GRAY);
        g2.setFont(new Font("Arial", Font.PLAIN, 12));
        g2.drawString("Mode: " + currentMode, 10, 20);
        g2.drawString("Zoom: " + String.format("%.0f%%", zoomLevel * 100), 10, 40);
        g2.drawString("Ctrl + Molette pour zoomer | Clic droit = panning", 10, 60);
    }

    /* ======================== Helpers ======================== */
    private double pixelsParPouce() { return zoomLevel * GRID_SIZE_PX / POUCES_PAR_CASE; }
    private double screenToWorldX(int sx) { return (sx - viewOffsetX) / pixelsParPouce(); }
    private double screenToWorldY(int sy) { return (sy - viewOffsetY) / pixelsParPouce(); }

    private Rectangle pieceRectPixels() {
        int w = (int) Math.round(pieceLongueurPouces * pixelsParPouce());
        int h = (int) Math.round(pieceLargeurPouces  * pixelsParPouce());
        return new Rectangle(viewOffsetX, viewOffsetY, w, h);
    }
}
