package org.example;

import org.example.domain.services.*;
import org.example.domain.vue.IVuePiece;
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

import java.io.File;
import java.io.IOException;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

public class EditorPanel extends JPanel {
    private static final int GRID_SIZE_PX = 20;          // 1 case = 20 px
    private static final double POUCES_PAR_CASE = 1.0;   // 1 case = 1 pouce

    private final ControleurHeatMyFloor controleur;

    private final GestionnaireAnnulation gestionnaireAnnulation;

    private final SelectionService selectionService;

    private JLabel coordLabel;

    // Mode debug pour visualiser les points des coins des meubles
    private boolean debugModeCoinsMeubles = true;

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

    // pour Undo/Redo
    private double dragStartX;
    private double dragStartY;

    // --- Mode création pièce irrégulière ---
    private final IrregularRoomCreationHandler irregularRoomHandler = new IrregularRoomCreationHandler();
    private final IrregularRoomRenderer irregularRoomRenderer = new IrregularRoomRenderer(irregularRoomHandler);

    // === Listeners de sélection ===
    public interface ElementSelectionListener { void onElementSelectionChanged(int newIndex); }
    private final List<ElementSelectionListener> elementSelectionListeners = new ArrayList<>();
    public void addElementSelectionListener(ElementSelectionListener l) { if (l != null) elementSelectionListeners.add(l); }
    public void removeElementSelectionListener(ElementSelectionListener l) { elementSelectionListeners.remove(l); }

    public interface MeubleSelectionListener { void onMeubleSelectionChanged(int newIndex); }
    private final List<MeubleSelectionListener> meubleSelectionListeners = new ArrayList<>();
    public void addMeubleSelectionListener(MeubleSelectionListener l) { if (l != null) meubleSelectionListeners.add(l); }
    public void removeMeubleSelectionListener(MeubleSelectionListener l) { meubleSelectionListeners.remove(l); }

    /** Helper pour notifier les listeners d'un changement de sélection */
    private <T> void notifierListeners(List<T> listeners, java.util.function.Consumer<T> action) {
        for (T listener : listeners) {
            action.accept(listener);
        }
    }

    public interface PieceCreationListener { void onPieceCreationUpdate(); }
    private final List<PieceCreationListener> pieceCreationListeners = new ArrayList<>();
    public void addPieceCreationListener(PieceCreationListener l) {
        if (l != null) {
            pieceCreationListeners.add(l);
            irregularRoomHandler.addPieceCreationListener(() -> {
                for (PieceCreationListener listener : pieceCreationListeners) {
                    listener.onPieceCreationUpdate();
                }
            });
        }
    }
    public void removePieceCreationListener(PieceCreationListener l) { pieceCreationListeners.remove(l); }

    // === Listener pour la sélection de point ===
    public interface PointSelectionListener { void onPointSelectionChanged(); }
    private final List<PointSelectionListener> pointSelectionListeners = new ArrayList<>();
    public void addPointSelectionListener(PointSelectionListener l) {
        if (l != null) {
            pointSelectionListeners.add(l);
            irregularRoomHandler.addPointSelectionListener(() -> {
                for (PointSelectionListener listener : pointSelectionListeners) {
                    listener.onPointSelectionChanged();
                }
            });
        }
    }

    /** Met à jour la sélection d'élément chauffant et notifie les listeners. */
    public void setElementSelectionIndex(int idx) {
        if (this.elementSelectionneIndex != idx) {
            this.elementSelectionneIndex = idx;
            notifierListeners(elementSelectionListeners, l -> l.onElementSelectionChanged(idx));
        }
        repaint();
    }

    /** Met à jour la sélection de meuble et notifie les listeners éventuels. */
    public void setMeubleSelectionIndex(int idx) {
        if (this.meubleSelectionneIndex != idx) {
            this.meubleSelectionneIndex = idx;
            notifierListeners(meubleSelectionListeners, l -> l.onMeubleSelectionChanged(idx));
        }
        repaint();
    }

    /* ---------- Constructeurs ---------- */
    public EditorPanel(SelectionService selectionService) { this(null,null,null); }

