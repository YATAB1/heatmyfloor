package org.example;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.models.meubles.Meuble;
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

    // Optionnel: accès au contrôleur si tu veux l'utiliser plus tard
    private final ControleurHeatMyFloor controleur;

    // Vue / navigation
    private Color gridColor = new Color(205, 205, 205);
    private double zoomLevel = 1.0;
    private String currentMode = "Édition";
    private int viewOffsetX = 40;
    private int viewOffsetY = 40;
    private int lastPanX, lastPanY;
    private boolean enModePan;

    // Pièce (en pouces)
    private double pieceLargeurPouces  = 96;   // 8 ft
    private double pieceLongueurPouces = 144;  // 12 ft

    // Meubles (stockés côté vue pour l'instant)
    private java.util.List<org.example.domain.models.meubles.Meuble> meubles =
            new java.util.ArrayList<>();
    private org.example.domain.models.meubles.Meuble meubleEnDeplacement;
    private double dragOffsetX, dragOffsetY;
    private boolean enModeDrag;
    private String outilActif = "move";

    /* ---------- Constructeurs ---------- */
    public EditorPanel() { this(null); }

    public EditorPanel(ControleurHeatMyFloor controleur) {
        this.controleur = controleur;
        setBackground(new Color(250, 247, 242));

        // Zoom (Ctrl + molette)
        addMouseWheelListener(e -> {
            if (e.isControlDown()) {
                double oldZoom = zoomLevel;
                zoomLevel = (e.getWheelRotation() < 0) ? zoomLevel * 1.1 : zoomLevel / 1.1;
                zoomLevel = Math.max(0.1, Math.min(5.0, zoomLevel));

                // zoom relatif à la souris
                double factor = zoomLevel / oldZoom;
                int mx = e.getX(), my = e.getY();
                viewOffsetX = (int) Math.round(mx - (mx - viewOffsetX) * factor);
                viewOffsetY = (int) Math.round(my - (my - viewOffsetY) * factor);
                repaint();
            }
        });

        // Pan (clic droit sur vide) ou drag d'un meuble (clic gauche)
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    double xPouces = screenToWorldX(e.getX());
                    double yPouces = screenToWorldY(e.getY());
                    
                    // Vérifier si on clique sur un meuble
                    Meuble meubleClique = meubles.stream().filter(m -> m.contientPoint(xPouces, yPouces)).findFirst().orElse(null);

                    if (meubleClique != null) {
                        // Ouvrir le formulaire de modification
                        IVueMeuble vueMeuble = new IVueMeuble() {
                            @Override public double getX() { return meubleClique.getX(); }
                            @Override public double getY() { return meubleClique.getY(); }
                            @Override public double getLargeur() { return meubleClique.getLargeur(); }
                            @Override public double getLongueur() { return meubleClique.getLongueur(); }
                            @Override public org.example.domain.models.meubles.Direction getDirection() { return meubleClique.getDirection(); }
                            @Override public String getType() { return meubleClique.getType(); }
                            @Override public boolean aDesDrains() { return meubleClique.aDesDrains(); }
                            @Override public java.util.List<org.example.domain.models.meubles.Drain> getDrains() { return meubleClique.getDrains(); }
                        };
                        
                        FormulaireModificationMeuble form = new FormulaireModificationMeuble(
                            (Frame) SwingUtilities.getWindowAncestor(EditorPanel.this), vueMeuble);
                        if (form.showDialog()) {
                            double nouvelleLargeur = form.getNouvelleLargeur();
                            double nouvelleLongueur = form.getNouvelleLongueur();
                            
                            meubleClique.setLargeur(nouvelleLargeur);
                            meubleClique.setLongueur(nouvelleLongueur);
                            
                            if (controleur != null) {
                                int index = controleur.trouverMeubleAu(xPouces, yPouces);
                                if (index >= 0) {
                                    controleur.redimensionnerMeuble(index, nouvelleLargeur, nouvelleLongueur);
                                }
                            }
                            
                            repaint();
                        }
                    } else {
                        // Clic droit sur vide = pan
                        enModePan = true;
                        lastPanX = e.getX();
                        lastPanY = e.getY();
                    }
                } else if (SwingUtilities.isLeftMouseButton(e)) {
                    double xPouces = screenToWorldX(e.getX());
                    double yPouces = screenToWorldY(e.getY());
                    
                    if ("delete".equals(outilActif)) {
                        org.example.domain.models.meubles.Meuble meubleASupprimer = null;
                        for (org.example.domain.models.meubles.Meuble m : meubles) {
                            if (m.contientPoint(xPouces, yPouces)) {
                                meubleASupprimer = m;
                                break;
                            }
                        }
                        if (meubleASupprimer != null) {
                            meubles.remove(meubleASupprimer);
                            if (controleur != null) {
                                int index = controleur.trouverMeubleAu(xPouces, yPouces);
                                if (index >= 0) {
                                    controleur.supprimerMeuble(index);
                                }
                            }
                            repaint();
                        }
                    } else {
                        for (org.example.domain.models.meubles.Meuble m : meubles) {
                            if (m.contientPoint(xPouces, yPouces)) {
                                meubleEnDeplacement = m;
                                dragOffsetX = xPouces - m.getX();
                                dragOffsetY = yPouces - m.getY();
                                enModeDrag = true;
                                repaint();
                                break;
                            }
                        }
                    }
                }
            }
            
            @Override public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    enModePan = false;
                } else if (SwingUtilities.isLeftMouseButton(e)) {
                    enModeDrag = false;
                    meubleEnDeplacement = null;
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
                } else if (SwingUtilities.isLeftMouseButton(e) && enModeDrag && meubleEnDeplacement != null) {
                    double newX = screenToWorldX(e.getX()) - dragOffsetX;
                    double newY = screenToWorldY(e.getY()) - dragOffsetY;
                    // contraindre aux bornes de la pièce
                    newX = clamp(newX, 0, pieceLongueurPouces - meubleEnDeplacement.getLargeur());
                    newY = clamp(newY, 0, pieceLargeurPouces  - meubleEnDeplacement.getLongueur());
                    meubleEnDeplacement.setX(newX);
                    meubleEnDeplacement.setY(newY);
                    repaint();
                }
            }
        });
    }

    /* =============== API utilisée par ToolPanel =============== */
    public void setMode(String mode) { this.currentMode = mode; repaint(); }
    public double getPieceLargeurPouces()  { return pieceLargeurPouces; }
    public double getPieceLongueurPouces() { return pieceLongueurPouces; }

    public void setPieceDimensionsPouces(double largeur, double longueur) {
        if (largeur <= 0 || longueur <= 0) return;
        this.pieceLargeurPouces  = largeur;
        this.pieceLongueurPouces = longueur;
        // garder les meubles à l’intérieur
        for (org.example.domain.models.meubles.Meuble m : meubles) {
            m.setX(clamp(m.getX(), 0, Math.max(0, pieceLongueurPouces - m.getLargeur())));
            m.setY(clamp(m.getY(), 0, Math.max(0, pieceLargeurPouces  - m.getLongueur())));
        }
        repaint();
    }

    /** Ajoute un meuble centré dans la pièce */
    public void ajouterMeuble(String type) {
        if (type == null) return;
        double[] dims = org.example.GUI.FormulaireAjoutMeuble.getDimensionsParDefaut(type);
        double largeur  = dims[0];
        double longueur = dims[1];

        double x = clamp((pieceLongueurPouces - largeur) / 2.0, 0, Math.max(0, pieceLongueurPouces - largeur));
        double y = clamp((pieceLargeurPouces  - longueur) / 2.0, 0, Math.max(0, pieceLargeurPouces  - longueur));

        org.example.domain.models.meubles.Meuble m = createMeuble(
                type, x, y, largeur, longueur, org.example.domain.models.meubles.Direction.Haut);
        if (m != null) {
            meubles.add(m);
            repaint();
        }
    }

    public void setOutilActif(String outil) {
        this.outilActif = outil;
    }
    /* ========================================================= */

    private org.example.domain.models.meubles.Meuble createMeuble(
            String type, double x, double y, double largeur, double longueur,
            org.example.domain.models.meubles.Direction direction) {
        if ("Armoire".equals(type))
            return new org.example.domain.models.meubles.Armoire(x, y, largeur, longueur, direction);
        if ("Douche".equals(type))
            return new org.example.domain.models.meubles.Douche(x, y, largeur, longueur, direction);
        if ("Toilette".equals(type))
            return new org.example.domain.models.meubles.Toilette(x, y, largeur, longueur, direction);
        if ("Bain".equals(type))
            return new org.example.domain.models.meubles.Bain(x, y, largeur, longueur, direction);
        if ("Vanite".equals(type))
            return new org.example.domain.models.meubles.Vanite(x, y, largeur, longueur, direction);
        return null;
    }

    /* ======================== Rendu ======================== */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawPiece(g2);            // 1) pièce
        drawGridInsidePiece(g2);  // 2) grille (dans la pièce)
        drawMeubles(g2);          // 3) meubles au-dessus
        drawInfo(g2);

        g2.dispose();
    }

    private void drawPiece(Graphics2D g2) {
        Rectangle r = pieceRectPixels();

        // FIX: utiliser getInstance au lieu de .derive (SRC_OVER est un int)
        Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.08f));
        g2.setColor(Color.BLACK);
        g2.fill(r);
        g2.setComposite(old);

        // Bordure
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
        double ppi = pixelsParPouce();
        for (org.example.domain.models.meubles.Meuble m : meubles) {
            int x = (int) Math.round(viewOffsetX + m.getX() * ppi);
            int y = (int) Math.round(viewOffsetY + m.getY() * ppi);
            int w = (int) Math.round(m.getLargeur()  * ppi);
            int h = (int) Math.round(m.getLongueur() * ppi);

            boolean selected = (m == meubleEnDeplacement);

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

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
