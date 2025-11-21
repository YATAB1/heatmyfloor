package org.example.domain.services;

import java.util.ArrayList;
import java.util.List;

public class SelectionService {

    private Object selectionCourante;
    private final List<SelectionListener> listeners = new ArrayList<>();

    public void addListener(SelectionListener listener) {
        listeners.add(listener);
    }

    public void removeListener(SelectionListener listener) {
        listeners.remove(listener);
    }

    public Object getSelectionCourante() {
        return selectionCourante;
    }

    public void setSelectionCourante(Object nouvelleSelection) {
        this.selectionCourante = nouvelleSelection;
        notifierListeners();
    }

    public void clearSelection() {
        setSelectionCourante(null);
    }

    private void notifierListeners() {
        for (SelectionListener listener : listeners) {
            listener.onSelectionChanged(selectionCourante);
        }
    }
}
