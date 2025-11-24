package org.example;

import org.example.domain.services.*;
import org.example.domain.vue.IVuePiece;
import org.example.domain.vue.IVueMeuble;
import org.example.GUI.FormulaireModificationMeuble;
import org.example.domain.controleur.ControleurHeatMyFloor;

import java.awt.*;
import javax.swing.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseMotionAdapter;

import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;


public class EditorPanel extends JPanel {
    private static final int GRID_SIZE_PX = 20;          // 1 case = 20 px
    private static final double POUCES_PAR_CASE = 1.0;   // 1 case = 1 pouce

    private final ControleurHeatMyFloor controleur;

    private final GestionnaireAnnulation gestionnaireAnnulation;

    private final SelectionService selectionService;

    private JLabel coordLabel;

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

    // pour Undo/Redo
    private double dragStartX;
    private double dragStartY;

    /* ---------- Constructeurs ---------- */
    public EditorPanel(SelectionService selectionService) { this(null,null,null); }

    public EditorPanel(ControleurHeatMyFloor controleur, SelectionService selectionService1, GestionnaireAnnulation gestionnaireAnnulation) {
        this.controleur = controleur;
        this.selectionService = selectionService1;
        this.gestionnaireAnnulation = gestionnaireAnnulation;
        setBackground(new Color(250, 247, 242));
        
        // Synchroniser les dimensions avec le contrôleur au démarrage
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
                            // Clic droit sur vide = pan
                            enModePan = true;
                            lastPanX = e.getX();
                            lastPanY = e.getY();
                        }
                    } else {
                        // Clic droit sur vide = pan
                        enModePan = true;
                        lastPanX = e.getX();
                        lastPanY = e.getY();
                    }
                } else if (SwingUtilities.isLeftMouseButton(e) && controleur != null) {
                    double xPouces = screenToWorldX(e.getX());
                    double yPouces = screenToWorldY(e.getY());
                    
                    int index = controleur.trouverMeubleAu(xPouces, yPouces);

                    if (index >= 0) {

                        IVueMeuble m = controleur.obtenirVueMeuble(index);

                        // 🔥 Sélection du meuble
                        if (selectionService != null) {
                            selectionService.setSelectionCourante(m);
                        }

                        if ("delete".equals(outilActif)) {

//                            // 1) récupérer la vue AVANT suppression
//                            IVueMeuble m = controleur.obtenirVueMeuble(index);

                            controleur.supprimerMeuble(index);

                            // 3) enregistrer la commande Undo/Redo
                            if (gestionnaireAnnulation != null && m != null) {
                                CommandeSupprimerMeuble cmd = new CommandeSupprimerMeuble(controleur, m);
                                gestionnaireAnnulation.enregistrer(cmd);
                            }

                            repaint();
                        } else {
                            meubleEnDeplacementIndex = index;
                            dragOffsetX = xPouces - m.getX();
                            dragOffsetY = yPouces - m.getY();
                            enModeDrag = true;
                            // 🔥 position de départ pour Undo
                            dragStartX = m.getX();
                            dragStartY = m.getY();
                            repaint();
                        }
                    } else {
                        // Aucun meuble → vérifier si on est dans la pièce
                        Rectangle rectPiece = pieceRectPixels();
                        if (rectPiece.contains(e.getPoint())) {
                            if (selectionService != null && controleur != null) {
                                IVuePiece vuePiece = controleur.getPiece();
                                selectionService.setSelectionCourante(vuePiece);
                            }
                        } else {
                            // Clic vraiment sur le vide → aucune sélection
                            if (selectionService != null) {
                                selectionService.clearSelection();
                            }
                        }
                    }
                }
            }
            
            @Override public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    enModePan = false;
                } else if (SwingUtilities.isLeftMouseButton(e)) {

                    // 🔥 si on vient de finir un drag, on enregistre une commande Undo/Redo
                    if (enModeDrag && controleur != null && gestionnaireAnnulation != null
                            && meubleEnDeplacementIndex >= 0) {

                        IVueMeuble m = controleur.obtenirVueMeuble(meubleEnDeplacementIndex);
                        double endX = m.getX();
                        double endY = m.getY();

                        // on évite d'enregistrer si rien n'a bougé
                        if (endX != dragStartX || endY != dragStartY) {
                            CommandeDeplacerMeuble cmd = new CommandeDeplacerMeuble(
                                    controleur,
                                    meubleEnDeplacementIndex,
                                    dragStartX, dragStartY,
                                    endX, endY
                            );
                            gestionnaireAnnulation.enregistrer(cmd);
                        }
                    }

                    enModeDrag = false;
                    meubleEnDeplacementIndex = -1;
                    repaint();
                }
            }

        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                // simple mouvement de souris → juste mettre à jour les coords
                updateCoordLabel(e.getX(), e.getY());
            }

            @Override public void mouseDragged(MouseEvent e) {
                updateCoordLabel(e.getX(), e.getY());  // mettre à jour aussi pendant drag

                if (SwingUtilities.isRightMouseButton(e) && enModePan) {
                    int dx = e.getX() - lastPanX;
                    int dy = e.getY() - lastPanY;
                    viewOffsetX += dx;
                    viewOffsetY += dy;
                    lastPanX = e.getX();
                    lastPanY = e.getY();
                    repaint();
                } else if (SwingUtilities.isLeftMouseButton(e) && enModeDrag && 
                          meubleEnDeplacementIndex >= 0 && controleur != null) {
                    double newX = screenToWorldX(e.getX()) - dragOffsetX;
                    double newY = screenToWorldY(e.getY()) - dragOffsetY;
                    controleur.deplacerMeuble(meubleEnDeplacementIndex, newX, newY);

                    if (selectionService != null) {
                        IVueMeuble m = controleur.obtenirVueMeuble(meubleEnDeplacementIndex);
                        selectionService.setSelectionCourante(m);
                    }

                    repaint();
                }
            }
        });

    }

    public void setCoordLabel(JLabel coordLabel) {
        this.coordLabel = coordLabel;
    }

    /* =============== API utilisée par ToolPanel =============== */
    public void setMode(String mode) { this.currentMode = mode; repaint(); }
    public double getPieceLargeurPouces()  { return pieceLargeurPouces; }
    public double getPieceLongueurPouces() { return pieceLongueurPouces; }

    public void setPieceDimensionsPouces(double largeur, double longueur) {
        if (largeur <= 0 || longueur <= 0 || controleur == null) return;
        controleur.definirPiece(longueur, largeur);
        var vuePiece = controleur.getPiece();
        if (vuePiece != null) {
            this.pieceLargeurPouces = vuePiece.getLargeur();
            this.pieceLongueurPouces = vuePiece.getLongueur();
        }
        if (selectionService != null) {
            selectionService.setSelectionCourante(vuePiece);
        }
        repaint();
    }

