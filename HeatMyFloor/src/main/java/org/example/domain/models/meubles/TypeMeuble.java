package org.example.domain.models.meubles;

public enum TypeMeuble {
    Armoire,
    Placard,
    Douche,
    Toilette,
    Bain,
    Vanite;

    public static TypeMeuble fromString(String type) {
        if (type == null) {
            return null;
        }
        try {
            return valueOf(type);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean aDesDrains() {
        return this == Douche || this == Bain || this == Toilette || this == Vanite;
    }
}

