package org.example.domain.vue;

import org.example.domain.models.meubles.Drain;
import org.example.domain.models.meubles.Direction;
import java.util.List;

public interface IVueMeuble {
    double getX();
    double getY();
    double getLargeur();
    double getLongueur();
    Direction getDirection();
    String getType();
    boolean aDesDrains();
    List<Drain> getDrains();
}

