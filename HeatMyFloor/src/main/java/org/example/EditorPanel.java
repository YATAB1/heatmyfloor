package org.example;

import org.example.domain.models.fil.Fil;
import org.example.domain.models.grille.*;
import org.example.domain.services.*;
import org.example.domain.vue.IVuePiece;
import org.example.domain.controleur.ControleurHeatMyFloor;
import org.example.domain.vue.IVueElementChauffant;
import org.example.domain.vue.IVueMeuble;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Stroke;
import org.example.domain.models.grille.Grille;
import org.example.domain.models.grille.NoeudGrille;
import org.example.domain.models.fil.Fil;

import org.example.domain.models.fil.SegmentFil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import java.util.List;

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
    /* ======================= Constantes ======================= */
    /** Taille d'une case de grille en pixels. */
    private static final int GRID_SIZE_PX = 20;
    /** Correspondance pouce/case (ici 1 case = 1 pouce). */
    private static final double POUCES_PAR_CASE = 1.0;
    /** Rayon de sélection des drains (en pouces). */
    private static final double RAYON_SELECTION_DRAIN = 0.5;

    /* ======================= Références domaine ======================= */
    /** Contrôleur métier principal. */
    private final ControleurHeatMyFloor controleur;
    /** Gestionnaire Undo/Redo. */
    private final GestionnaireAnnulation gestionnaireAnnulation;
    /** Service de sélection partagé avec d'autres composants. */
    private final SelectionService selectionService;

    /* ======================= État UI / Vue ======================= */
    /** Label pour afficher les coordonnées (en pouces) de la souris. */
    private JLabel coordLabel;
    /** Indique si dernier clic était sur un objet (meuble/drain/élément). */
    private boolean clicSurObjet = false;
    /** Couleur de la grille. */
    private final Color gridColor = new Color(205, 205, 205);
    /** Niveau de zoom courant (1.0 = taille de base). */
    private double zoomLevel = 1.0;
    /** Texte du mode courant (affiché en overlay). */
    private String currentMode = "Édition";
    /** Décalage de la vue (pan) en X/Y (en pixels). */
    private int viewOffsetX = 40;
    private int viewOffsetY = 40;
    /** Positions de la souris pour le pan à la souris. */
    private int lastPanX, lastPanY;
    /** Indique si on est actuellement en mode "pan" (clic droit enfoncé). */
    private boolean enModePan;
    /** Position de départ du fil (en pouces) – null si non défini. */
    private Double filDepartXPouces = null;
    private Double filDepartYPouces = null;
    /** Largeur et longueur de la pièce (en pouces). */
    private double pieceLargeurPouces  = 96;   // 8 ft
    private double pieceLongueurPouces = 144;  // 12 ft

    /* ======================= Sélection & drag : MEUBLES ======================= */
    /** Index du meuble actuellement sélectionné. */
    private int meubleSelectionneIndex = -1;
    /** Index du meuble en cours de déplacement (drag). */
    private int meubleEnDeplacementIndex = -1;
    /** Offset (en pouces) entre la souris et le coin du meuble au début du drag. */
    private double dragOffsetX, dragOffsetY;
    /** Indique si un drag est en cours (meuble ou drain). */
    private boolean enModeDrag;

    /* ======================= Sélection & drag : DRAINS ======================= */
    /** Drain actuellement sélectionné (meuble + index de drain). */
    private ControleurHeatMyFloor.ResultatRechercheDrain drainSelectionne = null;
    /** Drain actuellement en déplacement (drag). */
    private ControleurHeatMyFloor.ResultatRechercheDrain drainEnDeplacement = null;
    /** Offset (en pouces) pour le drag d’un drain. */
    private double drainDragOffsetX, drainDragOffsetY;

    /* ======================= Sélection & drag : ÉLÉMENTS CHAUFFANTS ======================= */
    /** Index de l’élément chauffant actuellement sélectionné. */
    private int elementSelectionneIndex = -1;
    /** Vrai si un élément chauffant est en déplacement le long du mur. */
    private boolean enDragElement = false;
    /** Vrai si on est en train de déplacer le thermostat à la souris. */
    private boolean enDragThermostat = false;

    /* ======================= Outil & Undo drag ======================= */
    /** Nom de l'outil actif : "move", "delete", "draw", etc. */
    private String outilActif = "move";
    // Constante pour l'outil FIL (pas besoin de créer un nouveau fichier)
    public static final String OUTIL_FIL = "OUTIL_FIL";
    /** Position de départ du drag de meuble pour Undo/Redo. */
    private double dragStartX;
    private double dragStartY;

    /* ======================= Listeners de sélection ======================= */
    /** Listener de sélection d’élément chauffant. */
    public interface ElementSelectionListener {
        void onElementSelectionChanged(int newIndex);
    }
    /** Liste de listeners pour la sélection d’élément chauffant. */
    private final List<ElementSelectionListener> elementSelectionListeners = new ArrayList<>();
    public void addElementSelectionListener(ElementSelectionListener l) { if (l != null) elementSelectionListeners.add(l); }
    public void removeElementSelectionListener(ElementSelectionListener l) { elementSelectionListeners.remove(l); }
    /** Listener de sélection de meuble. */
    public interface MeubleSelectionListener {
        void onMeubleSelectionChanged(int newIndex);
    }
    /** Liste de listeners pour la sélection de meuble. */
    private final List<MeubleSelectionListener> meubleSelectionListeners = new ArrayList<>();
    public void addMeubleSelectionListener(MeubleSelectionListener l) { if (l != null) meubleSelectionListeners.add(l); }
    public void removeMeubleSelectionListener(MeubleSelectionListener l) { meubleSelectionListeners.remove(l); }
    /** Met à jour la sélection d’élément chauffant et notifie les listeners. */
    public void setElementSelectionIndex(int idx) {
        if (this.elementSelectionneIndex != idx) {
            this.elementSelectionneIndex = idx;
            for (ElementSelectionListener l : elementSelectionListeners) {
                l.onElementSelectionChanged(idx);
            }
        }
        repaint();
    }
    /** Met à jour la sélection de meuble et notifie les listeners éventuels. */
    public void setMeubleSelectionIndex(int idx) {
        if (this.meubleSelectionneIndex != idx) {
            this.meubleSelectionneIndex = idx;
            for (MeubleSelectionListener l : meubleSelectionListeners) {
                l.onMeubleSelectionChanged(idx);
            }
        }
        repaint();
    }

    /* ======================= Constructeurs ======================= */

    /**
     * Constructeur simplifié (utilisé si on n’a que le SelectionService).
     */
    public EditorPanel(SelectionService selectionService) { this(null,null,null); }

    /**
     * Constructeur principal.
     * - installe le contrôleur, services, gestionnaire d’annulation
     * - configure la pièce initiale à partir du contrôleur
     * - installe les listeners souris (zoom, pan, clic, drag)
     * - ajuste le zoom initial pour afficher la pièce.
     */
    public EditorPanel(ControleurHeatMyFloor controleur, SelectionService selectionService1, GestionnaireAnnulation gestionnaireAnnulation) {
        this.controleur = controleur;
        this.selectionService = selectionService1;
        this.gestionnaireAnnulation = gestionnaireAnnulation;
        setBackground(new Color(250, 247, 247));
        // Récupère les dimensions de la pièce depuis le contrôleur si dispo
        if (controleur != null) {
            org.example.domain.vue.IVuePiece vuePiece = controleur.getPiece();
            if (vuePiece != null) {
                this.pieceLargeurPouces = vuePiece.getLargeur();
                this.pieceLongueurPouces = vuePiece.getLongueur();
            }
        }
        /* ---------- Listener molette pour le zoom (Ctrl + molette) ---------- */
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
        /* ---------- Gestion des clics souris (sélection / drag / pan / fil) ---------- */
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                boolean clicSurObjet = false;   // <--- AJOUT
                if (SwingUtilities.isRightMouseButton(e)) {
                    enModePan = true;
                    lastPanX = e.getX();
                    lastPanY = e.getY();
                }
                else if (SwingUtilities.isLeftMouseButton(e) && controleur != null) {
                    double xPouces = screenToWorldX(e.getX());
                    double yPouces = screenToWorldY(e.getY());

                    // 🧵 Mode FIL : le clic sert à étendre le fil, on ne fait PAS la logique drains/meubles
                    if (OUTIL_FIL.equals(outilActif)) {
                        Grille grille = controleur.getGrille();
                        if (grille != null) {
                            NoeudGrille noeud = trouverNoeudLePlusProche(grille, xPouces, yPouces);
                            if (noeud != null) {
                                boolean ok = controleur.etendreFil(noeud);
//                                if (ok) {
//                                    System.out.println("Noeud accepté pour le fil");
//                                } else {
//                                    System.out.println("Noeud refusé (diagonale ou collision)");
//                                }

                                if (!ok) {
                                    String err = controleur.getDerniereErreurFil();
                                    if (org.example.App.filPanel != null) { // ou autre accès à ton FilPanel
                                        org.example.App.filPanel.setMessage(err);
                                    }
                                } else {
                                    if (org.example.App.filPanel != null) {
                                        org.example.App.filPanel.setMessage(""); // efface le message
                                    }
                                }

                                repaint();
                            }
                        }
                        return; // ⛔ on s'arrête ici : pas de sélection de drain/meuble en mode FIL
                    }

                    // 0) Tentative de sélection du fil (si on n'est PAS en mode "draw")
                    //if (!"draw".equals(outilActif) && controleur.aUnFil()) {
                    if (!OUTIL_FIL.equals(outilActif) && controleur.aUnFil()) {
                        java.util.List<SegmentFil> segmentsFil = controleur.getSegmentsFil();

                        double ppi = pixelsParPouce();
                        int sx = e.getX();
                        int sy = e.getY();
                        double tolerancePx = 5.0; // distance max pour "toucher" le fil

                        for (SegmentFil seg : segmentsFil) {
                            double x1Pouces = seg.getDepart().getXPouces();
                            double y1Pouces = seg.getDepart().getYPouces();
                            double x2Pouces = seg.getArrivee().getXPouces();
                            double y2Pouces = seg.getArrivee().getYPouces();

                            int x1 = (int) Math.round(viewOffsetX + x1Pouces * ppi);
                            int y1 = (int) Math.round(viewOffsetY + y1Pouces * ppi);
                            int x2 = (int) Math.round(viewOffsetX + x2Pouces * ppi);
                            int y2 = (int) Math.round(viewOffsetY + y2Pouces * ppi);

                            double dist = distancePointSegment(sx, sy, x1, y1, x2, y2);
                            if (dist <= tolerancePx) {
                                // On a cliqué sur le fil
                                clicSurObjet = true;
                                if (selectionService != null) {
                                    selectionService.setSelectionCourante(controleur.getFil());
                                }
                                repaint();
                                return; // on ne va PAS tester drains / meubles après
                            }
                        }
                    }
                    // === THERMOSTAT : test de clic proche du thermostat ===
                    if (controleur.aUnThermostat()) {
                        double[] posThermo = controleur.getThermostatPositionPouces();
                        if (posThermo != null) {
                            int tx = worldToScreenX(posThermo[0]);
                            int ty = worldToScreenY(posThermo[1]);

                            double distPx = e.getPoint().distance(tx, ty);
                            // rayon de sélection ~ 8 pixels
                            if (distPx <= 8.0) {
                                enDragThermostat = true;
                                clicSurObjet = true;

                                if (selectionService != null) {
                                    selectionService.setSelectionCourante(controleur.getThermostatDTO());
                                }
                                repaint();
                                return;
                            }

                        }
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
                            // on enlève la sélection de meuble éventuelle
                            setMeubleSelectionIndex(-1);
                            // on enlève la sélection de drain éventuelle
                            drainSelectionne = null;
                            if (selectionService != null && selectionService.getSelectionCourante() instanceof ControleurHeatMyFloor.ResultatRechercheDrain) {
                                selectionService.clearSelection();
                            }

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
                                // plus d'élément chauffant sélectionné
                                setElementSelectionIndex(-1);
                                // on enlève la sélection de drain éventuelle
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
                                drainSelectionne = null;
                                setElementSelectionIndex(-1);
                                setMeubleSelectionIndex(-1);
                                if (selectionService != null && selectionService.getSelectionCourante() instanceof ControleurHeatMyFloor.ResultatRechercheDrain) {
                                    selectionService.clearSelection();
                                }
                                repaint();

                                Rectangle rectPiece = pieceRectPixels();
                                if (rectPiece.contains(e.getPoint())) {

                                    // *** NOUVEAU : en mode gomme → supprimer le fil s'il existe ***
                                    if ("delete".equals(outilActif) && controleur != null && controleur.aUnFil()) {
                                        controleur.supprimerFil();

                                        // optionnel : on nettoie la sélection
                                        if (selectionService != null) {
                                            selectionService.clearSelection();
                                        }

                                        repaint();
                                        return; // on arrête ici, on ne change pas la sélection de la pièce
                                    }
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
                // Dessin du fil : uniquement si on est en mode "draw"
                // ET que le clic n'était pas sur un meuble / drain / élément
//                if ("draw".equals(outilActif) && !clicSurObjet) {
//                    if (controleur != null && controleur.getGrille() != null) {
//
//                        Grille grille = controleur.getGrille();
//                        double wx = screenToWorldX(e.getX());
//                        double wy = screenToWorldY(e.getY());
//
//                        NoeudGrille noeud = trouverNoeudLePlusProche(grille, wx, wy);
//
//                        if (noeud != null) {
//                            boolean ok = controleur.etendreFil(noeud);
//                            if (ok) {
//                                System.out.println("Noeud accepté pour le fil");
//                            } else {
//                                System.out.println("Noeud refusé (diagonale ou collision)");
//                            }
//                            repaint();
//                        }
//                    }
//                }




            }

            @Override public void mouseReleased(MouseEvent e) {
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
                    enDragThermostat = false;   // <<< AJOUT
                    meubleEnDeplacementIndex = -1;
                    drainEnDeplacement = null;
                    repaint();
                }
            }

        });

        /* ---------- Mouse motion : mise à jour coords / pan / drag objets ---------- */
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                updateCoordLabel(e.getX(), e.getY());
            }

            @Override public void mouseDragged(MouseEvent e) {
                updateCoordLabel(e.getX(), e.getY());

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
                // Drag du thermostat le long du mur le plus proche
                if (controleur != null && enDragThermostat) {
                    double xP = screenToWorldX(e.getX());
                    double yP = screenToWorldY(e.getY());

                    // on s'assure de rester à l'intérieur de la pièce
                    xP = clamp(xP, 0.0, pieceLongueurPouces);
                    yP = clamp(yP, 0.0, pieceLargeurPouces);

                    // distance aux 4 murs (en pouces)
                    double distHaut   = yP;                          // y ~ 0
                    double distBas    = pieceLargeurPouces - yP;     // y ~ largeur
                    double distGauche = xP;                          // x ~ 0
                    double distDroite = pieceLongueurPouces - xP;    // x ~ longueur

                    int indexMur;
                    double offset;

                    // On choisit le mur le plus proche
                    if (distHaut <= distBas && distHaut <= distGauche && distHaut <= distDroite) {
                        // Mur "haut" (0) : on suit X
                        indexMur = 0;
                        offset = xP;
                    } else if (distDroite <= distBas && distDroite <= distGauche) {
                        // Mur droit (1) : on suit Y
                        indexMur = 1;
                        offset = yP;
                    } else if (distBas <= distGauche) {
                        // Mur bas (2) : on suit X mais inversé
                        indexMur = 2;
                        offset = pieceLongueurPouces - xP;
                    } else {
                        // Mur gauche (3) : on suit Y mais inversé
                        indexMur = 3;
                        offset = pieceLargeurPouces - yP;
                    }

                    // On borne l'offset à la longueur du mur
                    if (indexMur == 0 || indexMur == 2) {
                        offset = clamp(offset, 0.0, pieceLongueurPouces);
                    } else {
                        offset = clamp(offset, 0.0, pieceLargeurPouces);
                    }

                    // On met à jour dans le domaine
                    controleur.definirThermostatPouces(indexMur, offset);
                    repaint();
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
        // Ajuste le zoom pour afficher la pièce après que le panel soit visible
        SwingUtilities.invokeLater(() -> {
            ajusterZoomPourAfficherPiece();
            repaint();
        });

    }

    /* ======================= Liaison label coordonnées ======================= */

    /** Définit le JLabel qui affichera les coordonnées de la souris. */
    public void setCoordLabel(JLabel coordLabel) {
        this.coordLabel = coordLabel;
    }

    /* ======================= API publique (appelée par ToolPanel / App) ======================= */

    /** Change le mode courant (affiché en overlay). */
//    public void setMode(String mode) {
//        this.currentMode = mode;
//        repaint();
//    }
    public void setMode(String nouveauMode) {
        this.mode = nouveauMode;
        repaint();
    }

    /** Largeur de la pièce en pouces. */
    public double getPieceLargeurPouces()  { return pieceLargeurPouces; }

    /** Longueur de la pièce en pouces. */
    public double getPieceLongueurPouces() { return pieceLongueurPouces; }

    /** Retourne le contrôleur. */
    public ControleurHeatMyFloor getControleur() { return controleur; }

    /** Index de l’élément chauffant sélectionné. */
    public int getElementSelectionneIndex() { return elementSelectionneIndex; }

    /** Index du meuble sélectionné. */
    public int getMeubleSelectionneIndex()  { return meubleSelectionneIndex; }

    /**
     * Modifie les dimensions de la pièce (en pouces).
     * Met à jour la pièce dans le contrôleur + sélection + zoom.
     */
    public void setPieceDimensionsPouces(double largeur, double longueur) {
        if (largeur <= 0 || longueur <= 0 || controleur == null) return;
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

    /**
     * Modifie les dimensions de la pièce, exprimées en pieds.
     * Conversion en pouces et réutilisation de setPieceDimensionsPouces.
     */
    public void setPieceDimensionsPieds(double longueurPieds, double largeurPieds) {
        double longueurPouces = longueurPieds * 12.0;
        double largeurPouces  = largeurPieds  * 12.0;
        setPieceDimensionsPouces(largeurPouces, longueurPouces);
    }

    /**
     * Crée une nouvelle pièce rectangulaire (en pieds) :
     * - supprime tous les éléments chauffants
     * - supprime tous les meubles
     * - redéfinit la pièce avec les nouvelles dimensions
     */
    public void nouvellePieceRectangulairePieds(double longueurFt, double largeurFt) {
        if (controleur == null) return;
        if (longueurFt <= 0 || largeurFt <= 0) return;

        // 1) Effacer tous les éléments chauffants
        var elems = controleur.listerElementsChauffants();
        for (int i = elems.size() - 1; i >= 0; i--) {
            controleur.supprimerElementChauffant(i);
        }


        // 2) Effacer tous les meubles
        var meubles = controleur.listerMeubles();
        for (int i = meubles.size() - 1; i >= 0; i--) {
            controleur.supprimerMeuble(i);
        }

        // 3) Redéfinir la pièce avec les nouvelles dimensions (en pieds)
        setPieceDimensionsPieds(longueurFt, largeurFt);
    }

    /**
     * Ajoute un meuble de type donné au centre de la pièce
     * et enregistre la commande dans l’historique Undo/Redo.
     */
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

    /** Définit l’outil actif (move/delete/draw, etc.). */
//    public void setOutilActif(String outil) {
//        this.outilActif = outil;
//        if ("draw".equals(outilActif)) {
//            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
//        } else {
//            setCursor(Cursor.getDefaultCursor());
//        }
//    }
//    public void setOutilActif(String outil) {
//        this.outilActif = outil;
//        switch (outil) {
//            case OUTIL_FIL:
//            case "draw":
//            case "move":
//            case "delete":
//            case "buffer":
//            case "forbidden":
//            default:
//                // Retour au curseur normal
//                setCursor(Cursor.getDefaultCursor());
//        }
//
//        repaint(); // Très important pour redessiner immédiatement si nécessaire
//    }
    public void setOutilActif(String outil) {
        this.outilActif = outil;
        repaint();  // pour redessiner si on veut montrer quelque chose à l'écran
    }


    public String getOutilActif() {
        return outilActif;
    }

    /**
     * Centre la vue sur la pièce selon la taille actuelle du panel et le zoom.
     */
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

    /** Force un repaint explicite. */
    public void refresh() { repaint(); }

    /* ======================= Rendu principal ======================= */

    /**
     * Méthode de rendu principale :
     * - pièce
     * - grille
     * - éléments chauffants
     * - meubles
     * - drains
     * - infos overlay
     * - fil
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawPiece(g2);                // 1) pièce
        drawGridInsidePiece(g2);      // 2) grille
        drawElementsChauffants(g2);
         // 3) éléments chauffants (sous les meubles)
        drawMeubles(g2);              // 4) meubles
        drawDrains(g2);
        drawThermostat(g2);// 5) drains
        drawInfo(g2);
        drawFil(g2);   // dessiner le fil AVANT de dispose()
        if ("Édition".equals(mode) && OUTIL_FIL.equals(outilActif)) {
            dessinerAireMembrane(g2);
            dessinerIntersectionsMembrane(g2);
        }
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
        //g2.drawString("Mode: " + currentMode, 10, 20);
        g2.drawString(getTexteMode(), 10, 20);
        g2.drawString("Zoom: " + String.format("%.0f%%", zoomLevel * 100), 10, 40);
        g2.drawString("Ctrl + Molette pour zoomer | Clic droit = panning", 10, 60);
    }

    private void drawFil(Graphics2D g2) {
        Color oldColor = g2.getColor();
        Stroke oldStroke = g2.getStroke();

        double ppi = pixelsParPouce();

        // 1) Petit rond au point de départ, si défini
        if (filDepartXPouces != null && filDepartYPouces != null) {
            int sx = (int) Math.round(viewOffsetX + filDepartXPouces * ppi);
            int sy = (int) Math.round(viewOffsetY + filDepartYPouces * ppi);

            g2.setColor(Color.BLACK);
            int r = 8;
            g2.fillOval(sx - r / 2, sy - r / 2, r, r);
        }

        // 2) Dessin du fil généré (si un Fil existe dans le contrôleur)
        if (controleur != null && controleur.aUnFil()) {
            java.util.List<SegmentFil> segments = controleur.getSegmentsFil();
            if (segments != null && !segments.isEmpty()) {

                //  Fil sélectionné ?
                boolean filSelectionne = (selectionService != null
                        && selectionService.getSelectionCourante() instanceof Fil);

                if (filSelectionne) {
                    // Fil sélectionné :
                    g2.setColor(Color.RED);
                    g2.setStroke(new BasicStroke(3.0f));
                } else {
                    // Fil non sélectionné :
                    g2.setColor(Color.BLACK);
                    g2.setStroke(new BasicStroke(2.0f));
                }

                for (SegmentFil seg : segments) {
                    double x1Pouces = seg.getDepart().getXPouces();
                    double y1Pouces = seg.getDepart().getYPouces();
                    double x2Pouces = seg.getFin().getXPouces();
                    double y2Pouces = seg.getFin().getYPouces();

                    int x1 = (int) Math.round(viewOffsetX + x1Pouces * ppi);
                    int y1 = (int) Math.round(viewOffsetY + y1Pouces * ppi);
                    int x2 = (int) Math.round(viewOffsetX + x2Pouces * ppi);
                    int y2 = (int) Math.round(viewOffsetY + y2Pouces * ppi);

                    g2.drawLine(x1, y1, x2, y2);
                }
            }
        }

        g2.setColor(oldColor);
        g2.setStroke(oldStroke);
    }


    /* ======================= Helpers géométriques & coord ======================= */

    /** Nombre de pixels par pouce en fonction du zoom. */
    private double pixelsParPouce() { return zoomLevel * GRID_SIZE_PX / POUCES_PAR_CASE; }

    /** Conversion coord écran X → monde (pouces). */
    private double screenToWorldX(int sx) { return (sx - viewOffsetX) / pixelsParPouce(); }

    /** Conversion coord écran Y → monde (pouces). */
    private double screenToWorldY(int sy) { return (sy - viewOffsetY) / pixelsParPouce(); }

    /** Conversion coord monde (pouces) → écran X (pixels). */
    private int worldToScreenX(double xPouces) {
        return (int) Math.round(xPouces * pixelsParPouce() + viewOffsetX);
    }

    /** Conversion coord monde (pouces) → écran Y (pixels). */
    private int worldToScreenY(double yPouces) {
        return (int) Math.round(yPouces * pixelsParPouce() + viewOffsetY);
    }


    /** Met à jour le label de coordonnées en fonction de la position de la souris. */
    private void updateCoordLabel(int sx, int sy) {
        if (coordLabel == null) return;

        double xPouces = screenToWorldX(sx);
        double yPouces = screenToWorldY(sy);

        coordLabel.setText(String.format("x = %.1f\",  y = %.1f\"", xPouces, yPouces));
    }

    /** Rectangle de la pièce en pixels sur le panel. */
    private Rectangle pieceRectPixels() {
        int w = (int) Math.round(pieceLongueurPouces * pixelsParPouce());
        int h = (int) Math.round(pieceLargeurPouces  * pixelsParPouce());
        return new Rectangle(viewOffsetX, viewOffsetY, w, h);
    }

    /** Clamp générique. */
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

    /**
     * Recentrer la pièce dans la vue (en gardant le zoom courant).
     */

    public void recentrerPieceDansVue() {
        int canvasW = getWidth();
        int canvasH = getHeight();
        if (canvasW <= 0 || canvasH <= 0) return;

        int pieceW = (int) Math.round(pieceLongueurPouces * pixelsParPouce());
        int pieceH = (int) Math.round(pieceLargeurPouces  * pixelsParPouce());

        viewOffsetX = (canvasW - pieceW) / 2;
        viewOffsetY = (canvasH - pieceH) / 2;
    }

    /**
     * Calcule un zoom pour que la pièce tienne dans le panel avec une marge,
     * puis recentre la pièce.
     */

    private void ajusterZoomPourAfficherPiece() {
        int panelW = getWidth();
        int panelH = getHeight();
        if (panelW <= 0 || panelH <= 0) return;

        int margin = 80;
        int dispoW = panelW - margin;
        int dispoH = panelH - margin;
        if (dispoW <= 0 || dispoH <= 0) return;

        double basePpi = GRID_SIZE_PX / POUCES_PAR_CASE;
        double pieceWPx = pieceLongueurPouces * basePpi;
        double pieceHPx = pieceLargeurPouces  * basePpi;

        if (pieceWPx <= 0 || pieceHPx <= 0) return;

        double zoomX = dispoW / pieceWPx;
        double zoomY = dispoH / pieceHPx;

        double newZoom = Math.min(zoomX, zoomY);
        newZoom = Math.max(0.05, newZoom);

        zoomLevel = newZoom;

        recentrerPieceDansVue();
    }

    /**
     * Cherche le nœud de grille le plus proche d’un point (en pouces).
     */

    private static final double RAYON_MAX_CLIC_NOEUD_POUCES = 2.0;

    private NoeudGrille trouverNoeudLePlusProche(Grille grille,
                                                 double xPouces,
                                                 double yPouces) {
        NoeudGrille best = null;
        double bestDist2 = RAYON_MAX_CLIC_NOEUD_POUCES * RAYON_MAX_CLIC_NOEUD_POUCES;

        for (NoeudGrille n : grille.getNoeuds()) {
            double nx = n.getXPouces();
            double ny = n.getYPouces();

            // on ignore les noeuds sous un meuble
            if (estSousUnMeuble(nx, ny)) continue;

            double dx = nx - xPouces;
            double dy = ny - yPouces;
            double d2 = dx * dx + dy * dy;

            if (d2 <= bestDist2) {
                bestDist2 = d2;
                best = n;
            }
        }
        return best;
    }

//    private NoeudGrille trouverNoeudLePlusProche(Grille grille, double x, double y) {
//        NoeudGrille best = null;
//        double bestDist = Double.MAX_VALUE;
//
//        for (NoeudGrille n : grille.getNoeuds()) {
//            double dx = n.getXPouces() - x;
//            double dy = n.getYPouces() - y;
//            double dist = dx * dx + dy * dy;
//            if (dist < bestDist) {
//                bestDist = dist;
//                best = n;
//            }
//        }
//        return best;
//    }

    // Distance en pixels entre un point (px,py) et le segment (x1,y1)-(x2,y2)
    private double distancePointSegment(double px, double py, double x1, double y1, double x2, double y2) {
        double vx = x2 - x1;
        double vy = y2 - y1;
        double wx = px - x1;
        double wy = py - y1;

        double c1 = vx * wx + vy * wy;
        if (c1 <= 0) {
            // plus proche de A
            return Math.hypot(px - x1, py - y1);
        }

        double c2 = vx * vx + vy * vy;
        if (c2 <= c1) {
            // plus proche de B
            return Math.hypot(px - x2, py - y2);
        }

        double t = c1 / c2;
        double projX = x1 + t * vx;
        double projY = y1 + t * vy;

        return Math.hypot(px - projX, py - projY);
    }


    /* ======================= Export (PDF / PNG) ======================= */

    /**
     * Exporte l’état actuel du panel en PDF.
     * - dessine la scène dans un BufferedImage
     * - insère cette image dans une page PDF via PDFBox
     */
    public void exportAsPdf(File file) throws IOException {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(getBackground());
        g2.fillRect(0, 0, w, h);
        this.printAll(g2);
        g2.dispose();

        try (PDDocument document = new PDDocument()) {

            PDPage page = new PDPage(new PDRectangle(w, h));
            document.addPage(page);

            PDImageXObject pdImage = LosslessFactory.createFromImage(document, image);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                contentStream.drawImage(pdImage, 0, 0, w, h);
            }

            document.save(file);
        }
    }

    /**
     * Exporte l’état actuel du panel en image PNG.
     */
    public void exportAsPng(File file) throws IOException {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(getBackground());
        g2.fillRect(0, 0, w, h);

        this.printAll(g2);

        g2.dispose();

        ImageIO.write(image, "png", file);
    }




    // Mode actuel de l'éditeur : "Édition" ou "Visualisation"
    private String mode = "Édition";

    private String getTexteMode() {
        if ("Visualisation".equals(mode)) {
            return "Mode: Visualisation";
        }

        // On est en mode Édition, on regarde l’outil actif
        if (OUTIL_FIL.equals(outilActif)) {
            return "Mode: Fil";
        }

        return "Mode: Édition";
    }

    // true = on affiche la membrane pour le fil
    private boolean afficherMembraneFil = false;

    public void setAfficherMembraneFil(boolean afficher) {
        this.afficherMembraneFil = afficher;
        repaint();
    }
    /** Retourne vrai si le point (xPouces,yPouces) est à l'intérieur d'un meuble. */
    private boolean estSousUnMeuble(double xPouces, double yPouces) {
        if (controleur == null) return false;

        for (IVueMeuble vm : controleur.listerMeubles()) {
            double mx = vm.getX();
            double my = vm.getY();
            double mw = vm.getLargeur();
            double mh = vm.getLongueur();

            boolean dedans =
                    xPouces >= mx && xPouces <= mx + mw &&
                            yPouces >= my && yPouces <= my + mh;
            if (dedans) return true;
        }
        return false;
    }


    /** Dessine les intersections de la grille (membrane) pour le mode FIL. */
    private void dessinerMembraneFil(Graphics2D g2) {
        // Récupérer la grille depuis le contrôleur
        Grille grille = controleur.getGrille();
        if (grille == null) {
            return; // rien à dessiner
        }

        // Couleur de la membrane (léger orange semi-transparent)
        g2.setColor(new Color(255, 140, 0, 160));

        for (NoeudGrille n : grille.getNoeuds()) {
            double xPouces = n.getXPouces();
            double yPouces = n.getYPouces();

            // Option : ne pas dessiner sous les meubles
            if (estSousUnMeuble(xPouces, yPouces)) {
                continue;
            }

            int sx = worldToScreenX(xPouces);
            int sy = worldToScreenY(yPouces);

            // Petit carré pour chaque intersection de la membrane
            g2.fillRect(sx - 1, sy - 1, 2, 2);
        }
    }

    private void dessinerMembraneFil(Graphics2D g2, Membrane membrane) {
        g2.setColor(new Color(255, 140, 0, 160)); // orange léger

        Grille grille = controleur.getGrille();
        if (grille == null) return;

        for (NoeudGrille n : grille.getNoeuds()) {
//            if (!n.estValide()) {
//                continue; // on ne dessine pas les nœuds sous les meubles
//            }

            int xScreen = worldToScreenX(n.getXPouces());
            int yScreen = worldToScreenY(n.getYPouces());

            // soit des petits points
            g2.fillRect(xScreen - 1, yScreen - 1, 2, 2);
            // soit des petits segments entre voisins (à faire plus tard)
        }
    }

    private void dessinerAireMembrane(Graphics2D g2) {
        if (controleur == null) return;

        IVuePiece p = controleur.getPiece();
        if (p == null) return;

        // On récupère les dimensions de la pièce en pouces
        double largeurY = p.getLargeur();   // hauteur
        double longueurX = p.getLongueur(); // largeur

        // On convertit 0..longueur / 0..largeur en coordonnées écran
        //  ADAPTE avec tes vraies fonctions de conversion
        int xMin = worldToScreenX(0.0);
        int xMax = worldToScreenX(longueurX);
        int yMax = worldToScreenY(0.0);
        int yMin = worldToScreenY(largeurY);

        int rectX = Math.min(xMin, xMax);
        int rectY = Math.min(yMin, yMax);
        int rectW = Math.abs(xMax - xMin);
        int rectH = Math.abs(yMax - yMin);

        // 1) Fond membrane : grand rectangle orange transparent
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color fondMembrane = new Color(255, 165, 0, 40);   // orange très léger
        g2.setColor(fondMembrane);
        g2.fillRect(rectX, rectY, rectW, rectH);

        // 2) On "perce des trous" pour chaque meuble (zones interdites)
        Color fondPiece = getBackground();   // même couleur que le fond
        for (IVueMeuble vm : controleur.listerMeubles()) {
            double mx = vm.getX();
            double my = vm.getY();
            double mw = vm.getLargeur();
            double mh = vm.getLongueur();

            int mx1 = worldToScreenX(mx);
            int mx2 = worldToScreenX(mx + mw);
            int my1 = worldToScreenY(my + mh); // selon ton repère Y, adapte si besoin
            int my2 = worldToScreenY(my);

            int rx = Math.min(mx1, mx2);
            int ry = Math.min(my1, my2);
            int rw = Math.abs(mx2 - mx1);
            int rh = Math.abs(my2 - my1);

            g2.setColor(fondPiece);
            g2.fillRect(rx, ry, rw, rh);

            //  on dessine un contour orange pour montrer que c’est un trou
            Stroke oldStrokeMeuble = g2.getStroke();
            g2.setColor(new Color(255, 140, 0, 220));   // orange bien visible
            g2.setStroke(new BasicStroke(3f));
            g2.drawRect(rx, ry, rw, rh);
            g2.setStroke(oldStrokeMeuble);
        }

        // 3) Contour bien visible autour de la zone de membrane
        g2.setColor(new Color(255, 140, 0, 200)); // orange plus vif
        Stroke old = g2.getStroke();
        g2.setStroke(new BasicStroke(3f));
        g2.drawRect(rectX, rectY, rectW, rectH);
        g2.setStroke(old);
    }

    /** Dessine les intersections de la membrane comme des points visibles. */
    private void dessinerIntersectionsMembrane(Graphics2D g2) {
        if (controleur == null) return;
        Grille grille = controleur.getGrille();
        if (grille == null) return;

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(255, 120, 0)); // orange assez vif

        int rayon = 3; // taille du point en pixels

        for (NoeudGrille n : grille.getNoeuds()) {
            double xPouces = n.getXPouces();
            double yPouces = n.getYPouces();

            // on évite les points sous les meubles
            if (estSousUnMeuble(xPouces, yPouces)) {
                continue;
            }

            int sx = worldToScreenX(xPouces);
            int sy = worldToScreenY(yPouces);

            g2.fillOval(sx - rayon / 2, sy - rayon / 2, rayon, rayon);
        }
    }
    private void drawThermostat(Graphics2D g2) {
        if (controleur == null) return;

        double[] pos = controleur.getThermostatPositionPouces();
        if (pos == null) return;  // aucun thermostat

        double ppi = pixelsParPouce();
        int x = (int) Math.round(viewOffsetX + pos[0] * ppi);
        int y = (int) Math.round(viewOffsetY + pos[1] * ppi);

        int r = (int) Math.round(6 * zoomLevel);
        if (r < 4) r = 4;

        // disque rouge
        g2.setColor(new Color(220, 50, 50));
        g2.fillOval(x - r, y - r, 4* r, 4 * r);

        // contour noir
        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawOval(x - r, y - r, 4 * r, 4 * r);
    }


}
