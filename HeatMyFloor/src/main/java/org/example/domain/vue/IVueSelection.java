package org.example.domain.vue;

import org.example.domain.services.SelectionCourante;

public interface IVueSelection {
    boolean hasSelection();
    int getIndex();
    void selectionChangee(SelectionCourante selection);

}