//    public void ajouterMeuble(String type) {
//        if (type == null || controleur == null) return;
//        controleur.ajouterMeubleCentre(type);
//        repaint();
//    }

    public void ajouterMeuble(String type) {
        if (type == null || controleur == null) return;

        // 1) ajouter le meuble
        controleur.ajouterMeubleCentre(type);

        // 2) récupérer la vue du meuble ajouté (dernier de la liste)
        java.util.List<IVueMeuble> meubles = controleur.listerMeubles();
        if (!meubles.isEmpty() && gestionnaireAnnulation != null) {
            IVueMeuble m = meubles.get(meubles.size() - 1);

            // 3) enregistrer la commande d'ajout
            CommandeAjouterMeuble cmd = new CommandeAjouterMeuble(controleur, m);
            gestionnaireAnnulation.enregistrer(cmd);
        }

        repaint();
    }

    public void setOutilActif(String outil) {
        this.outilActif = outil;
    }
    /* ========================================================= */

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
    private void updateCoordLabel(int sx, int sy) {
        if (coordLabel == null) return;

        double xPouces = screenToWorldX(sx);
        double yPouces = screenToWorldY(sy);

        coordLabel.setText(String.format("x = %.1f\",  y = %.1f\"", xPouces, yPouces));
    }

    private Rectangle pieceRectPixels() {
        int w = (int) Math.round(pieceLongueurPouces * pixelsParPouce());
        int h = (int) Math.round(pieceLargeurPouces  * pixelsParPouce());
        return new Rectangle(viewOffsetX, viewOffsetY, w, h);
    }

    public void exportAsPdf(File file) throws IOException {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        // 1) On commence comme pour le PNG : on dessine l'EditorPanel dans une image
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(getBackground());
        g2.fillRect(0, 0, w, h);
        this.printAll(g2);   // ou paint(g2)
        g2.dispose();

        // 2) On crée un PDF de la même taille que l'image (en points = pixels ici)
        try (PDDocument document = new PDDocument()) {

            PDPage page = new PDPage(new PDRectangle(w, h));
            document.addPage(page);

            PDImageXObject pdImage = LosslessFactory.createFromImage(document, image);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                // Dessiner l'image en bas à gauche, taille 1:1
                contentStream.drawImage(pdImage, 0, 0, w, h);
            }

            document.save(file);
        }
    }

    public void exportAsPng(File file) throws IOException {
        // Taille actuelle du panneau
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return; // rien à dessiner
        }

        // Image en mémoire
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();

        // Même rendu que l'écran
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Fond
        g2.setColor(getBackground());
        g2.fillRect(0, 0, w, h);

        // Dessiner tout le panneau dedans
        this.printAll(g2);   // ou paint(g2);

        g2.dispose();

        // Écrire le fichier
        ImageIO.write(image, "png", file);
    }

}