    public EditorPanel(ControleurHeatMyFloor controleur, SelectionService selectionService1, GestionnaireAnnulation gestionnaireAnnulation) {
        this.controleur = controleur;
        this.selectionService = selectionService1;
        this.gestionnaireAnnulation = gestionnaireAnnulation;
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
                zoomLevel = Math.max(0.0001, zoomLevel);

                double factor = zoomLevel / oldZoom;
                int mx = e.getX(), my = e.getY();
                viewOffsetX = (int) Math.round(mx - (mx - viewOffsetX) * factor);
                viewOffsetY = (int) Math.round(my - (my - viewOffsetY) * factor);
                repaint();
            }
        });

        // Gestion de la touche Échap pour annuler le mode création
        setFocusable(true);
        addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(java.awt.event.KeyEvent e) {
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ESCAPE && estEnModeCreation()) {
                    annulerModeCreationPieceIrreguliere();
                }
            }
        });

        // Gestion clics / drag
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                        // En mode création, clic droit supprime le point le plus proche (si au moins 4 points)
                        // OU permet le panning si on ne clique pas sur un point
                        if (estEnModeCreation()) {
                            double[] coords = mouseToWorldCoords(e);
                            double seuil = calculerSeuilSelection();

                            boolean handled = irregularRoomHandler.handleMousePressed(coords[0], coords[1], true, false, seuil);
                            if (handled) {
                                repaint();
                                return;
                            }
                            // Si on ne clique pas sur un point, permettre le panning
                        }
                    enModePan = true;
                    lastPanX = e.getX();
                    lastPanY = e.getY();
                }
                else if (SwingUtilities.isLeftMouseButton(e) && controleur != null) {
                        double[] coords = mouseToWorldCoords(e);
                        double xPouces = coords[0];
                        double yPouces = coords[1];

                        // Mode création pièce irrégulière : priorité absolue
                        if (estEnModeCreation()) {
                            double seuil = calculerSeuilSelection();

                            boolean handled = irregularRoomHandler.handleMousePressed(xPouces, yPouces, false, e.isControlDown(), seuil);
                            if (handled) {
                                dragStartX = xPouces;
                                dragStartY = yPouces;
                                repaint();
                                return;
                            }
                            // Si on ne clique ni sur un point ni sur une arête, ne rien faire
                            return;
                        }

                    // 1) Priorité aux drains (petite zone autour)
                    ControleurHeatMyFloor.ResultatRechercheDrain resultatDrain =
                            controleur.trouverDrainAu(xPouces, yPouces, RAYON_SELECTION_DRAIN);

                    if (resultatDrain != null) {
                        if ("delete".equals(outilActif)) {
                            try {
                                controleur.supprimerDrainMeuble(resultatDrain.indexMeuble, resultatDrain.indexDrain);
                                drainSelectionne = null;
                                if (selectionService != null) {
                                    selectionService.clearSelection();
                                }
                                repaint();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(EditorPanel.this,
                                        "Erreur lors de la suppression du drain: " + ex.getMessage(),
                                        "Erreur", JOptionPane.ERROR_MESSAGE);
                            }
                        }
                        else {
                            drainSelectionne = resultatDrain;
                            drainEnDeplacement = resultatDrain;
                            if (selectionService != null) {
                                selectionService.setSelectionCourante(resultatDrain);
                            }
                            setMeubleSelectionIndex(-1);
                            setElementSelectionIndex(-1);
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
                        // 2) Ensuite, éléments chauffants muraux
                        int indexElem = controleur.trouverElementChauffantAu(xPouces, yPouces);
                        if (indexElem >= 0) {
                            // sélection visuelle + synchronisation ToolPanel
                            setElementSelectionIndex(indexElem);
                            // on enlève la sélection de meuble et drain éventuelles
                            effacerToutesSelections(true);

                            if ("delete".equals(outilActif)) {
                                try {
                                    controleur.supprimerElementChauffant(indexElem);
                                    // après suppression on nettoie la sélection
                                    setElementSelectionIndex(-1);
                                    repaint();
                                } catch (Exception ex) {
                                    JOptionPane.showMessageDialog(
                                            EditorPanel.this,
                                            "Erreur lors de la suppression de l'élément chauffant : " + ex.getMessage(),
                                            "Erreur",
                                            JOptionPane.ERROR_MESSAGE
                                    );
                                }
                            } else {
                                // début d'un déplacement de l'élément le long du mur
                                enDragElement = true;
                            }
                        } else {
                            // 3) Sinon, on regarde les meubles
                            int index = controleur.trouverMeubleAu(xPouces, yPouces);

                            if (index >= 0) {

                                IVueMeuble m = controleur.obtenirVueMeuble(index);

                                if (selectionService != null) {
                                    selectionService.setSelectionAvecIndex(m, index);
                                }
                                // sélection visuelle
                                setMeubleSelectionIndex(index);
                                // plus d'élément chauffant sélectionné, on enlève la sélection de drain éventuelle
                                setElementSelectionIndex(-1);
                                drainSelectionne = null;

                                if ("delete".equals(outilActif)) {

                                    controleur.supprimerMeuble(index);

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
                                    // position de départ pour Undo
                                    dragStartX = m.getX();
                                    dragStartY = m.getY();
                                    repaint();
                                }
                            } else {
                                // 4) Clic dans la pièce mais ni meuble, ni élément, ni drain
                                effacerToutesSelections(true);
                                repaint();

                                Rectangle rectPiece = pieceRectPixels();
                                if (rectPiece.contains(e.getPoint())) {
                                    if (selectionService != null && controleur != null) {
                                        IVuePiece vuePiece = controleur.getPiece();
                                        selectionService.setSelectionCourante(vuePiece);
                                    }
                                } else {
                                    // clic vraiment sur le vide
                                    if (selectionService != null) {
                                        selectionService.clearSelection();
                                    }
                                }
                            }
                        }
                    }
                }
            }

            @Override public void mouseReleased(MouseEvent e) {
                // Réinitialiser le drag de point en mode création
                if (estEnModeCreation()) {
                    irregularRoomHandler.handleMouseReleased();
                    return;
                }

                if (SwingUtilities.isRightMouseButton(e)) {
                    enModePan = false;
                } else if (SwingUtilities.isLeftMouseButton(e)) {

                    // si on vient de finir un drag de meuble, enregistrer Undo/Redo
                    if (enModeDrag && controleur != null && gestionnaireAnnulation != null
                            && meubleEnDeplacementIndex >= 0) {

                        IVueMeuble m = controleur.obtenirVueMeuble(meubleEnDeplacementIndex);
                        double endX = m.getX();
                        double endY = m.getY();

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
                    enDragElement = false;
                    meubleEnDeplacementIndex = -1;
                    drainEnDeplacement = null;
                    repaint();
                }
            }

        });

        // Drag
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                updateCoordLabel(e.getX(), e.getY());

                // Mettre à jour l'arête survolée et le point survolé en mode création
                if (estEnModeCreation()) {
                    double[] coords = mouseToWorldCoords(e);
                    double seuil = calculerSeuilSelection();
                    irregularRoomHandler.handleMouseMoved(coords[0], coords[1], seuil);
                    repaint();
                }
            }

            @Override public void mouseDragged(MouseEvent e) {
                updateCoordLabel(e.getX(), e.getY());

                // Gérer le drag d'un point en mode création
                if (estEnModeCreation()) {
                    double[] coords = mouseToWorldCoords(e);
                    irregularRoomHandler.handleMouseDragged(coords[0], coords[1]);
                    repaint();
                    return;
                }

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
                        controleur.deplacerDrainMeuble(drainEnDeplacement.indexMeuble, drainEnDeplacement.indexDrain, newX, newY);
                        if (selectionService != null) {
                            selectionService.setSelectionCourante(
                                    new ControleurHeatMyFloor.ResultatRechercheDrain(drainEnDeplacement.indexMeuble, drainEnDeplacement.indexDrain)
                            );
                        }
                        repaint();
                    } else if (meubleEnDeplacementIndex >= 0) {
                        double newX = screenToWorldX(e.getX()) - dragOffsetX;
                        double newY = screenToWorldY(e.getY()) - dragOffsetY;
                        controleur.deplacerMeuble(meubleEnDeplacementIndex, newX, newY);

                        if (selectionService != null) {
                            IVueMeuble m = controleur.obtenirVueMeuble(meubleEnDeplacementIndex);
                            selectionService.setSelectionAvecIndex(m, meubleEnDeplacementIndex);
                        }

                        repaint();
                    }
                }

                // Drag d'un élément chauffant mural (déplacement de l'offset)
                if (controleur != null && elementSelectionneIndex >= 0 && enDragElement) {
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

        SwingUtilities.invokeLater(() -> {
            ajusterZoomPourAfficherPiece();
            repaint();
        });

    }

    public void setCoordLabel(JLabel coordLabel) {
        this.coordLabel = coordLabel;
    }

    /* =============== API utilisée par ToolPanel / App =============== */
    public void setMode(String mode) { this.currentMode = mode; repaint(); }
    public double getPieceLargeurPouces()  { return pieceLargeurPouces; }
    public double getPieceLongueurPouces() { return pieceLongueurPouces; }
    public ControleurHeatMyFloor getControleur() { return controleur; }

    public int getElementSelectionneIndex() { return elementSelectionneIndex; }
    public int getMeubleSelectionneIndex()  { return meubleSelectionneIndex; }

    // TODO: Gérer la modification des pièces irrégulières dans cette méthode
    // Actuellement, cette méthode ne fonctionne que pour les pièces rectangulaires.
    public void setPieceDimensionsPouces(double largeur, double longueur) {
        if (largeur <= 0 || longueur <= 0 || controleur == null) return;
        // TODO: Vérifier si la pièce est irrégulière et utiliser une méthode appropriée
        controleur.definirPiece(longueur, largeur);
        org.example.domain.vue.IVuePiece vuePiece = controleur.getPiece();
        if (vuePiece != null) {
            this.pieceLargeurPouces = vuePiece.getLargeur();
            this.pieceLongueurPouces = vuePiece.getLongueur();
        }
        if (selectionService != null) {
            selectionService.setSelectionCourante(vuePiece);
        }
        ajusterZoomPourAfficherPiece();
        repaint();
        SwingUtilities.invokeLater(this::centrerVue);
    }

    public void setPieceDimensionsPieds(double longueurPieds, double largeurPieds) {
        double longueurPouces = longueurPieds * 12.0;
        double largeurPouces  = largeurPieds  * 12.0;
        setPieceDimensionsPouces(largeurPouces, longueurPouces);
    }

    // Crée une NOUVELLE pièce rectangulaire : efface meubles + éléments chauffants
    public void nouvellePieceRectangulairePieds(double longueurFt, double largeurFt) {
        if (controleur == null) return;
        if (longueurFt <= 0 || largeurFt <= 0) return;

        // 1) Effacer tous les éléments chauffants et meubles
        effacerTousElementsEtMeubles();

        // 3) Redéfinir la pièce avec les nouvelles dimensions (en pieds)
        setPieceDimensionsPieds(longueurFt, largeurFt);
    }

    // Crée une NOUVELLE pièce irrégulière : efface meubles + éléments chauffants
    public void nouvellePieceIrreguliere(java.util.List<org.example.domain.models.piece.Point> sommets) {
        if (controleur == null) return;
        if (sommets == null || sommets.size() < 3) return;

        // 1) Centrer les sommets à l'origine (0,0)
        java.util.List<org.example.domain.models.piece.Point> sommetsCentres = centrerSommetsAOrigine(sommets);

        // 2) Effacer tous les éléments chauffants et meubles
        effacerTousElementsEtMeubles();

        // 4) Redéfinir la pièce avec les sommets centrés
        controleur.definirPieceIrreguliere(sommetsCentres);

        // 5) Calculer les dimensions du bounding box pour l'affichage
        double[] bbox = calculerBoundingBox(sommetsCentres);
        if (bbox != null) {
            this.pieceLongueurPouces = bbox[1] - bbox[0]; // maxX - minX
            this.pieceLargeurPouces = bbox[3] - bbox[2];  // maxY - minY
        }

        // 6) Mettre à jour la sélection
        org.example.domain.vue.IVuePiece vuePiece = controleur.getPiece();
        if (selectionService != null) {
            selectionService.setSelectionCourante(vuePiece);
        }

        // 7) Ajuster le zoom et centrer la vue sur la pièce
        ajusterZoomPourAfficherPieceIrreguliere();
        repaint();
        SwingUtilities.invokeLater(this::centrerVueIrreguliere);
    }

    /**
     * Centre les sommets à l'origine (0,0) en trouvant le minimum X et Y et en les soustrayant.
     */
    private java.util.List<org.example.domain.models.piece.Point> centrerSommetsAOrigine(
            java.util.List<org.example.domain.models.piece.Point> sommets) {
        if (sommets == null || sommets.isEmpty()) {
            return new ArrayList<>();
        }

        // Trouver les coordonnées minimales
        double minX = sommets.get(0).getX();
        double minY = sommets.get(0).getY();
        for (org.example.domain.models.piece.Point p : sommets) {
            minX = Math.min(minX, p.getX());
            minY = Math.min(minY, p.getY());
        }

        // Créer de nouveaux points centrés à l'origine
        java.util.List<org.example.domain.models.piece.Point> sommetsCentres = new ArrayList<>();
        for (org.example.domain.models.piece.Point p : sommets) {
            sommetsCentres.add(new org.example.domain.models.piece.Point(
                p.getX() - minX,
                p.getY() - minY
            ));
        }

        return sommetsCentres;
    }

    /**
     * Centre la vue sur une pièce irrégulière en calculant le centre du polygone.
     * Méthode publique pour permettre l'initialisation après chargement.
     */
    public void centrerVueIrreguliere() {
        if (controleur == null) return;

        org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
        if (forme != org.example.domain.models.piece.FormePiece.IRREGULIERE) {
            centrerVue(); // Utiliser la méthode normale pour les pièces rectangulaires
            return;
        }

        java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
        if (sommets == null || sommets.isEmpty()) return;

        // Calculer le centre du polygone (centroïde)
        double sommeX = 0, sommeY = 0;
        for (org.example.domain.models.piece.Point p : sommets) {
            sommeX += p.getX();
            sommeY += p.getY();
        }
        double centreX = sommeX / sommets.size();
        double centreY = sommeY / sommets.size();

        // Centrer la vue sur le centre du polygone
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        double ppi = pixelsParPouce();
        double centreXPx = centreX * ppi;
        double centreYPx = centreY * ppi;

        viewOffsetX = (int) Math.round(width / 2.0 - centreXPx);
        viewOffsetY = (int) Math.round(height / 2.0 - centreYPx);

        repaint();
    }

    /**
     * Initialise l'affichage de la pièce après chargement.
     * Gère à la fois les pièces rectangulaires et irrégulières.
     */
    public void initialiserAffichagePiece() {
        if (controleur == null) return;

        org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
        if (forme == null) return;

        org.example.domain.vue.IVuePiece vuePiece = controleur.getPiece();
        if (vuePiece == null) return;

        if (forme == org.example.domain.models.piece.FormePiece.IRREGULIERE) {
            // Pour les pièces irrégulières, calculer le bounding box
            java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
            if (sommets != null && !sommets.isEmpty()) {
                double[] bbox = calculerBoundingBox(sommets);
                if (bbox != null) {
                    double largeur = bbox[1] - bbox[0]; // maxX - minX
                    double hauteur = bbox[3] - bbox[2]; // maxY - minY
                    this.pieceLongueurPouces = largeur;
                    this.pieceLargeurPouces = hauteur;
                }
            }
            ajusterZoomPourAfficherPieceIrreguliere();
            SwingUtilities.invokeLater(this::centrerVueIrreguliere);
        } else {
            // Pièce rectangulaire
            this.pieceLargeurPouces = vuePiece.getLargeur();
            this.pieceLongueurPouces = vuePiece.getLongueur();
            ajusterZoomPourAfficherPiece();
            SwingUtilities.invokeLater(this::centrerVue);
        }

        if (selectionService != null) {
            selectionService.setSelectionCourante(vuePiece);
        }
        repaint();
    }

    /**
     * Ajuste le zoom pour afficher une pièce irrégulière complète.
     * Méthode publique pour permettre l'initialisation après chargement.
     */
    public void ajusterZoomPourAfficherPieceIrreguliere() {
        if (controleur == null) return;

        org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
        if (forme != org.example.domain.models.piece.FormePiece.IRREGULIERE) {
            ajusterZoomPourAfficherPiece(); // Utiliser la méthode normale pour les pièces rectangulaires
            return;
        }

        java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
        if (sommets == null || sommets.isEmpty()) return;

        // Calculer les dimensions du polygone (bounding box)
        double[] bbox = calculerBoundingBox(sommets);
        if (bbox == null) return;
        double largeur = bbox[1] - bbox[0]; // maxX - minX
        double hauteur = bbox[3] - bbox[2]; // maxY - minY

        calculerEtAppliquerZoom(largeur, hauteur);
    }

    /** Calcule et applique le zoom optimal pour afficher des dimensions données */
    private void calculerEtAppliquerZoom(double largeurPouces, double hauteurPouces) {
        int panelW = getWidth();
        int panelH = getHeight();
        if (panelW <= 0 || panelH <= 0) return;

        int margin = 80;
        int dispoW = panelW - margin;
        int dispoH = panelH - margin;
        if (dispoW <= 0 || dispoH <= 0) return;

        double basePpi = GRID_SIZE_PX / POUCES_PAR_CASE;
        double pieceWPx = largeurPouces * basePpi;
        double pieceHPx = hauteurPouces * basePpi;

        if (pieceWPx <= 0 || pieceHPx <= 0) return;

        double zoomX = dispoW / pieceWPx;
        double zoomY = dispoH / pieceHPx;

        double newZoom = Math.min(zoomX, zoomY);
        newZoom = Math.max(0.05, newZoom);

        zoomLevel = newZoom;
    }


    public void ajouterMeuble(String type) {
        if (type == null || controleur == null) return;

        controleur.ajouterMeubleCentre(type);

        java.util.List<IVueMeuble> meubles = controleur.listerMeubles();
        if (!meubles.isEmpty() && gestionnaireAnnulation != null) {
            IVueMeuble m = meubles.get(meubles.size() - 1);

            CommandeAjouterMeuble cmd = new CommandeAjouterMeuble(controleur, m);
            gestionnaireAnnulation.enregistrer(cmd);
        }
        repaint();
    }

    public void setOutilActif(String outil) {
        this.outilActif = outil;
    }

    /**
     * Active le mode création de pièce irrégulière.
     * Initialise avec 4 points formant un rectangle par défaut.
     */
    public void activerModeCreationPieceIrreguliere() {
        irregularRoomHandler.activer();
        repaint();
    }

    /**
     * Annule le mode création de pièce irrégulière.
     */
    public void annulerModeCreationPieceIrreguliere() {
        irregularRoomHandler.annuler();
        repaint();
    }

    /**
     * Finalise la création de la pièce irrégulière avec les points collectés.
     * @return true si la création a réussi, false sinon
     */
    public boolean finaliserCreationPieceIrreguliere() {
        if (!irregularRoomHandler.peutFinaliser()) {
            // Message d'erreur autorisé (erreur de validation)
            JOptionPane.showMessageDialog(this,
                "Une pièce irrégulière doit avoir au moins 3 sommets.",
                "Erreur",
                JOptionPane.ERROR_MESSAGE);
            return false;
        }

        // Créer directement sans confirmation (l'utilisateur a déjà activé le mode volontairement)
        nouvellePieceIrreguliere(irregularRoomHandler.getSommetsPourFinalisation());
        irregularRoomHandler.annuler();
        return true;
    }

    /**
     * Vérifie si on est en mode création de pièce irrégulière.
     */
    public boolean estEnModeCreationPieceIrreguliere() {
        return irregularRoomHandler.isActive();
    }

    /**
     * Obtient le nombre de sommets en cours de création.
     */
    public int getNombreSommetsEnCours() {
        return irregularRoomHandler.getNombreSommetsEnCours();
    }

    /**
     * Obtient l'index du point sélectionné pour édition.
     */
    public Integer getPointSélectionnéIndex() {
        return irregularRoomHandler.getPointSélectionnéIndex();
    }

    /**
     * Obtient le point sélectionné pour édition.
     */
    public org.example.domain.models.piece.Point getPointSélectionné() {
        return irregularRoomHandler.getPointSélectionné();
    }

    /**
     * Définit la position du point sélectionné.
     */
    public void setPositionPointSélectionné(double x, double y) {
        irregularRoomHandler.setPositionPointSélectionné(x, y);
        repaint();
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

    public void refresh() { repaint(); }

    /* ======================== Rendu ======================== */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawPiece(g2);                // 1) pièce
        drawMurs(g2);                 // 1.5) numéros des murs
        drawGridInsidePiece(g2);      // 2) grille
        drawElementsChauffants(g2);   // 3) éléments chauffants (sous les meubles)
        drawMeubles(g2);              // 4) meubles
        drawDrains(g2);               // 5) drains
        // 6) points en cours de création
        if (estEnModeCreation()) {
            irregularRoomRenderer.render(g2, viewOffsetX, viewOffsetY, pixelsParPouce());
        }
        drawInfo(g2);
        g2.dispose();
    }

    private void drawPiece(Graphics2D g2) {
        if (controleur == null || estEnModeCreation()) return;

        org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
        if (forme == null) return;

        double ppi = pixelsParPouce();

        if (forme == org.example.domain.models.piece.FormePiece.RECTANGULAIRE) {
            // Pièce rectangulaire : dessin comme avant
        Rectangle r = pieceRectPixels();

        Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.08f));
        g2.setColor(Color.BLACK);
        g2.fill(r);
        g2.setComposite(old);

        g2.setColor(new Color(120, 120, 120));
        g2.setStroke(new BasicStroke(2f));
        g2.draw(r);
        } else if (forme == org.example.domain.models.piece.FormePiece.IRREGULIERE) {
            // Pièce irrégulière : dessin du polygone
            java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
            if (sommets == null || sommets.isEmpty()) return;

            // Convertir les sommets en coordonnées écran
            int[][] coords = convertirPointsEnEcran(sommets);
            if (coords == null) return;
            java.awt.Polygon poly = new java.awt.Polygon(coords[0], coords[1], sommets.size());

            // Remplir le polygone
            Composite old = g2.getComposite();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.08f));
            g2.setColor(Color.BLACK);
            g2.fill(poly);
            g2.setComposite(old);

            // Dessiner le contour
            g2.setColor(new Color(120, 120, 120));
            g2.setStroke(new BasicStroke(2f));
            g2.draw(poly);
        }
    }

    /**
     * Dessine les numéros des murs près de chaque mur pour faciliter l'identification.
     */
    private void drawMurs(Graphics2D g2) {
        if (controleur == null || estEnModeCreation()) return;

        java.util.List<org.example.domain.models.piece.Mur> murs = controleur.listerMurs();
        if (murs == null || murs.isEmpty()) return;

        double ppi = pixelsParPouce();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Style pour les numéros
        Font font = getFont();
        if (font == null) font = new Font("Arial", Font.BOLD, 12);
        g2.setFont(font.deriveFont(Font.BOLD, (float) Math.max(10, 12 * zoomLevel)));
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < murs.size(); i++) {
            org.example.domain.models.piece.Mur mur = murs.get(i);
            org.example.domain.models.piece.Point debut = mur.getDebut();
            org.example.domain.models.piece.Point fin = mur.getFin();

            // Calculer le point milieu du mur
            double midX = (debut.getX() + fin.getX()) / 2.0;
            double midY = (debut.getY() + fin.getY()) / 2.0;

            // Convertir en coordonnées écran
            int screenX = (int) Math.round(viewOffsetX + midX * ppi);
            int screenY = (int) Math.round(viewOffsetY + midY * ppi);

            // Calculer la direction perpendiculaire pour décaler le numéro vers l'extérieur
            double dx = fin.getX() - debut.getX();
            double dy = fin.getY() - debut.getY();
            double length = Math.sqrt(dx * dx + dy * dy);

            if (length > 0) {
                // Vecteur perpendiculaire normalisé (tourné de 90°)
                double perpX = -dy / length;
                double perpY = dx / length;

                // Décaler de 15 pixels vers l'extérieur
                double offsetPixels = 15.0 / ppi;
                double offsetX = midX + perpX * offsetPixels;
                double offsetY = midY + perpY * offsetPixels;

                screenX = (int) Math.round(viewOffsetX + offsetX * ppi);
                screenY = (int) Math.round(viewOffsetY + offsetY * ppi);
            }

            // Dessiner un fond semi-transparent pour le numéro
            String numStr = String.valueOf(i);
            int textWidth = fm.stringWidth(numStr);
            int textHeight = fm.getAscent();
            int padding = 4;

            g2.setColor(new Color(255, 255, 255, 200));
            g2.fillRoundRect(screenX - textWidth / 2 - padding,
                           screenY - textHeight / 2 - padding,
                           textWidth + padding * 2,
                           textHeight + padding * 2,
                           4, 4);

            // Dessiner le numéro
            g2.setColor(new Color(50, 50, 50));
            g2.drawString(numStr,
                         screenX - textWidth / 2,
                         screenY + textHeight / 2 - fm.getDescent());
        }
    }

    private void drawGridInsidePiece(Graphics2D g2) {
        // Ne pas afficher la grille de la pièce existante si on est en mode création de pièce irrégulière
        if (estEnModeCreation()) return;

        Shape oldClip = g2.getClip();

        // Définir le clip selon le type de pièce
        Shape clipShape = null;
        if (controleur != null) {
            org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
            if (forme == org.example.domain.models.piece.FormePiece.IRREGULIERE) {
                // Pour les pièces irrégulières, utiliser le polygone comme clip
                java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
                if (sommets != null && !sommets.isEmpty()) {
                    int[][] coords = convertirPointsEnEcran(sommets);
                    if (coords == null) return;
                    clipShape = new java.awt.Polygon(coords[0], coords[1], sommets.size());
                } else {
                    // Pas de sommets, ne pas dessiner de grille
                    return;
                }
            } else {
                // Pour les pièces rectangulaires, utiliser le rectangle comme avant
                clipShape = pieceRectPixels();
            }
        } else {
            clipShape = pieceRectPixels();
        }

        if (clipShape == null) {
            return;
        }

        // Créer une Area pour le clipping (plus robuste que Polygon seul)
        java.awt.geom.Area clipArea = new java.awt.geom.Area(clipShape);

        // Intersecter avec les limites de la fenêtre pour éviter de dessiner en dehors
        java.awt.Rectangle bounds = new java.awt.Rectangle(0, 0, getWidth(), getHeight());
        java.awt.geom.Area windowArea = new java.awt.geom.Area(bounds);
        clipArea.intersect(windowArea);

        // Appliquer le nouveau clip (remplacer complètement l'ancien)
        g2.setClip(clipArea);

        int step = (int) Math.round(GRID_SIZE_PX * zoomLevel);
        if (step < 2) step = 2;

        int width = getWidth(), height = getHeight();
        int startX = ((viewOffsetX % step) + step) % step;
        int startY = ((viewOffsetY % step) + step) % step;

        g2.setColor(gridColor);
        g2.setStroke(new BasicStroke(1f));

        // Dessiner la grille (sera automatiquement clippée par le polygone)
        for (int x = startX; x < width; x += step) {
            g2.drawLine(x, 0, x, height);
        }
        for (int y = startY; y < height; y += step) {
            g2.drawLine(0, y, width, y);
        }

        // Restaurer l'ancien clip
        g2.setClip(oldClip);
    }

    private void drawElementsChauffants(Graphics2D g2) {
        if (controleur == null || estEnModeCreation()) return;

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
        if (controleur == null || estEnModeCreation()) return;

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

            // Mode debug : dessiner les 4 coins du meuble
            if (debugModeCoinsMeubles) {
                drawCoinsMeubleDebug(g2, m, x, y, w, h);
            }
        }
    }

    /**
     * Dessine les 4 coins d'un meuble en mode debug.
     * @param g2 Graphics2D pour le dessin
     * @param m le meuble
     * @param x position X en pixels
     * @param y position Y en pixels
     * @param w largeur en pixels
     * @param h hauteur en pixels
     */
    private void drawCoinsMeubleDebug(Graphics2D g2, IVueMeuble m, int x, int y, int w, int h) {
        // Sauvegarder les paramètres de dessin
        Stroke oldStroke = g2.getStroke();
        Color oldColor = g2.getColor();

        // Couleur pour les points de debug (rouge vif)
        g2.setColor(Color.RED);
        g2.setStroke(new BasicStroke(2f));

        int pointSize = 6; // Taille des points en pixels

        // Calculer les 4 coins en coordonnées pixels
        int coinBasGaucheX = x;
        int coinBasGaucheY = y + h;
        int coinBasDroitX = x + w;
        int coinBasDroitY = y + h;
        int coinHautDroitX = x + w;
        int coinHautDroitY = y;
        int coinHautGaucheX = x;
        int coinHautGaucheY = y;

        // Dessiner les 4 coins
        g2.fillOval(coinBasGaucheX - pointSize/2, coinBasGaucheY - pointSize/2, pointSize, pointSize);
        g2.fillOval(coinBasDroitX - pointSize/2, coinBasDroitY - pointSize/2, pointSize, pointSize);
        g2.fillOval(coinHautDroitX - pointSize/2, coinHautDroitY - pointSize/2, pointSize, pointSize);
        g2.fillOval(coinHautGaucheX - pointSize/2, coinHautGaucheY - pointSize/2, pointSize, pointSize);

        // Dessiner un cercle autour de chaque point pour mieux les voir
        g2.setColor(new Color(255, 0, 0, 100)); // Rouge transparent
        int circleSize = pointSize * 3;
        g2.drawOval(coinBasGaucheX - circleSize/2, coinBasGaucheY - circleSize/2, circleSize, circleSize);
        g2.drawOval(coinBasDroitX - circleSize/2, coinBasDroitY - circleSize/2, circleSize, circleSize);
        g2.drawOval(coinHautDroitX - circleSize/2, coinHautDroitY - circleSize/2, circleSize, circleSize);
        g2.drawOval(coinHautGaucheX - circleSize/2, coinHautGaucheY - circleSize/2, circleSize, circleSize);

        // Restaurer les paramètres
        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
    }

    /**
     * Active ou désactive le mode debug pour visualiser les coins des meubles.
     * @param active true pour activer, false pour désactiver
     */
    public void setDebugModeCoinsMeubles(boolean active) {
        this.debugModeCoinsMeubles = active;
        repaint();
    }

    /**
     * Retourne l'état du mode debug pour les coins des meubles.
     * @return true si le mode debug est actif
     */
    public boolean isDebugModeCoinsMeubles() {
        return debugModeCoinsMeubles;
    }

    private void drawDrains(Graphics2D g2) {
        if (controleur == null || estEnModeCreation()) return;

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

                        // position du centre en pixels
                        int x = (int) Math.round(viewOffsetX + d.getX() * ppi);
                        int y = (int) Math.round(viewOffsetY + d.getY() * ppi);

                        // ---- 🔥 rayon basé sur le diamètre du modèle ----
                        double diamPouces = d.getDiametrePouces();   // getter ajouté dans Drain
                        if (diamPouces <= 0) {
                            diamPouces = 1.0;                       // valeur de secours
                        }
                        double rayonPouces = diamPouces / 2.0;

                        int rayonPxMin = 4;                          // toujours visible
                        int rayonPx = (int) Math.max(
                                rayonPxMin,
                                Math.round(rayonPouces * ppi)        // pouces -> pixels
                        );
                        // ------------------------------------------------

                        boolean selected = (drainSelectionne != null &&
                                drainSelectionne.indexMeuble == i &&
                                drainSelectionne.indexDrain == j) ||
                                (drainEnDeplacement != null &&
                                        drainEnDeplacement.indexMeuble == i &&
                                        drainEnDeplacement.indexDrain == j);

                        if (selected) {
                            g2.setColor(new Color(255, 200, 200, 150));
                            g2.fillOval(x - rayonPx - 3, y - rayonPx - 3,
                                    (rayonPx + 3) * 2, (rayonPx + 3) * 2);

                            g2.setColor(new Color(220, 50, 50));
                            g2.fillOval(x - rayonPx, y - rayonPx,
                                    rayonPx * 2, rayonPx * 2);

                            g2.setColor(new Color(255, 0, 0));
                            g2.setStroke(new BasicStroke(3f));
                            g2.drawOval(x - rayonPx, y - rayonPx,
                                    rayonPx * 2, rayonPx * 2);
                        } else {
                            g2.setColor(new Color(200, 200, 255, 120));
                            g2.fillOval(x - rayonPx - 2, y - rayonPx - 2,
                                    (rayonPx + 2) * 2, (rayonPx + 2) * 2);

                            g2.setColor(new Color(80, 100, 220));
                            g2.fillOval(x - rayonPx, y - rayonPx,
                                    rayonPx * 2, rayonPx * 2);

                            g2.setColor(new Color(30, 50, 180));
                            g2.setStroke(new BasicStroke(2.5f));
                            g2.drawOval(x - rayonPx, y - rayonPx,
                                    rayonPx * 2, rayonPx * 2);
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
        if (!estEnModeCreation()) {
        g2.drawString("Ctrl + Molette pour zoomer | Clic droit = panning", 10, 60);
        }
    }

    /* ======================== Helpers ======================== */
    private double pixelsParPouce() { return zoomLevel * GRID_SIZE_PX / POUCES_PAR_CASE; }
    private double screenToWorldX(int sx) { return (sx - viewOffsetX) / pixelsParPouce(); }
    private double screenToWorldY(int sy) { return (sy - viewOffsetY) / pixelsParPouce(); }

    /** Convertit les coordonnées de la souris en coordonnées monde (pouces) */
    private double[] mouseToWorldCoords(MouseEvent e) {
        return new double[]{screenToWorldX(e.getX()), screenToWorldY(e.getY())};
    }

    /** Calcule le seuil de sélection pour le mode création (8 pixels en pouces) */
    private double calculerSeuilSelection() {
        return 8.0 / pixelsParPouce();
    }

    /** Vérifie si on est en mode création et retourne true si oui (pour early return) */
    private boolean estEnModeCreation() {
        return irregularRoomHandler.isActive();
    }

    /**
     * Calcule le bounding box (minX, maxX, minY, maxY) d'une liste de points.
     * @return tableau [minX, maxX, minY, maxY] ou null si la liste est vide
     */
    private double[] calculerBoundingBox(java.util.List<org.example.domain.models.piece.Point> points) {
        if (points == null || points.isEmpty()) return null;

        double minX = points.get(0).getX();
        double maxX = points.get(0).getX();
        double minY = points.get(0).getY();
        double maxY = points.get(0).getY();

        for (org.example.domain.models.piece.Point p : points) {
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
        }

        return new double[]{minX, maxX, minY, maxY};
    }

    /**
     * Efface tous les éléments chauffants et meubles de la pièce.
     */
    private void effacerTousElementsEtMeubles() {
        if (controleur == null) return;

        var elems = controleur.listerElementsChauffants();
        for (int i = elems.size() - 1; i >= 0; i--) {
            controleur.supprimerElementChauffant(i);
        }

        var meubles = controleur.listerMeubles();
        for (int i = meubles.size() - 1; i >= 0; i--) {
            controleur.supprimerMeuble(i);
        }
    }

    /**
     * Convertit une liste de points en coordonnées écran (pixels).
     * @return tableau de deux tableaux [xPoints[], yPoints[]] ou null si la liste est vide
     */
    private int[][] convertirPointsEnEcran(java.util.List<org.example.domain.models.piece.Point> points) {
        if (points == null || points.isEmpty()) return null;

        double ppi = pixelsParPouce();
        int[] xPoints = new int[points.size()];
        int[] yPoints = new int[points.size()];

        for (int i = 0; i < points.size(); i++) {
            org.example.domain.models.piece.Point p = points.get(i);
            xPoints[i] = (int) Math.round(viewOffsetX + p.getX() * ppi);
            yPoints[i] = (int) Math.round(viewOffsetY + p.getY() * ppi);
        }

        return new int[][]{xPoints, yPoints};
    }

    /**
     * Efface toutes les sélections (drain, élément, meuble).
     * @param clearSelectionService si true, efface aussi la sélection du service
     */
    private void effacerToutesSelections(boolean clearSelectionService) {
        drainSelectionne = null;
        setElementSelectionIndex(-1);
        setMeubleSelectionIndex(-1);
        if (clearSelectionService && selectionService != null) {
            if (selectionService.getSelectionCourante() instanceof ControleurHeatMyFloor.ResultatRechercheDrain) {
                selectionService.clearSelection();
            }
        }
    }
    private void updateCoordLabel(int sx, int sy) {
        if (coordLabel == null) return;

        double xPouces = screenToWorldX(sx);
        double yPouces = screenToWorldY(sy);

        // Utiliser OptionsApplication pour afficher dans l'unité sélectionnée
        OptionsApplication.UniteImperiale unite = OptionsApplication.getUniteCourante();
        double xConverti = OptionsApplication.convertirDepuisPouces(xPouces, unite);
        double yConverti = OptionsApplication.convertirDepuisPouces(yPouces, unite);

        String symbole = unite == OptionsApplication.UniteImperiale.POUCES ? "\"" :
                        unite == OptionsApplication.UniteImperiale.PIEDS ? "ft" : "cm";

        coordLabel.setText(String.format("x = %.1f %s,  y = %.1f %s", xConverti, symbole, yConverti, symbole));
    }

    private Rectangle pieceRectPixels() {
        // Pour les pièces irrégulières, calculer un rectangle englobant
        if (controleur != null) {
            org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
            if (forme == org.example.domain.models.piece.FormePiece.IRREGULIERE) {
                java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
                if (sommets != null && !sommets.isEmpty()) {
                    double[] bbox = calculerBoundingBox(sommets);
                    if (bbox == null) {
                        // Fallback to rectangular piece - continue to default case below
                    } else {
                        double ppi = pixelsParPouce();
                        int x = (int) Math.round(viewOffsetX + bbox[0] * ppi); // minX
                        int y = (int) Math.round(viewOffsetY + bbox[2] * ppi); // minY
                        int w = (int) Math.round((bbox[1] - bbox[0]) * ppi);   // maxX - minX
                        int h = (int) Math.round((bbox[3] - bbox[2]) * ppi);   // maxY - minY
                        return new Rectangle(x, y, w, h);
                    }
                }
            }
        }
        // Pièce rectangulaire ou par défaut
        int w = (int) Math.round(pieceLongueurPouces * pixelsParPouce());
        int h = (int) Math.round(pieceLargeurPouces  * pixelsParPouce());
        return new Rectangle(viewOffsetX, viewOffsetY, w, h);
    }

    public void exportAsPng(File file) throws IOException {
        // Calculer les dimensions de la pièce
        double largeurPouces, hauteurPouces;
        double minX = 0, minY = 0;

        if (controleur == null) {
            // Pas de pièce, exporter l'état actuel
            ExportManager.exportAsPng(this, file);
            return;
        }

        org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
        if (forme == null) {
            ExportManager.exportAsPng(this, file);
            return;
        }

        if (forme == org.example.domain.models.piece.FormePiece.RECTANGULAIRE) {
            largeurPouces = pieceLongueurPouces;
            hauteurPouces = pieceLargeurPouces;
        } else {
            // Pièce irrégulière
            java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
            if (sommets == null || sommets.isEmpty()) {
                ExportManager.exportAsPng(this, file);
                return;
            }
            double[] bbox = calculerBoundingBox(sommets);
            if (bbox == null) {
                ExportManager.exportAsPng(this, file);
                return;
            }
            minX = bbox[0];
            minY = bbox[2];
            largeurPouces = bbox[1] - bbox[0]; // maxX - minX
            hauteurPouces = bbox[3] - bbox[2]; // maxY - minY
        }

        // Calculer le zoom optimal pour voir toute la pièce avec une marge
        int margin = 40; // marge en pixels
        int imageWidth = 1200; // largeur de l'image en pixels
        int imageHeight = 800; // hauteur de l'image en pixels

        double basePpi = GRID_SIZE_PX / POUCES_PAR_CASE;
        double pieceWPx = largeurPouces * basePpi;
        double pieceHPx = hauteurPouces * basePpi;

        if (pieceWPx <= 0 || pieceHPx <= 0) {
            ExportManager.exportAsPng(this, file);
            return;
        }

        double zoomX = (imageWidth - 2 * margin) / pieceWPx;
        double zoomY = (imageHeight - 2 * margin) / pieceHPx;
        double exportZoom = Math.min(zoomX, zoomY);
        exportZoom = Math.max(0.05, exportZoom);

        // Calculer l'offset pour centrer la pièce
        double exportPpi = exportZoom * basePpi;
        double pieceWPxZoomed = largeurPouces * exportPpi;
        double pieceHPxZoomed = hauteurPouces * exportPpi;

        int exportOffsetX = (int) Math.round((imageWidth - pieceWPxZoomed) / 2.0 - minX * exportPpi);
        int exportOffsetY = (int) Math.round((imageHeight - pieceHPxZoomed) / 2.0 - minY * exportPpi);

        // Sauvegarder l'état actuel
        double oldZoom = zoomLevel;
        int oldOffsetX = viewOffsetX;
        int oldOffsetY = viewOffsetY;

        try {
            // Créer l'image
            BufferedImage image = new BufferedImage(imageWidth, imageHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Fond blanc
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, imageWidth, imageHeight);

            // Appliquer temporairement le zoom et offset pour l'export
            zoomLevel = exportZoom;
            viewOffsetX = exportOffsetX;
            viewOffsetY = exportOffsetY;

            // Dessiner sans les infos UI (utiliser les méthodes de dessin avec dimensions personnalisées)
            drawPieceForExport(g2, imageWidth, imageHeight);
            drawGridInsidePieceForExport(g2, imageWidth, imageHeight);
            drawElementsChauffantsForExport(g2);
            drawMeublesForExport(g2);
            drawDrainsForExport(g2);
            // Ne pas appeler drawInfo(g2) pour cacher les infos UI

        g2.dispose();

            // Sauvegarder l'image
        ImageIO.write(image, "png", file);
        } finally {
            // Restaurer l'état
            zoomLevel = oldZoom;
            viewOffsetX = oldOffsetX;
            viewOffsetY = oldOffsetY;
        }
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    /**
     * Convertit (x,y) souris → offset le long du mur d'un élément.
     * Hypothèse : pièce rectangulaire alignée aux axes.
     * 0: haut, 1: droite, 2: bas, 3: gauche.
     */
    private double offsetDepuisSouris(IVueElementChauffant e, double xPouces, double yPouces) {
        int mur = e.getIndexMur() % 4;
        // Murs horizontaux (haut/bas) : utiliser X, murs verticaux (droite/gauche) : utiliser Y
        boolean estHorizontal = (mur == 0 || mur == 2);
        double coord = estHorizontal ? xPouces : yPouces;
        double limite = estHorizontal ? pieceLongueurPouces : pieceLargeurPouces;
        return clamp(coord, 0, limite - e.getLongueurMurale());
    }

    public void recentrerPieceDansVue() {
        int canvasW = getWidth();
        int canvasH = getHeight();
        if (canvasW <= 0 || canvasH <= 0) return;

        int pieceW = (int) Math.round(pieceLongueurPouces * pixelsParPouce());
        int pieceH = (int) Math.round(pieceLargeurPouces  * pixelsParPouce());

        viewOffsetX = (canvasW - pieceW) / 2;
        viewOffsetY = (canvasH - pieceH) / 2;
    }

    // ======================== Méthodes de dessin pour l'export ========================

    private void drawPieceForExport(Graphics2D g2, int imageWidth, int imageHeight) {
        if (controleur == null || estEnModeCreation()) return;
        drawPiece(g2); // Réutiliser la méthode existante
    }

    private void drawGridInsidePieceForExport(Graphics2D g2, int imageWidth, int imageHeight) {
        if (estEnModeCreation()) return;

        Shape oldClip = g2.getClip();

        Shape clipShape = null;
        if (controleur != null) {
            org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
            if (forme == org.example.domain.models.piece.FormePiece.IRREGULIERE) {
                java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
                if (sommets == null || sommets.isEmpty()) return;
                int[][] coords = convertirPointsEnEcran(sommets);
                if (coords == null) return;
                clipShape = new java.awt.Polygon(coords[0], coords[1], sommets.size());
            } else {
                clipShape = pieceRectPixels();
            }
        } else {
            clipShape = pieceRectPixels();
        }

        if (clipShape == null) return;

        java.awt.geom.Area clipArea = new java.awt.geom.Area(clipShape);
        java.awt.Rectangle bounds = new java.awt.Rectangle(0, 0, imageWidth, imageHeight);
        java.awt.geom.Area windowArea = new java.awt.geom.Area(bounds);
        clipArea.intersect(windowArea);
        g2.setClip(clipArea);

        int step = (int) Math.round(GRID_SIZE_PX * zoomLevel);
        if (step < 2) step = 2;

        int startX = ((viewOffsetX % step) + step) % step;
        int startY = ((viewOffsetY % step) + step) % step;

        g2.setColor(gridColor);
        g2.setStroke(new BasicStroke(1f));

        for (int x = startX; x < imageWidth; x += step) {
            g2.drawLine(x, 0, x, imageHeight);
        }
        for (int y = startY; y < imageHeight; y += step) {
            g2.drawLine(0, y, imageWidth, y);
        }

        g2.setClip(oldClip);
    }

    private void drawElementsChauffantsForExport(Graphics2D g2) {
        drawElementsChauffants(g2); // Réutiliser la méthode existante
    }

    private void drawMeublesForExport(Graphics2D g2) {
        drawMeubles(g2); // Réutiliser la méthode existante
    }

    private void drawDrainsForExport(Graphics2D g2) {
        drawDrains(g2); // Réutiliser la méthode existante
    }

    private void ajusterZoomPourAfficherPiece() {
        calculerEtAppliquerZoom(pieceLongueurPouces, pieceLargeurPouces);
        recentrerPieceDansVue();
    }

}
