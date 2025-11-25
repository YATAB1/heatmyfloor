package org.example.domain.services;

import java.util.ArrayList;
import java.util.List;

public class SelectionService {

    private Object selectionCourante;
    private final List<SelectionListener> listeners = new ArrayList<>();

    // index générique dans le modèle (meuble, drain, etc.)
    private int indexDansModele = -1;

    public void addListener(SelectionListener listener) {
        listeners.add(listener);
    }

    public void removeListener(SelectionListener listener) {
        listeners.remove(listener);
    }

    public Object getSelectionCourante() {
        return selectionCourante;
    }

    /** Sélection sans index (pièce, clic sur vide, etc.) */
    public void setSelectionCourante(Object nouvelleSelection) {
        this.selectionCourante = nouvelleSelection;
        this.indexDansModele = -1;   // important !
        notifierListeners();
    }

    /** Sélection avec index (meuble, drain, etc.) */
    public void setSelectionAvecIndex(Object nouvelleSelection, int index) {
        this.selectionCourante = nouvelleSelection;
        this.indexDansModele = index;
        notifierListeners();
    }

    public int getIndexDansModele() {
        return indexDansModele;
    }

    public void clearSelection() {
        setSelectionCourante(null);
    }

    private void notifierListeners() {
        for (SelectionListener l : listeners) {
            l.onSelectionChanged(selectionCourante);
        }
    }
}


//package org.example.domain.services;
//
//import org.example.domain.vue.IVueMeuble;
//
//import java.util.ArrayList;
//import java.util.List;
//
//public class SelectionService {
//
//    private Object selectionCourante;
//    private final List<SelectionListener> listeners = new ArrayList<>();
//
//    private int indexDansModele = -1;
//
//    public void addListener(SelectionListener listener) {
//        listeners.add(listener);
//    }
//
//    public void removeListener(SelectionListener listener) {
//        listeners.remove(listener);
//    }
//
//    public Object getSelectionCourante() {
//        return selectionCourante;
//    }
//
//    public void setSelectionCourante(Object nouvelleSelection) {
//        this.selectionCourante = nouvelleSelection;
//        notifierListeners();
//    }
//
//    // sélection avec index (meuble, drain, etc.)
//    public void setSelectionAvecIndex(Object nouvelleSelection, int index) {
//        this.selectionCourante = nouvelleSelection;
//        this.indexDansModele = index;
//        notifierListeners();
//    }
//
//    public int getIndexDansModele() {
//        return indexDansModele;
//    }
//
//    public void clearSelection() {
//        setSelectionCourante(null);
//    }
//
//    private void notifierListeners() {
//        for (SelectionListener listener : listeners) {
//            listener.onSelectionChanged(selectionCourante);
//        }
//    }
//
//}


