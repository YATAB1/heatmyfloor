package org.example.domain.models.projet;

import org.example.domain.vue.IVueSelection;

public class SelectionCourante implements IVueSelection {
    private int index = -1;

    public void clear() { index = -1; }
    public void setIndex(int index) { this.index = index; }

    @Override public boolean hasSelection() { return index >= 0; }
    @Override public int getIndex() { return index; }

    @Override
    public void selectionChangee(org.example.domain.services.SelectionCourante selection) {

    }
}
