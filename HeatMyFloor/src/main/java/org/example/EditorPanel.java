package org.example;

import org.example.domain.models.fil.Fil;
import org.example.domain.models.fil.SegmentFil;
import org.example.domain.models.grille.*;
import org.example.domain.models.piece.ConvertisseurImperial;
import org.example.domain.models.piece.Piece;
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

import static org.example.domain.controleur.ControleurHeatMyFloor.PAS_GRILLE_DEFAUT;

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

    // Mode debug pour visualiser les points des coins des meubles
    private boolean debugModeCoinsMeubles = true;

    // Vue / navigation
    /** Couleur de la grille. */
    private final Color gridColor = new Color(205, 205, 205);
    /** Niveau de zoom courant (1.0 = taille de base). */
    private double zoomLevel = 1.0;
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
    /** État initial du thermostat avant drag pour Undo/Redo. */
    private Integer thermoDragStartIndexMur = null;
    private Double thermoDragStartOffset = null;

    // --- Mode création pièce irrégulière ---
    private final IrregularRoomCreationHandler irregularRoomHandler = new IrregularRoomCreationHandler();
    private final IrregularRoomRenderer irregularRoomRenderer = new IrregularRoomRenderer(irregularRoomHandler);
    /** Sauvegarde des sommets originaux pour annuler le mode édition */
    private java.util.List<org.example.domain.models.piece.Point> sommetsOriginauxEdition = null;
    /** Sauvegarde des sommets au début du drag pour undo/redo */
    private java.util.List<org.example.domain.models.piece.Point> sommetsAvantDrag = null;
    /* ======================= Listeners de sélection ======================= */
    public interface ElementSelectionListener { void onElementSelectionChanged(int newIndex); }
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
                // En mode édition, appliquer les modifications en temps réel directement dans la pièce
                // On vérifie qu'on est en mode édition en vérifiant si on a sauvegardé les sommets originaux
                if (controleur != null && estEnModeCreationPieceIrreguliere() && sommetsOriginauxEdition != null) {
                    org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
                    if (forme == org.example.domain.models.piece.FormePiece.IRREGULIERE) {
                        // Appliquer les modifications en temps réel directement dans la pièce existante
                        java.util.List<org.example.domain.models.piece.Point> nouveauxSommets =
                            irregularRoomHandler.getSommetsPourFinalisation();
                        if (nouveauxSommets.size() >= 3) {
                            try {
                                // Modifier directement les sommets de la pièce existante (sans recréer la pièce)
                                controleur.modifierSommetsPiece(nouveauxSommets);
                            } catch (Exception e) {
                                // Ignorer les erreurs pendant le drag (peut être temporairement invalide)
                            }
                        }
                    }
                }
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

    /* ======================= Constructeurs ======================= */

    /**
     * Constructeur simplifié (utilisé si on n’a que le SelectionService).
     */
    public EditorPanel(SelectionService selectionService) {
        this(null, selectionService, null);
    }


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

        // Gestion de la touche Échap pour annuler le mode création/édition
        setFocusable(true);
        addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(java.awt.event.KeyEvent e) {
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ESCAPE && (estEnModeCreation() || estEnModeEdition())) {
                    // Si on a des sommets originaux sauvegardés, c'est qu'on était en mode édition
                    if (estEnModeEdition()) {
                        annulerModeEditionPieceIrreguliere();
                    } else {
                    annulerModeCreationPieceIrreguliere();
                    }
                }
            }
        });

        // Gestion clics / drag
        /* ---------- Gestion des clics souris (sélection / drag / pan / fil) ---------- */
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                boolean clicSurObjet = false;   // <--- AJOUT
                if (SwingUtilities.isRightMouseButton(e)) {
                        // En mode création ou édition, clic droit supprime le point le plus proche (si au moins 4 points)
                        // OU permet le panning si on ne clique pas sur un point
                        if (estEnModeCreation() || estEnModeEdition()) {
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

                        // Mode création ou édition pièce irrégulière : priorité absolue
                        if (estEnModeCreation() || estEnModeEdition()) {
                            double seuil = calculerSeuilSelection();

                            boolean handled = irregularRoomHandler.handleMousePressed(xPouces, yPouces, false, e.isControlDown(), seuil);
                            if (handled) {
                                dragStartX = xPouces;
                                dragStartY = yPouces;
                                // Sauvegarder les sommets au début du drag (seulement en mode édition)
                                if (estEnModeEdition() && controleur != null && sommetsAvantDrag == null) {
                                    java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
                                    if (sommets != null && !sommets.isEmpty()) {
                                        sommetsAvantDrag = new ArrayList<>();
                                        for (org.example.domain.models.piece.Point p : sommets) {
                                            sommetsAvantDrag.add(new org.example.domain.models.piece.Point(p));
                                        }
                                    }
                                }
                                repaint();
                                return;
                            }
                            // Si on ne clique ni sur un point ni sur une arête, ne rien faire
                            return;
                        }

                    //  Mode FIL : le clic sert à étendre le fil, on ne fait PAS la logique drains/meubles
                    if (OUTIL_FIL.equals(outilActif)) {

                        //  1) Si pas en mode manuel, on ignore les clics sur la grille
                        // (le fil se fera seulement via "Générer automatiquement")
                        if (org.example.App.filPanel != null && !org.example.App.filPanel.isModeManuel()) {
                            // optionnel : petit message
                            org.example.App.filPanel.setMessage("Mode auto : utilisez 'Générer automatiquement' (activez Manuel pour cliquer).");
                            return;
                        }

                        Grille grille = controleur.getGrille();
                        if (grille != null) {
                            NoeudGrille noeud = trouverNoeudLePlusProche(grille, xPouces, yPouces);
                            if (noeud != null) {
                                // Sauvegarder l'ancien chemin pour undo/redo
                                List<NoeudGrille> ancienChemin = null;
                                if (controleur.getFil() != null) {
                                    ancienChemin = new ArrayList<>(controleur.getFil().getChemin());
                                }
                                
                                boolean ok = controleur.etendreFil(noeud);

                                if (!ok) {
                                    String err = controleur.getDerniereErreurFil();
                                    if (org.example.App.filPanel != null) {
                                        org.example.App.filPanel.setMessage(err);
                                    }
                                } else {
                                    if (org.example.App.filPanel != null) {
                                        org.example.App.filPanel.setMessage("");
                                    }
                                    
                                    // Enregistrer la commande undo/redo
                                    if (gestionnaireAnnulation != null) {
                                        List<NoeudGrille> nouveauChemin = null;
                                        if (controleur.getFil() != null) {
                                            nouveauChemin = new ArrayList<>(controleur.getFil().getChemin());
                                        }
                                        org.example.domain.services.CommandeModifierFil cmd = 
                                            new org.example.domain.services.CommandeModifierFil(controleur, ancienChemin, nouveauChemin);
                                        gestionnaireAnnulation.enregistrer(cmd);
                                    }
                                }

                                repaint();
                            }
                        }

                        return; //  pas de sélection drain/meuble en mode FIL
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
                    // === THERMOSTAT : test de clic proche du thermostat ===
                    if (controleur != null && controleur.aUnThermostat()) {
                        org.example.domain.models.piece.Thermostat thermo = controleur.getThermostat();
                        double[] posThermo = controleur.getThermostatPositionPouces();

                        if (thermo != null && posThermo != null) {

                            int cx = worldToScreenX(posThermo[0]);
                            int cy = worldToScreenY(posThermo[1]);

                            int w = (int) Math.round(thermo.getLargeurPouces() * pixelsParPouce());
                            int h = (int) Math.round(thermo.getProfondeurPouces() * pixelsParPouce());

                            // Rectangle de hit-test autour du thermostat
                            java.awt.Rectangle rect = new java.awt.Rectangle(
                                    cx - w / 2,
                                    cy - h / 2,
                                    w,
                                    h
                            );

                            if (rect.contains(e.getPoint())) {
                                // On a cliqué sur le thermostat
                                clicSurObjet = true;
                                enDragThermostat = true;  // on se prépare à le déplacer

                                // AJOUT : mémoriser l'état initial pour Undo/Redo
                                if (gestionnaireAnnulation != null && controleur != null) {
                                    var dto = controleur.getThermostatDTO();
                                    if (dto != null) {
                                        thermoDragStartIndexMur = dto.indexMur();
                                        thermoDragStartOffset   = dto.distanceDepuisDebut();
                                    } else {
                                        thermoDragStartIndexMur = null;
                                        thermoDragStartOffset   = null;
                                    }
                                }

                                if (selectionService != null) {
                                    selectionService.setSelectionCourante(thermo);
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
                            // On enlève juste la sélection de drain et de meuble,
                            // mais on NE touche PAS à elementSelectionneIndex ici.
                            drainSelectionne = null;
                            setMeubleSelectionIndex(-1);

                            // Sélection visuelle de l’élément chauffant
                            setElementSelectionIndex(indexElem);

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
                            return; // on s'arrête ici, on ne passe pas au test des meubles
                        } else {    // 3) Sinon, on regarde les meubles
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

                                    // *** NOUVEAU : en mode gomme → supprimer le fil s'il existe ***
                                    if ("delete".equals(outilActif) && controleur != null && controleur.aUnFil()) {
                                        // Sauvegarder l'ancien chemin pour undo/redo
                                        List<NoeudGrille> ancienChemin = null;
                                        if (controleur.getFil() != null) {
                                            ancienChemin = new ArrayList<>(controleur.getFil().getChemin());
                                        }
                                        
                                        controleur.supprimerFil();
                                        
                                        // Enregistrer la commande undo/redo
                                        if (gestionnaireAnnulation != null) {
                                            org.example.domain.services.CommandeModifierFil cmd = 
                                                new org.example.domain.services.CommandeModifierFil(controleur, ancienChemin, null);
                                            gestionnaireAnnulation.enregistrer(cmd);
                                        }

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
            }

            @Override public void mouseReleased(MouseEvent e) {
                // Réinitialiser le drag de point en mode création ou édition
                if (estEnModeCreation() || estEnModeEdition()) {
                    // Enregistrer la commande undo/redo si des sommets ont été modifiés
                    if (sommetsAvantDrag != null && controleur != null && gestionnaireAnnulation != null) {
                        java.util.List<org.example.domain.models.piece.Point> sommetsApresDrag = controleur.getSommetsPiece();
                        if (sommetsApresDrag != null && !sommetsApresDrag.equals(sommetsAvantDrag)) {
                            // Vérifier si les sommets ont réellement changé
                            boolean sommetsModifies = false;
                            if (sommetsApresDrag.size() == sommetsAvantDrag.size()) {
                                for (int i = 0; i < sommetsApresDrag.size(); i++) {
                                    org.example.domain.models.piece.Point p1 = sommetsApresDrag.get(i);
                                    org.example.domain.models.piece.Point p2 = sommetsAvantDrag.get(i);
                                    if (p1.getX() != p2.getX() || p1.getY() != p2.getY()) {
                                        sommetsModifies = true;
                                        break;
                                    }
                                }
                            } else {
                                sommetsModifies = true; // Le nombre de sommets a changé
                            }
                            
                            if (sommetsModifies) {
                                CommandeModifierSommets cmd = new CommandeModifierSommets(
                                        controleur,
                                        sommetsAvantDrag,
                                        sommetsApresDrag
                                );
                                gestionnaireAnnulation.enregistrer(cmd);
                            }
                        }
                        sommetsAvantDrag = null; // Nettoyer
                    }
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

                    // Enregistrer la commande undo/redo pour le drag du thermostat
                    if (enDragThermostat && gestionnaireAnnulation != null && controleur != null) {
                        var nouveauDTO = controleur.getThermostatDTO();
                        if (nouveauDTO != null && thermoDragStartIndexMur != null && thermoDragStartOffset != null) {
                            // Vérifier si la position a réellement changé
                            if (nouveauDTO.indexMur() != thermoDragStartIndexMur || 
                                Math.abs(nouveauDTO.distanceDepuisDebut() - thermoDragStartOffset) > 0.01) {
                                org.example.domain.services.CommandeModifierThermostat cmd = 
                                    new org.example.domain.services.CommandeModifierThermostat(
                                        controleur,
                                        thermoDragStartIndexMur,
                                        thermoDragStartOffset,
                                        nouveauDTO.indexMur(),
                                        nouveauDTO.distanceDepuisDebut());
                                gestionnaireAnnulation.enregistrer(cmd);
                            }
                        }
                        thermoDragStartIndexMur = null;
                        thermoDragStartOffset = null;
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

                // Mettre à jour l'arête survolée et le point survolé en mode création ou édition
                if (estEnModeCreation() || estEnModeEdition()) {
                    double[] coords = mouseToWorldCoords(e);
                    double seuil = calculerSeuilSelection();
                    irregularRoomHandler.handleMouseMoved(coords[0], coords[1], seuil);
                    repaint();
                }
            }

            @Override public void mouseDragged(MouseEvent e) {
                updateCoordLabel(e.getX(), e.getY());

                // Gérer le drag d'un point en mode création ou édition
                if (estEnModeCreation() || estEnModeEdition()) {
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
                // Drag du thermostat le long du mur le plus proche (tous murs, irrégulier inclus)
                // === Drag du thermostat le long du mur le plus proche (sans dépasser les coins) ===
                // === Drag du thermostat le long du mur le plus proche (sans dépasser les coins) ===
                if (controleur != null && enDragThermostat) {

                    double xP = screenToWorldX(e.getX());
                    double yP = screenToWorldY(e.getY());

                    org.example.domain.models.piece.Piece piece = controleur.getPieceReelle();
                    if (piece == null) return;

                    java.util.List<org.example.domain.models.piece.Mur> murs = piece.getMurs();
                    if (murs == null || murs.isEmpty()) return;

                    org.example.domain.models.piece.Thermostat thermo = controleur.getThermostat();
                    if (thermo == null) return;

                    int bestIndex = -1;
                    double bestDist2 = Double.POSITIVE_INFINITY;
                    double bestOffset = 0.0;

                    for (int i = 0; i < murs.size(); i++) {
                        org.example.domain.models.piece.Mur m = murs.get(i);
                        org.example.domain.models.piece.Point a = m.getDebut();
                        org.example.domain.models.piece.Point b = m.getFin();

                        double ax = a.getX(), ay = a.getY();
                        double bx = b.getX(), by = b.getY();
                        double vx = bx - ax, vy = by - ay;

                        double len2 = vx * vx + vy * vy;
                        if (len2 <= 1e-9) continue; // mur de longueur quasi nulle

                        // projection du point (xP,yP) sur le segment
                        double t = ((xP - ax) * vx + (yP - ay) * vy) / len2;
                        t = Math.max(0.0, Math.min(1.0, t));  // clamp sur le segment

                        double px = ax + t * vx;
                        double py = ay + t * vy;

                        double dx = xP - px;
                        double dy = yP - py;
                        double d2 = dx * dx + dy * dy; // distance² du point au mur

                        double len = Math.sqrt(len2);
                        double centreSouhaite = t * len; // position du centre le long du mur

                        // On laisse la gestion "ne dépasse pas les coins" à la méthode commune
                        double offsetCorrige = clampOffsetThermostat(m, thermo, centreSouhaite);

                        if (d2 < bestDist2) {
                            bestDist2 = d2;
                            bestIndex = i;
                            bestOffset = offsetCorrige;
                        }
                    }

                    if (bestIndex >= 0) {
                        controleur.definirThermostatPouces(bestIndex, bestOffset);
                        repaint();
                    }

                    return;
                }


                // Drag d'un élément chauffant mural : peut maintenant changer de mur
                if (controleur != null && elementSelectionneIndex >= 0 && enDragElement) {
                    // Position de la souris en pouces
                    double xP = screenToWorldX(e.getX());
                    double yP = screenToWorldY(e.getY());

                    var vues = controleur.listerElementsChauffants();
                    if (elementSelectionneIndex < vues.size()) {
                        IVueElementChauffant v = vues.get(elementSelectionneIndex);

                        // On cherche le mur le plus proche + l'offset correspondant
                        MurOffset mo = trouverMurEtOffsetLePlusProche(xP, yP, v);
                        if (mo != null) {

                            int murActuel = v.getIndexMur();
                            double offsetActuel = v.getOffset();

                            // 1) Changer de mur si besoin
                            if (murActuel != mo.indexMur) {
                                controleur.changerMurElementChauffant(elementSelectionneIndex, mo.indexMur);
                            }

                            // 2) Mettre à jour l'offset
                            if (Math.abs(offsetActuel - mo.offset) > 1e-6) {
                                controleur.deplacerElementChauffant(elementSelectionneIndex, mo.offset);
                            }

                            // 3) S'assurer que la longueur est compatible avec ce mur
                            controleur.adapterLongueurElementChauffant(elementSelectionneIndex);

                        repaint();
                    }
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
     * Pour les pièces rectangulaires: définit directement les dimensions.
     * Pour les pièces irrégulières: redimensionne proportionnellement basé sur le bounding box.
     * Met à jour la pièce dans le contrôleur + sélection + zoom.
     */
    public void setPieceDimensionsPouces(double largeur, double longueur) {
        if (largeur <= 0 || longueur <= 0 || controleur == null) return;

        org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
        if (forme == org.example.domain.models.piece.FormePiece.IRREGULIERE) {
            // Pour une pièce irrégulière, calculer les facteurs de redimensionnement
            // basés sur le bounding box actuel
            java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
            if (sommets == null || sommets.isEmpty()) {
                return;
            }

            // Sauvegarder les anciens sommets pour undo/redo
            java.util.List<org.example.domain.models.piece.Point> anciensSommets = new ArrayList<>();
            for (org.example.domain.models.piece.Point p : sommets) {
                anciensSommets.add(new org.example.domain.models.piece.Point(p));
            }

            // Calculer le bounding box actuel
            double minX = sommets.get(0).getX();
            double maxX = sommets.get(0).getX();
            double minY = sommets.get(0).getY();
            double maxY = sommets.get(0).getY();
            for (org.example.domain.models.piece.Point p : sommets) {
                minX = Math.min(minX, p.getX());
                maxX = Math.max(maxX, p.getX());
                minY = Math.min(minY, p.getY());
                maxY = Math.max(maxY, p.getY());
            }

            double largeurActuelle = maxX - minX;  // Dimension X (horizontale)
            double longueurActuelle = maxY - minY; // Dimension Y (verticale)

            if (largeurActuelle <= 0 || longueurActuelle <= 0) {
                return;
            }

            // Calculer les facteurs de redimensionnement
            // largeur = Y (vertical), longueur = X (horizontal)
            double facteurX = longueur / largeurActuelle;  // longueur (X) / largeurActuelle (X)
            double facteurY = largeur / longueurActuelle;  // largeur (Y) / longueurActuelle (Y)

            // Redimensionner proportionnellement
            controleur.redimensionnerPieceProportionnellement(facteurX, facteurY);
            
            // Obtenir les nouveaux sommets après redimensionnement
            java.util.List<org.example.domain.models.piece.Point> nouveauxSommets = controleur.getSommetsPiece();
            
            // Enregistrer la commande undo/redo
            if (gestionnaireAnnulation != null && nouveauxSommets != null && !nouveauxSommets.isEmpty()) {
                CommandeRedimensionnerPiece cmd = new CommandeRedimensionnerPiece(
                        controleur,
                        anciensSommets,
                        nouveauxSommets
                );
                gestionnaireAnnulation.enregistrer(cmd);
            }
        } else {
            // Pour une pièce rectangulaire, sauvegarder les anciennes dimensions
            org.example.domain.vue.IVuePiece pieceActuelle = controleur.getPiece();
            double ancienneLongueur = pieceActuelle != null ? pieceActuelle.getLongueur() : 0;
            double ancienneLargeur = pieceActuelle != null ? pieceActuelle.getLargeur() : 0;
            
            // Appliquer le redimensionnement
            controleur.definirPiece(longueur, largeur);
            
            // Enregistrer la commande undo/redo
            if (gestionnaireAnnulation != null && (ancienneLongueur != longueur || ancienneLargeur != largeur)) {
                CommandeRedimensionnerPiece cmd = new CommandeRedimensionnerPiece(
                        controleur,
                        ancienneLongueur, ancienneLargeur,
                        longueur, largeur
                );
                gestionnaireAnnulation.enregistrer(cmd);
            }
        }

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
     * - redéfinit la pièce avec les nouvelles dimensions (crée une NOUVELLE pièce rectangulaire)
     */
    public void nouvellePieceRectangulairePieds(double longueurFt, double largeurFt) {
        if (controleur == null) return;
        if (longueurFt <= 0 || largeurFt <= 0) return;

        // 1) Effacer tous les éléments chauffants et meubles
        effacerTousElementsEtMeubles();

        // 2) Convertir en pouces
        double longueurPouces = longueurFt * 12.0;
        double largeurPouces = largeurFt * 12.0;

        // 3) Créer une NOUVELLE pièce rectangulaire (pas juste redimensionner)
        controleur.definirPiece(longueurPouces, largeurPouces);

        // 4) Mettre à jour les dimensions pour l'affichage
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
    public void setOutilActif(String outil)
    {
        this.outilActif = outil;// pour redessiner si on veut montrer quelque chose à l'écran
        if (OUTIL_FIL.equals(outilActif) && controleur != null) {
            controleur.genererGrille(PAS_GRILLE_DEFAUT); // ou pas par défaut
        }
        repaint();  // pour redessiner si on veut montrer quelque chose à l'écran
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
     * Finalise la création ou la modification de la pièce irrégulière avec les points collectés.
     * @return true si la création/modification a réussi, false sinon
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

        // Distinguer entre création et édition
        // Si on a sauvegardé les sommets originaux, c'est qu'on est en mode édition
        if (sommetsOriginauxEdition != null) {
            // Mode édition : mettre à jour les sommets sans effacer les éléments
            appliquerModificationsPieceIrreguliere();
        } else {
            // Mode création : créer une nouvelle pièce (efface les éléments)
            nouvellePieceIrreguliere(irregularRoomHandler.getSommetsPourFinalisation());
            irregularRoomHandler.annuler();
        }
        return true;
    }

    /**
     * Vérifie si on est en mode création de pièce irrégulière.
     */
    public boolean estEnModeCreationPieceIrreguliere() {
        return irregularRoomHandler.isActive();
    }

    /**
     * Active le mode édition de pièce irrégulière.
     * Charge les sommets existants de la pièce pour les modifier directement.
     */
    public void activerModeEditionPieceIrreguliere() {
        if (controleur == null) return;

        org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
        if (forme != org.example.domain.models.piece.FormePiece.IRREGULIERE) {
            JOptionPane.showMessageDialog(this,
                "Le mode édition n'est disponible que pour les pièces irrégulières.",
                "Information",
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
        if (sommets == null || sommets.isEmpty()) {
            return;
        }

        // Sauvegarder les sommets originaux pour pouvoir annuler (via ESC)
        sommetsOriginauxEdition = new ArrayList<>();
        for (org.example.domain.models.piece.Point p : sommets) {
            sommetsOriginauxEdition.add(new org.example.domain.models.piece.Point(p));
        }

        // Charger les sommets dans le handler pour l'affichage interactif
        irregularRoomHandler.activerModeEdition(sommets);
        repaint();
    }

    /**
     * Synchronise le handler avec la pièce réelle après une modification directe.
     */
    public void synchroniserHandlerAvecPiece() {
        if (controleur == null || !estEnModeCreationPieceIrreguliere()) return;

        java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();
        if (sommets != null && !sommets.isEmpty()) {
            // Recharger les sommets dans le handler pour synchronisation
            irregularRoomHandler.activerModeEdition(sommets);
        }
    }

    /**
     * Applique les modifications des sommets en mode édition.
     * Met à jour la pièce avec les nouveaux sommets.
     */
    public void appliquerModificationsPieceIrreguliere() {
        if (!irregularRoomHandler.isActive() || controleur == null) {
            return;
        }

        java.util.List<org.example.domain.models.piece.Point> nouveauxSommets =
            irregularRoomHandler.getSommetsPourFinalisation();

        if (nouveauxSommets.size() < 3) {
            JOptionPane.showMessageDialog(this,
                "Une pièce irrégulière doit avoir au moins 3 sommets.",
                "Erreur",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Sauvegarder les anciens sommets pour undo/redo (si pas déjà sauvegardés par le drag)
        java.util.List<org.example.domain.models.piece.Point> anciensSommets = null;
        if (sommetsAvantDrag == null) {
            // Sauvegarder les sommets actuels avant modification
            java.util.List<org.example.domain.models.piece.Point> sommetsActuels = controleur.getSommetsPiece();
            if (sommetsActuels != null && !sommetsActuels.isEmpty()) {
                anciensSommets = new ArrayList<>();
                for (org.example.domain.models.piece.Point p : sommetsActuels) {
                    anciensSommets.add(new org.example.domain.models.piece.Point(p));
                }
            }
        } else {
            anciensSommets = sommetsAvantDrag;
        }

        // Appliquer les modifications (déjà fait en temps réel, mais on confirme ici)
        controleur.modifierSommetsPiece(nouveauxSommets);

        // Enregistrer la commande undo/redo si les sommets ont changé
        if (anciensSommets != null && gestionnaireAnnulation != null) {
            // Vérifier si les sommets ont réellement changé
            boolean sommetsModifies = false;
            if (nouveauxSommets.size() == anciensSommets.size()) {
                for (int i = 0; i < nouveauxSommets.size(); i++) {
                    org.example.domain.models.piece.Point p1 = nouveauxSommets.get(i);
                    org.example.domain.models.piece.Point p2 = anciensSommets.get(i);
                    if (p1.getX() != p2.getX() || p1.getY() != p2.getY()) {
                        sommetsModifies = true;
                        break;
                    }
                }
            } else {
                sommetsModifies = true; // Le nombre de sommets a changé
            }
            
            if (sommetsModifies) {
                CommandeModifierSommets cmd = new CommandeModifierSommets(
                        controleur,
                        anciensSommets,
                        nouveauxSommets
                );
                gestionnaireAnnulation.enregistrer(cmd);
            }
        }

        // Nettoyer les sauvegardes
        sommetsOriginauxEdition = null;
        sommetsAvantDrag = null;

        // Désactiver le mode édition
        irregularRoomHandler.annuler();

        // Mettre à jour l'affichage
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
     * Annule le mode édition de pièce irrégulière sans appliquer les modifications.
     * Restaure les sommets originaux.
     */
    public void annulerModeEditionPieceIrreguliere() {
        // Restaurer les sommets originaux si on était en mode édition
        if (sommetsOriginauxEdition != null && controleur != null) {
            try {
                controleur.modifierSommetsPiece(sommetsOriginauxEdition);
            } catch (Exception e) {
                // Ignorer les erreurs de restauration
            }
            sommetsOriginauxEdition = null;
        }

        irregularRoomHandler.annuler();
        repaint();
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

        // Longueur = axe X, largeur = axe Y
        double pieceWidthPx  = pieceLongueurPouces * ppi;
        double pieceHeightPx = pieceLargeurPouces  * ppi;

        viewOffsetX = (int) Math.round((width  - pieceWidthPx)  / 2.0);
        viewOffsetY = (int) Math.round((height - pieceHeightPx) / 2.0);

        repaint();
    }


    /** Force un repaint explicite. */
    public void refresh() { repaint(); }

    /**
     * Méthode helper pour enregistrer une commande undo/redo pour le thermostat.
     * Utilisée par ToolPanel qui n'a pas accès direct au GestionnaireAnnulation.
     */
    public void enregistrerCommandeThermostat(Integer ancienIndexMur, Double ancienOffsetPouces,
                                               Integer nouveauIndexMur, Double nouveauOffsetPouces) {
        if (gestionnaireAnnulation != null && controleur != null) {
            org.example.domain.services.CommandeModifierThermostat cmd = 
                new org.example.domain.services.CommandeModifierThermostat(
                    controleur, ancienIndexMur, ancienOffsetPouces, nouveauIndexMur, nouveauOffsetPouces);
            gestionnaireAnnulation.enregistrer(cmd);
        }
    }

    /**
     * Utilitaire pour le panneau latéral : place le thermostat sur un mur
     * en s'assurant que le rectangle ne dépasse pas les coins, et enregistre
     * automatiquement l'opération dans l'Undo/Redo.
     */
    public void setThermostatDepuisSidePanel(Integer indexMur, Double distanceDepuisDebut) {
        if (controleur == null || indexMur == null || distanceDepuisDebut == null) return;

        org.example.domain.models.piece.Thermostat thermo = controleur.getThermostat();
        if (thermo == null) return;

        java.util.List<org.example.domain.models.piece.Mur> murs = controleur.listerMurs();
        if (murs == null || indexMur < 0 || indexMur >= murs.size()) return;

        org.example.domain.models.piece.Mur mur = murs.get(indexMur);

        // Ancien état pour Undo
        Integer ancienIndex  = null;
        Double  ancienOffset = null;
        if (gestionnaireAnnulation != null) {
            var dto = controleur.getThermostatDTO();
            if (dto != null) {
                ancienIndex  = dto.indexMur();
                ancienOffset = dto.distanceDepuisDebut();
            }
        }

        double offsetCorrige = clampOffsetThermostat(mur, thermo, distanceDepuisDebut);
        controleur.definirThermostatPouces(indexMur, offsetCorrige);

        // Enregistrement Undo/Redo
        if (gestionnaireAnnulation != null) {
            var nouveauDTO = controleur.getThermostatDTO();
            if (nouveauDTO != null &&
                    (ancienIndex == null || !ancienIndex.equals(nouveauDTO.indexMur()) ||
                            ancienOffset == null || Math.abs(ancienOffset - nouveauDTO.distanceDepuisDebut()) > 0.01)) {

                org.example.domain.services.CommandeModifierThermostat cmd =
                        new org.example.domain.services.CommandeModifierThermostat(
                                controleur,
                                ancienIndex, ancienOffset,
                                nouveauDTO.indexMur(),
                                nouveauDTO.distanceDepuisDebut()
                        );
                gestionnaireAnnulation.enregistrer(cmd);
            }
        }

        repaint();
    }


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
//    @Override
//    protected void paintComponent(Graphics g) {
//        super.paintComponent(g);
//        Graphics2D g2 = (Graphics2D) g.create();
//        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
//
//        drawPiece(g2);                // 1) pièce
//        drawGridInsidePiece(g2);      // 2) grille
//        drawMurs(g2);                 // 2.5) numéros des murs (après la grille pour être visibles)
//        drawElementsChauffants(g2);
//         // 3) éléments chauffants (sous les meubles)
//        drawMeubles(g2);              // 4) meubles
//        drawDrains(g2);               // 5) drains
//        // 6) points en cours de création ou édition
//        if (estEnModeCreation() || estEnModeEdition()) {
//            irregularRoomRenderer.render(g2, viewOffsetX, viewOffsetY, pixelsParPouce());
//        }
//        drawThermostat(g2);           // 7) thermostat
//        drawInfo(g2);
//        if ("Édition".equals(mode) && OUTIL_FIL.equals(outilActif)) {
//            dessinerAireMembrane(g2);
//            dessinerIntersectionsMembrane(g2);
//        }
//        drawFil(g2);
//        g2.dispose();
//
//    }
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawPiece(g2);
        drawMurs(g2);

        // ✅ Membrane + points AVANT le fil
        if ("Édition".equals(mode) && OUTIL_FIL.equals(outilActif)) {
            dessinerAireMembrane(g2);
            dessinerIntersectionsMembrane(g2);
        }

        drawGridInsidePiece(g2);
        drawElementsChauffants(g2);
        drawMeubles(g2);
        drawDrains(g2);

        if (estEnModeCreation()) {
            irregularRoomRenderer.render(g2, viewOffsetX, viewOffsetY, pixelsParPouce());
        }

        drawThermostat(g2);
        drawInfo(g2);

        // ✅ Fil en dernier : toujours visible
        drawFil(g2);

        g2.dispose();
    }


    private void drawPiece(Graphics2D g2) {
        // Ne pas dessiner la pièce seulement en mode création (nouvelle pièce)
        // En mode édition, on dessine la pièce pour voir les meubles et éléments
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
     * Les numéros sont placés à l'extérieur de la pièce et au-dessus de la grille.
     */
    private void drawMurs(Graphics2D g2) {
        // Ne pas dessiner les murs seulement en mode création
        // En mode édition, on dessine les murs pour voir la pièce complète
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

        // Obtenir les informations de la pièce pour vérifier si un point est à l'intérieur
        org.example.domain.models.piece.FormePiece forme = controleur.getFormePiece();
        java.util.List<org.example.domain.models.piece.Point> sommets = null;
        Rectangle pieceRect = null;
        if (forme == org.example.domain.models.piece.FormePiece.IRREGULIERE) {
            sommets = controleur.getSommetsPiece();
        } else if (forme == org.example.domain.models.piece.FormePiece.RECTANGULAIRE) {
            pieceRect = pieceRectPixels();
        }

        for (int i = 0; i < murs.size(); i++) {
            org.example.domain.models.piece.Mur mur = murs.get(i);
            org.example.domain.models.piece.Point debut = mur.getDebut();
            org.example.domain.models.piece.Point fin = mur.getFin();

            // Calculer le point milieu du mur
            double midX = (debut.getX() + fin.getX()) / 2.0;
            double midY = (debut.getY() + fin.getY()) / 2.0;

            // Calculer la direction perpendiculaire pour décaler le numéro vers l'extérieur
            double dx = fin.getX() - debut.getX();
            double dy = fin.getY() - debut.getY();
            double length = Math.sqrt(dx * dx + dy * dy);

            double offsetX = midX;
            double offsetY = midY;

            if (length > 0) {
                // Vecteur perpendiculaire normalisé (tourné de 90°)
                double perpX = -dy / length;
                double perpY = dx / length;

                // Décaler de 30 pixels vers l'extérieur (augmenté pour être plus visible)
                double offsetPixels = 30.0 / ppi;

                // Essayer d'abord dans une direction
                double testX = midX + perpX * offsetPixels;
                double testY = midY + perpY * offsetPixels;

                // Vérifier si ce point est à l'intérieur de la pièce
                boolean estInterieur = false;
                if (forme == org.example.domain.models.piece.FormePiece.IRREGULIERE && sommets != null) {
                    estInterieur = pointDansPolygone(
                        new org.example.domain.models.piece.Point(testX, testY),
                        sommets
                    );
                } else if (forme == org.example.domain.models.piece.FormePiece.RECTANGULAIRE && pieceRect != null) {
                    int screenTestX = (int) Math.round(viewOffsetX + testX * ppi);
                    int screenTestY = (int) Math.round(viewOffsetY + testY * ppi);
                    estInterieur = pieceRect.contains(screenTestX, screenTestY);
                }

                // Si le point est à l'intérieur, inverser la direction
                if (estInterieur) {
                    offsetX = midX - perpX * offsetPixels;
                    offsetY = midY - perpY * offsetPixels;
                } else {
                    offsetX = testX;
                    offsetY = testY;
                }
            }

            // Convertir en coordonnées écran
            int screenX = (int) Math.round(viewOffsetX + offsetX * ppi);
            int screenY = (int) Math.round(viewOffsetY + offsetY * ppi);

            // Dessiner un fond semi-transparent pour le numéro
            String numStr = String.valueOf(i);
            int textWidth = fm.stringWidth(numStr);
            int textHeight = fm.getAscent();
            int padding = 4;

            g2.setColor(new Color(255, 255, 255, 230)); // Plus opaque pour être plus visible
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
        java.util.List<org.example.domain.models.piece.Mur> murs = controleur.listerMurs();
        java.util.List<org.example.domain.models.piece.Point> sommets = controleur.getSommetsPiece();

        for (int i = 0; i < elems.size(); i++) {
            IVueElementChauffant e = elems.get(i);

            int idxMur = e.getIndexMur();
            if (idxMur < 0 || idxMur >= murs.size()) {
                // Fallback : si jamais l'index est invalide, on garde un dessin axis-aligné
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
                continue;
            }

            org.example.domain.models.piece.Mur mur = murs.get(idxMur);
            org.example.domain.models.piece.Point debut = mur.getDebut();
            org.example.domain.models.piece.Point fin   = mur.getFin();

            double ax = debut.getX();
            double ay = debut.getY();
            double bx = fin.getX();
            double by = fin.getY();

            double dx = bx - ax;
            double dy = by - ay;
            double longueurMur = Math.hypot(dx, dy);
            if (longueurMur < 1e-6) {
                // mur dégénéré, on ne dessine rien
                continue;
            }

            // Vecteur unitaire le long du mur
            double ux = dx / longueurMur;
            double uy = dy / longueurMur;

            // Données de l'élément le long du mur
            double offset = clamp(e.getOffset(), 0.0, longueurMur);
            double longueurSurMur = e.getLongueurMurale();
            if (longueurSurMur < 0) longueurSurMur = 0;
            if (offset + longueurSurMur > longueurMur) {
                longueurSurMur = Math.max(0, longueurMur - offset);
            }

            double profondeur = e.getProfondeur();
            if (profondeur < 0) profondeur = 0;

            // Points sur le mur
            double p0x = ax + ux * offset;
            double p0y = ay + uy * offset;
            double p1x = ax + ux * (offset + longueurSurMur);
            double p1y = ay + uy * (offset + longueurSurMur);

            // Normale "brute" (à gauche du segment)
            double nx = -uy;
            double ny =  ux;

            // Essayer d'orienter la normale vers l'intérieur de la pièce
            if (sommets != null && sommets.size() >= 3) {
                double mx = (p0x + p1x) / 2.0;
                double my = (p0y + p1y) / 2.0;
                double eps = 0.5; // 0.5 pouce

                org.example.domain.models.piece.Point test1 =
                        new org.example.domain.models.piece.Point(mx + nx * eps, my + ny * eps);

                if (!pointDansPolygone(test1, sommets)) {
                    // Essayer de l'autre côté
                    org.example.domain.models.piece.Point test2 =
                            new org.example.domain.models.piece.Point(mx - nx * eps, my - ny * eps);
                    if (pointDansPolygone(test2, sommets)) {
                        nx = -nx;
                        ny = -ny;
                    }
                }
            }

            // Les 4 coins du radiateur (p0 -> p1 sur le mur, puis vers l'intérieur)
            double p2x = p1x + nx * profondeur;
            double p2y = p1y + ny * profondeur;
            double p3x = p0x + nx * profondeur;
            double p3y = p0y + ny * profondeur;

            int[] xs = {
                    worldToScreenX(p0x),
                    worldToScreenX(p1x),
                    worldToScreenX(p2x),
                    worldToScreenX(p3x)
            };
            int[] ys = {
                    worldToScreenY(p0y),
                    worldToScreenY(p1y),
                    worldToScreenY(p2y),
                    worldToScreenY(p3y)
            };

            boolean selected = (i == elementSelectionneIndex);

            // Remplissage
            g2.setColor(selected ? new Color(255, 190, 120) : new Color(255, 170, 90));
            g2.fillPolygon(xs, ys, 4);

            // Contour
            g2.setColor(selected ? new Color(210, 110, 40) : new Color(180, 100, 45));
            g2.setStroke(new BasicStroke(selected ? 3f : 2f));
            g2.drawPolygon(xs, ys, 4);

            // Serpentin interne : lignes parallèles au mur
            if (longueurSurMur > 0 && profondeur > 0) {
                g2.setStroke(new BasicStroke(1f));
                g2.setColor(new Color(200, 120, 60, 140));

                int nStripes = Math.max(3, (int) Math.round(longueurSurMur / 12.0));
                double step = longueurSurMur / (nStripes + 1);

                for (int k = 1; k <= nStripes; k++) {
                    double u = k * step;

                    double sx0 = p0x + ux * u;
                    double sy0 = p0y + uy * u;
                    double sx1 = sx0 + nx * profondeur;
                    double sy1 = sy0 + ny * profondeur;

                    g2.drawLine(
                            worldToScreenX(sx0), worldToScreenY(sy0),
                            worldToScreenX(sx1), worldToScreenY(sy1)
                    );
                }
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
     */
    private void drawCoinsMeubleDebug(Graphics2D g2, IVueMeuble m, int x, int y, int w, int h) {
        Stroke oldStroke = g2.getStroke();
        Color oldColor = g2.getColor();

        g2.setColor(Color.RED);
        g2.setStroke(new BasicStroke(2f));

        int pointSize = 6;

        // Calculer les 4 coins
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

        // Cercle autour de chaque point
        g2.setColor(new Color(255, 0, 0, 100));
        int circleSize = pointSize * 3;
        g2.drawOval(coinBasGaucheX - circleSize/2, coinBasGaucheY - circleSize/2, circleSize, circleSize);
        g2.drawOval(coinBasDroitX - circleSize/2, coinBasDroitY - circleSize/2, circleSize, circleSize);
        g2.drawOval(coinHautDroitX - circleSize/2, coinHautDroitY - circleSize/2, circleSize, circleSize);
        g2.drawOval(coinHautGaucheX - circleSize/2, coinHautGaucheY - circleSize/2, circleSize, circleSize);

        g2.setStroke(oldStroke);
        g2.setColor(oldColor);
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
        g2.drawString(getTexteMode(), 10, 20);
        g2.drawString("Zoom: " + String.format("%.0f%%", zoomLevel * 100), 10, 40);
        if (!estEnModeCreation()) {
        g2.drawString("Ctrl + Molette pour zoomer | Clic droit = panning", 10, 60);
        }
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
            System.out.println("EditorPanel controleur = " + System.identityHashCode(controleur));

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
        // Mode création = handler actif ET pas de sommets originaux sauvegardés (donc nouvelle création)
        return irregularRoomHandler.isActive() && sommetsOriginauxEdition == null;
    }

    private boolean estEnModeEdition() {
        // Mode édition = handler actif ET sommets originaux sauvegardés (donc édition d'une pièce existante)
        return irregularRoomHandler.isActive() && sommetsOriginauxEdition != null;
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
     * Test simple "point dans polygone" (algorithme du rayon horizontal).
     */
    private boolean pointDansPolygone(
            org.example.domain.models.piece.Point p,
            java.util.List<org.example.domain.models.piece.Point> sommets) {

        if (sommets == null || sommets.size() < 3) {
            return false;
        }

        double x = p.getX();
        double y = p.getY();
        boolean inside = false;
        int n = sommets.size();

        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = sommets.get(i).getX();
            double yi = sommets.get(i).getY();
            double xj = sommets.get(j).getX();
            double yj = sommets.get(j).getY();

            boolean intersect =
                    ((yi > y) != (yj > y)) &&
                            (x < (xj - xi) * (y - yi) / ((yj - yi) == 0 ? 1e-9 : (yj - yi)) + xi);

            if (intersect) {
                inside = !inside;
            }
        }

        return inside;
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

        // Utiliser OptionsApplication pour afficher dans l'unité sélectionnée
        OptionsApplication.UniteImperiale unite = OptionsApplication.getUniteCourante();

        if (unite == OptionsApplication.UniteImperiale.PIEDS_POUCES) {
            // Format impérial avec fractions : X' Y'' Z/W
            String xFormate = ConvertisseurImperial.formaterPiedsPouces(xPouces);
            String yFormate = ConvertisseurImperial.formaterPiedsPouces(yPouces);
            coordLabel.setText(String.format("x = %s,  y = %s", xFormate, yFormate));
        } else {
            double xConverti = OptionsApplication.convertirDepuisPouces(xPouces, unite);
            double yConverti = OptionsApplication.convertirDepuisPouces(yPouces, unite);
            String symbole = unite == OptionsApplication.UniteImperiale.POUCES ? "\"" : "ft";
            coordLabel.setText(String.format("x = %.1f %s,  y = %.1f %s", xConverti, symbole, yConverti, symbole));
        }
    }

    /** Rectangle de la pièce en pixels sur le panel. */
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

    /** Exporte la pièce en format PNG. */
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
    // Représente le mur cible et l'offset le long de ce mur
    private static class MurOffset {
        int indexMur;
        double offset;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    /**
     * Corrige la position du centre du thermostat pour qu'il reste entièrement
     * sur le mur (aucun coin ne dépasse).
     *
     * @param mur            mur porteur du thermostat
     * @param thermo         thermostat concerné
     * @param offsetSouhaite distance depuis le début du mur (centre du thermostat)
     * @return offset corrigé, toujours valide sur ce mur
     */
    private double clampOffsetThermostat(org.example.domain.models.piece.Mur mur,
                                         org.example.domain.models.piece.Thermostat thermo,
                                         double offsetSouhaite) {
        if (mur == null || thermo == null) {
            return offsetSouhaite;
        }

        org.example.domain.models.piece.Point a = mur.getDebut();
        org.example.domain.models.piece.Point b = mur.getFin();

        double ax = a.getX(), ay = a.getY();
        double bx = b.getX(), by = b.getY();
        double dx = bx - ax, dy = by - ay;
        double len = Math.hypot(dx, dy);
        if (len < 1e-9) {
            return 0.0;
        }

        double demiLargeur = Math.max(0.0, thermo.getLargeurPouces() / 2.0);

        double minCentre = demiLargeur;
        double maxCentre = len - demiLargeur;
        if (maxCentre < minCentre) {
            // mur trop court : on place le thermostat au milieu
            minCentre = maxCentre = len / 2.0;
        }

        return clamp(offsetSouhaite, minCentre, maxCentre);
    }

    /**
     * Convertit (x,y) souris → offset le long du mur d'un élément.
     * Hypothèse : pièce rectangulaire alignée aux axes.
     * 0: haut, 1: droite, 2: bas, 3: gauche.
     */
    private double offsetDepuisSouris(IVueElementChauffant e, double xPouces, double yPouces) {
        if (controleur == null) {
            return e.getOffset();
        }

        java.util.List<org.example.domain.models.piece.Mur> murs = controleur.listerMurs();
        int idxMur = e.getIndexMur();

        if (idxMur < 0 || idxMur >= murs.size()) {
            // Fallback rectangulaire : on garde un comportement proche de l'ancien
            int murIndex = ((idxMur % 4) + 4) % 4; // modulo positif
            boolean estHorizontal = (murIndex == 0 || murIndex == 2);
        double coord = estHorizontal ? xPouces : yPouces;
        double limite = estHorizontal ? pieceLongueurPouces : pieceLargeurPouces;
        return clamp(coord, 0, limite - e.getLongueurMurale());
        }

        org.example.domain.models.piece.Mur mur = murs.get(idxMur);
        org.example.domain.models.piece.Point debut = mur.getDebut();
        org.example.domain.models.piece.Point fin   = mur.getFin();

        double ax = debut.getX();
        double ay = debut.getY();
        double bx = fin.getX();
        double by = fin.getY();

        double dx = bx - ax;
        double dy = by - ay;
        double longueurMur = Math.hypot(dx, dy);
        if (longueurMur < 1e-6) {
            return e.getOffset();
        }

        // Projection de la souris sur le segment du mur
        double vx = xPouces - ax;
        double vy = yPouces - ay;

        // longueur projetée le long du mur (en pouces, depuis le début du mur)
        double offsetBrut = (vx * dx + vy * dy) / longueurMur;

        // Limite max pour que l’élément reste entièrement sur le mur
        double maxOffset = Math.max(0.0, longueurMur - e.getLongueurMurale());

        return clamp(offsetBrut, 0.0, maxOffset);
    }

    /**
     * Trouve le mur le plus proche de la souris et calcule l'offset le long de ce mur
     * pour un élément chauffant donné.
     */
    private MurOffset trouverMurEtOffsetLePlusProche(double xPouces,
                                                     double yPouces,
                                                     IVueElementChauffant elem) {
        if (controleur == null || elem == null) return null;

        java.util.List<org.example.domain.models.piece.Mur> murs = controleur.listerMurs();
        if (murs == null || murs.isEmpty()) return null;

        MurOffset best = null;
        double bestDist = Double.MAX_VALUE;

        for (int i = 0; i < murs.size(); i++) {
            org.example.domain.models.piece.Mur mur = murs.get(i);
            org.example.domain.models.piece.Point debut = mur.getDebut();
            org.example.domain.models.piece.Point fin   = mur.getFin();

            double ax = debut.getX();
            double ay = debut.getY();
            double bx = fin.getX();
            double by = fin.getY();

            // distance point-segment en unités "pouces"
            double dist = distancePointSegment(xPouces, yPouces, ax, ay, bx, by);
            if (dist >= bestDist) {
                continue;
            }

            double dx = bx - ax;
            double dy = by - ay;
            double longueurMur = Math.hypot(dx, dy);
            if (longueurMur < 1e-6) {
                continue; // mur dégénéré
            }

            // projection de la souris sur la droite du mur, exprimée en "longueur depuis le début du mur"
            double vx = xPouces - ax;
            double vy = yPouces - ay;
            double offsetBrut = (vx * dx + vy * dy) / longueurMur;

            // on borne pour que l'élément reste entièrement sur le mur
            double maxOffset = Math.max(0.0, longueurMur - elem.getLongueurMurale());
            double offset = clamp(offsetBrut, 0.0, maxOffset);

            bestDist = dist;
            if (best == null) best = new MurOffset();
            best.indexMur = i;
            best.offset = offset;
        }

        return best;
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

    /**
     * Calcule un zoom pour que la pièce tienne dans le panel avec une marge,
     * puis recentre la pièce.
     */

    private void ajusterZoomPourAfficherPiece() {
        calculerEtAppliquerZoom(pieceLongueurPouces, pieceLargeurPouces);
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
     * Exporte l'état actuel du panel en PDF.
     * NOTE: Cette méthode nécessite la bibliothèque Apache PDFBox.
     * Pour l'instant, elle est désactivée car les dépendances ne sont pas disponibles.
     * Pour l'activer, ajoutez PDFBox au pom.xml et décommentez le code.
     */
    public void exportAsPdf(File file) throws IOException {
        // PDF export désactivé - nécessite Apache PDFBox
        // Pour activer, ajoutez cette dépendance au pom.xml:
        // <dependency>
        //     <groupId>org.apache.pdfbox</groupId>
        //     <artifactId>pdfbox</artifactId>
        //     <version>2.0.27</version>
        // </dependency>
        throw new UnsupportedOperationException("PDF export requires Apache PDFBox library. Please use PNG export instead.");

        /* Code PDF (désactivé):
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
        */
    }













    // Mode actuel de l'éditeur : "Édition" ou "Visualisation"
    private String mode = "Édition";

    /** Change le mode courant (affiché en overlay). */
    public void setMode(String mode) {
        this.mode = mode;
        repaint();
    }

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

    private void dessinerAireMembrane(Graphics2D g2) {
        if (controleur == null) return;

        Piece piece = controleur.getPieceReelle(); // ⚠️ PAS IVuePiece
        if (piece == null) return;

        List<org.example.domain.models.piece.Point> sommets = piece.getSommets();
        if (sommets == null || sommets.size() < 3) return;

        Polygon poly = new Polygon();
        for (org.example.domain.models.piece.Point pt : sommets) {
            int sx = worldToScreenX(pt.getX());
            int sy = worldToScreenY(pt.getY());
            poly.addPoint(sx, sy);
        }

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1) Fond membrane
        g2.setColor(new Color(255, 165, 0, 40));
        g2.fillPolygon(poly);

        // 2) Contour
        Stroke old = g2.getStroke();
        g2.setStroke(new BasicStroke(3f));
        g2.setColor(new Color(255, 140, 0, 200));
        g2.drawPolygon(poly);
        g2.setStroke(old);
    }

    private Polygon buildPiecePolygonScreen() {
        // Ici il faut la "vraie pièce" du modèle (pas IVuePiece rectangulaire)
        org.example.domain.models.piece.Piece piece = controleur.getPieceReelle(); // adapte au nom chez toi
        if (piece == null) return null;

        java.util.List<org.example.domain.models.piece.Point> sommets = piece.getSommets();
        if (sommets == null || sommets.size() < 3) return null;

        Polygon poly = new Polygon();
        for (org.example.domain.models.piece.Point pt : sommets) {
            int sx = worldToScreenX(pt.getX());
            int sy = worldToScreenY(pt.getY());
            poly.addPoint(sx, sy);
        }
        return poly;
    }


    /** Dessine les intersections de la membrane comme des points visibles. */
    private void drawThermostat(Graphics2D g2) {
        if (controleur == null || !controleur.aUnThermostat()) return;

        org.example.domain.models.piece.Thermostat thermo = controleur.getThermostat();
        if (thermo == null) return;

        org.example.domain.models.piece.Point pos = thermo.getPosition();
        org.example.domain.models.piece.Mur mur = thermo.getMurAssocie();
        if (mur == null) return;

        // dimensions (en pouces)
        double wPouces = thermo.getLargeurPouces();     // le long du mur
        double hPouces = thermo.getProfondeurPouces();  // vers l'intérieur

        // vecteur tangent unitaire au mur
        org.example.domain.models.piece.Point a = mur.getDebut();
        org.example.domain.models.piece.Point b = mur.getFin();
        double tx = b.getX() - a.getX();
        double ty = b.getY() - a.getY();
        double tlen = Math.hypot(tx, ty);
        if (tlen < 1e-9) return;
        tx /= tlen; ty /= tlen;

        // normales candidates (perpendiculaires)
        double nx1 = -ty, ny1 = tx;
        double nx2 =  ty, ny2 = -tx;

        // choisir la normale qui pointe vers l’intérieur
        org.example.domain.models.piece.Point centre = controleur.getCentrePiecePouces();
        double toCx = centre.getX() - pos.getX();
        double toCy = centre.getY() - pos.getY();

        double dot = toCx * nx1 + toCy * ny1;
        double nx = (dot >= 0) ? nx1 : nx2;
        double ny = (dot >= 0) ? ny1 : ny2;

        // Le thermostat doit être collé au mur mais placé vers l'intérieur :
        // On place son "dos" sur le mur et le rectangle part vers l'intérieur.
        // Coin haut-gauche en coordonnées monde:
        // centre du rectangle = pos + normale*(h/2)
        double cx = pos.getX() + nx * (hPouces / 2.0);
        double cy = pos.getY() + ny * (hPouces / 2.0);

        // 4 coins du rectangle orienté
        // demi-largeur le long du mur, demi-profondeur vers l'intérieur
        double hw = wPouces / 2.0;
        double hh = hPouces / 2.0;

        // coin1 = centre - tangent*hw - normal*hh
        double x1 = cx - tx * hw - nx * hh;
        double y1 = cy - ty * hw - ny * hh;

        // coin2 = centre + tangent*hw - normal*hh
        double x2 = cx + tx * hw - nx * hh;
        double y2 = cy + ty * hw - ny * hh;

        // coin3 = centre + tangent*hw + normal*hh
        double x3 = cx + tx * hw + nx * hh;
        double y3 = cy + ty * hw + ny * hh;

        // coin4 = centre - tangent*hw + normal*hh
        double x4 = cx - tx * hw + nx * hh;
        double y4 = cy - ty * hw + ny * hh;

        int sx1 = worldToScreenX(x1), sy1 = worldToScreenY(y1);
        int sx2 = worldToScreenX(x2), sy2 = worldToScreenY(y2);
        int sx3 = worldToScreenX(x3), sy3 = worldToScreenY(y3);
        int sx4 = worldToScreenX(x4), sy4 = worldToScreenY(y4);

        java.awt.Polygon poly = new java.awt.Polygon(
                new int[]{sx1, sx2, sx3, sx4},
                new int[]{sy1, sy2, sy3, sy4},
                4
        );

        // style
        java.awt.Color fill = new java.awt.Color(220, 60, 60);
        java.awt.Color border = java.awt.Color.BLACK;

        g2.setColor(fill);
        g2.fillPolygon(poly);
        g2.setColor(border);
        g2.setStroke(new java.awt.BasicStroke(2f));
        g2.drawPolygon(poly);
    }


    private void dessinerIntersectionsMembrane(Graphics2D g2) {
        if (controleur == null) return;
        Grille grille = controleur.getGrille();
        if (grille == null) return;

        Polygon poly = buildPiecePolygonScreen();
        if (poly != null) {
            Shape old = g2.getClip();
            g2.setClip(poly);

            g2.setColor(new Color(255, 120, 0));
            int r = 3;

            for (NoeudGrille n : grille.getNoeuds()) {
                double x = n.getXPouces();
                double y = n.getYPouces();
                if (estSousUnMeuble(x, y)) continue;

                int sx = worldToScreenX(x);
                int sy = worldToScreenY(y);
                g2.fillOval(sx - r/2, sy - r/2, r, r);
            }

            g2.setClip(old);
        }
    }


}
