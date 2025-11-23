package org.example;

import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.vue.IVueElementChauffant;
import org.example.domain.vue.IVueMeuble;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import java.util.List;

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

    // --- Sélection & drag: MEUBLES ---
    private int meubleSelectionneIndex = -1;   // sélection persistante (affichage & ToolPanel)
    private int meubleEnDeplacementIndex = -1; // seulement pendant le drag
    private double dragOffsetX, dragOffsetY;
    private boolean enModeDrag;

    // --- Sélection & drag: DRAINS ---
    private ControleurHeatMyFloor.ResultatRechercheDrain drainSelectionne = null;
    private ControleurHeatMyFloor.ResultatRechercheDrain drainEnDeplacement = null;
    private double drainDragOffsetX, drainDragOffsetY;
    private static final double RAYON_SELECTION_DRAIN = 0.5; // pouces

    // --- Sélection & drag: ÉLÉMENTS CHAUFFANTS ---
    private int elementSelectionneIndex = -1;
    private boolean enDragElement = false;

    // Outil
    private String outilActif = "move";

    // === Listeners de sélection ===
    public interface ElementSelectionListener { void onElementSelectionChanged(int newIndex); }
    private final List<ElementSelectionListener> elementSelectionListeners = new ArrayList<>();
    public void addElementSelectionListener(ElementSelectionListener l) { if (l != null) elementSelectionListeners.add(l); }
    public void removeElementSelectionListener(ElementSelectionListener l) { elementSelectionListeners.remove(l); }

    public interface MeubleSelectionListener { void onMeubleSelectionChanged(int newIndex); }
    private final List<MeubleSelectionListener> meubleSelectionListeners = new ArrayList<>();
    public void addMeubleSelectionListener(MeubleSelectionListener l) { if (l != null) meubleSelectionListeners.add(l); }
    public void removeMeubleSelectionListener(MeubleSelectionListener l) { meubleSelectionListeners.remove(l); }

    private void setElementSelectionIndex(int idx) {
        if (this.elementSelectionneIndex != idx) {
            this.elementSelectionneIndex = idx;
            for (ElementSelectionListener l : elementSelectionListeners) l.onElementSelectionChanged(idx);
        }
        repaint();
    }
    private void setMeubleSelectionIndex(int idx) {
        if (this.meubleSelectionneIndex != idx) {
            this.meubleSelectionneIndex = idx;
            for (MeubleSelectionListener l : meubleSelectionListeners) l.onMeubleSelectionChanged(idx);
        }
        repaint();
    }

    /* ---------- Constructeurs ---------- */
    public EditorPanel() { this(null); }

    public EditorPanel(ControleurHeatMyFloor controleur) {
        this.controleur = controleur;
        setBackground(new Color(250, 247, 242));

        if (controleur != null) {
            var vuePiece = controleur.getPiece();
            if (vuePiece != null) {
                this.pieceLargeurPouces = vuePiece.getLargeur();
                this.pieceLongueurPouces = vuePiece.getLongueur();
            }
        }

        // Zoom (Ctrl + molette)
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

        // Clics
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    enModePan = true;
                    lastPanX = e.getX();
                    lastPanY = e.getY();
                    return;
                }

                if (!SwingUtilities.isLeftMouseButton(e) || controleur == null) return;

                double xPouces = screenToWorldX(e.getX());
                double yPouces = screenToWorldY(e.getY());

                // 1) Drains
                var resDrain = controleur.trouverDrainAu(xPouces, yPouces, RAYON_SELECTION_DRAIN);
                if (resDrain != null) {
                    if ("delete".equals(outilActif)) {
                        try {
                            controleur.supprimerDrainMeuble(resDrain.indexMeuble, resDrain.indexDrain);
                            repaint();
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(EditorPanel.this,
                                    "Suppression impossible: " + ex.getMessage(),
                                    "Erreur", JOptionPane.ERROR_MESSAGE);
                        }
                        return;
                    } else {
                        drainSelectionne = resDrain;
                        drainEnDeplacement = resDrain;
                        var m = controleur.obtenirVueMeuble(resDrain.indexMeuble);
                        var drains = m.getDrains();
                        if (resDrain.indexDrain < drains.size()) {
                            var d = drains.get(resDrain.indexDrain);
                            drainDragOffsetX = xPouces - d.getX();
                            drainDragOffsetY = yPouces - d.getY();
                        }
                        enModeDrag = true;
                        // Désélectionner le reste
                        setMeubleSelectionIndex(-1);
                        setElementSelectionIndex(-1);
                        repaint();
                        return;
                    }
                }

                // 2) Meubles
                int idxMeuble = controleur.trouverMeubleAu(xPouces, yPouces);
                if (idxMeuble >= 0) {
                    if ("delete".equals(outilActif)) {
                        try {
                            controleur.supprimerMeuble(idxMeuble);
                            setMeubleSelectionIndex(-1);
                            repaint();
                        } catch (IllegalStateException ex) {
                            JOptionPane.showMessageDialog(EditorPanel.this,
                                    ex.getMessage(),
                                    "Impossible de supprimer", JOptionPane.WARNING_MESSAGE);
                        }
                    } else {
                        setMeubleSelectionIndex(idxMeuble);
                        meubleEnDeplacementIndex = idxMeuble;
                        dragOffsetX = xPouces - controleur.obtenirVueMeuble(idxMeuble).getX();
                        dragOffsetY = yPouces - controleur.obtenirVueMeuble(idxMeuble).getY();
                        enModeDrag = true;
                        // désélectionner drains/éléments
                        drainSelectionne = null;
                        setElementSelectionIndex(-1);
                        repaint();
                    }
                    return;
                }

                // 3) Éléments chauffants (au mur)
                int idxElem = controleur.trouverElementChauffantAu(xPouces, yPouces);
                if (idxElem >= 0) {
                    if ("delete".equals(outilActif)) {
                        try {
                            controleur.supprimerElementChauffant(idxElem);
                            setElementSelectionIndex(-1);
                            repaint();
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(EditorPanel.this,
                                    "Suppression impossible: " + ex.getMessage(),
                                    "Erreur", JOptionPane.ERROR_MESSAGE);
                        }
                    } else {
                        setElementSelectionIndex(idxElem);
                        enDragElement = true;
                        // désélectionner autres
                        drainSelectionne = null;
                        meubleEnDeplacementIndex = -1;
                        setMeubleSelectionIndex(-1);
                        repaint();
                    }
                    return;
                }

                // 4) clic vide
                drainSelectionne = null;
                meubleEnDeplacementIndex = -1;
                setMeubleSelectionIndex(-1);
                setElementSelectionIndex(-1);
                repaint();
            }

            @Override public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    enModePan = false;
                } else if (SwingUtilities.isLeftMouseButton(e)) {
                    enModeDrag = false;
                    enDragElement = false;
                    meubleEnDeplacementIndex = -1;  // on garde meubleSelectionneIndex inchangé
                    drainEnDeplacement = null;
                    repaint();
                }
            }
        });

        // Drag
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
                    return;
                }

                if (!SwingUtilities.isLeftMouseButton(e) || controleur == null) return;

                if (drainEnDeplacement != null) {
                    double newX = screenToWorldX(e.getX()) - drainDragOffsetX;
                    double newY = screenToWorldY(e.getY()) - drainDragOffsetY;
                    try {
                        controleur.deplacerDrainMeuble(
                                drainEnDeplacement.indexMeuble,
                                drainEnDeplacement.indexDrain,
                                newX, newY);
                        repaint();
                    } catch (IllegalArgumentException ignore) {}
                    return;
                }

                if (meubleEnDeplacementIndex >= 0 && enModeDrag) {
                    double newX = screenToWorldX(e.getX()) - dragOffsetX;
                    double newY = screenToWorldY(e.getY()) - dragOffsetY;
                    controleur.deplacerMeuble(meubleEnDeplacementIndex, newX, newY);
                    repaint();
                    return;
                }

                if (elementSelectionneIndex >= 0 && enDragElement) {
                    double xP = screenToWorldX(e.getX());
                    double yP = screenToWorldY(e.getY());
                    var vues = controleur.listerElementsChauffants();
                    if (elementSelectionneIndex < vues.size()) {
                        IVueElementChauffant v = vues.get(elementSelectionneIndex);
                        double newOffset = offsetDepuisSouris(v, xP, yP);
                        controleur.deplacerElementChauffant(elementSelectionneIndex, newOffset);
                        repaint();
                    }
                }
            }
        });
    }

    /* =============== API ToolPanel =============== */
    public void setMode(String mode) { this.currentMode = mode; repaint(); }
    public double getPieceLargeurPouces()  { return pieceLargeurPouces; }
    public double getPieceLongueurPouces() { return pieceLongueurPouces; }
    public ControleurHeatMyFloor getControleur() { return controleur; }

    public int getElementSelectionneIndex() { return elementSelectionneIndex; }
    public int getMeubleSelectionneIndex()  { return meubleSelectionneIndex; }

    /** utilisé par le bouton “+ Ajouter meuble” du ToolPanel */
    public void ajouterMeuble(String type) {
        if (type == null || controleur == null) return;
        controleur.ajouterMeubleCentre(type);
        repaint();
    }

    public void setPieceDimensionsPouces(double largeur, double longueur) {
        if (largeur <= 0 || longueur <= 0 || controleur == null) return;
        controleur.definirPiece(longueur, largeur);
        var vuePiece = controleur.getPiece();
        if (vuePiece != null) {
            this.pieceLargeurPouces = vuePiece.getLargeur();
            this.pieceLongueurPouces = vuePiece.getLongueur();
        }
        repaint();
    }

    public void setOutilActif(String outil) { this.outilActif = outil; }
    public void refresh() { repaint(); }

    /* ======================== Rendu ======================== */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawPiece(g2);                // 1) pièce
        drawGridInsidePiece(g2);      // 2) grille
        drawElementsChauffants(g2);   // 3) éléments chauffants (sous les meubles)
        drawMeubles(g2);              // 4) meubles
        drawDrains(g2);               // 5) drains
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

    private void drawElementsChauffants(Graphics2D g2) {
        if (controleur == null) return;

        double ppi = pixelsParPouce();
        java.util.List<IVueElementChauffant> elems = controleur.listerElementsChauffants();

        for (int i = 0; i < elems.size(); i++) {
            IVueElementChauffant e = elems.get(i);

            int x = (int) Math.round(viewOffsetX + e.getX() * ppi);
            int y = (int) Math.round(viewOffsetY + e.getY() * ppi);
            int w = (int) Math.round(e.getLargeur()  * ppi);
            int h = (int) Math.round(e.getLongueur() * ppi);

            boolean selected = (i == elementSelectionneIndex);

            g2.setColor(selected ? new Color(255, 190, 120) : new Color(255, 170, 90));
            g2.fillRoundRect(x, y, w, h, 8, 8);

            g2.setColor(selected ? new Color(210, 110, 40) : new Color(180, 100, 45));
            g2.setStroke(new BasicStroke(selected ? 3f : 2f));
            g2.drawRoundRect(x, y, w, h, 8, 8);

            // stries
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(new Color(200, 120, 60, 140));
            int n = Math.max(3, (w > h ? w : h) / 12);
            if (w >= h) {
                int step = Math.max(5, w / n);
                for (int xx = x + 4; xx < x + w - 4; xx += step) g2.drawLine(xx, y + 3, xx, y + h - 3);
            } else {
                int step = Math.max(5, h / n);
                for (int yy = y + 4; yy < y + h - 4; yy += step) g2.drawLine(x + 3, yy, x + w - 3, yy);
            }
        }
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

            boolean selected = (i == meubleSelectionneIndex) || (i == meubleEnDeplacementIndex);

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

                for (int j = 0; j < drains.size(); j++) {
                    org.example.domain.models.meubles.Drain d = drains.get(j);
                    int x = (int) Math.round(viewOffsetX + d.getX() * ppi);
                    int y = (int) Math.round(viewOffsetY + d.getY() * ppi);

                    int rayonPx = (int) Math.max(3, Math.round(0.5 * ppi));
                    boolean selected =
                            (drainSelectionne != null &&
                                    drainSelectionne.indexMeuble == i &&
                                    drainSelectionne.indexDrain == j) ||
                                    (drainEnDeplacement != null &&
                                            drainEnDeplacement.indexMeuble == i &&
                                            drainEnDeplacement.indexDrain == j);

                    if (selected) {
                        g2.setColor(new Color(200, 50, 50));
                        g2.fillOval(x - rayonPx, y - rayonPx, rayonPx * 2, rayonPx * 2);
                        g2.setColor(new Color(255, 0, 0));
                        g2.setStroke(new BasicStroke(2f));
                        g2.drawOval(x - rayonPx, y - rayonPx, rayonPx * 2, rayonPx * 2);
                    } else {
                        g2.setColor(new Color(150, 150, 200));
                        g2.fillOval(x - rayonPx, y - rayonPx, rayonPx * 2, rayonPx * 2);
                        g2.setColor(new Color(100, 100, 150));
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawOval(x - rayonPx, y - rayonPx, rayonPx * 2, rayonPx * 2);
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

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    /**
     * Convertit (x,y) souris → offset le long du mur d’un élément.
     * Hypothèse : pièce rectangulaire alignée aux axes.
     * 0: haut, 1: droite, 2: bas, 3: gauche.
     */
    private double offsetDepuisSouris(IVueElementChauffant e, double xPouces, double yPouces) {
        int mur = e.getIndexMur() % 4;
        switch (mur) {
            case 0: // haut y=0
            case 2: // bas y=H
                return clamp(xPouces, 0, pieceLongueurPouces - e.getLongueurMurale());
            case 1: // droite x=L
            case 3: // gauche x=0
            default:
                return clamp(yPouces, 0, pieceLargeurPouces - e.getLongueurMurale());
        }
    }
}
