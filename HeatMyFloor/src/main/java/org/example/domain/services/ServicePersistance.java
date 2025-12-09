package org.example.domain.services;

import org.example.domain.models.meubles.*;
import org.example.domain.models.piece.*;
import org.example.domain.models.projet.Projet;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Service de persistance pour sauvegarder et charger des projets.
 * Utilise une sérialisation JSON manuelle (sans dépendances externes).
 */
public class ServicePersistance {

    /**
     * Sauvegarde un projet dans un fichier JSON.
     * @param projet le projet à sauvegarder
     * @param fichier le fichier de destination
     * @throws IOException en cas d'erreur d'écriture
     */
    public static void sauvegarder(Projet projet, File fichier) throws IOException {
        ProjetData data = convertirVersData(projet);
        String json = serialiserJSON(data);
        
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(fichier), StandardCharsets.UTF_8))) {
            writer.write(json);
        }
    }

    /**
     * Charge un projet depuis un fichier JSON.
     * @param fichier le fichier source
     * @return le projet chargé
     * @throws IOException en cas d'erreur de lecture
     * @throws IllegalArgumentException si le format du fichier est invalide
     */
    public static Projet charger(File fichier) throws IOException {
        StringBuilder json = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(fichier), StandardCharsets.UTF_8))) {
            String ligne;
            while ((ligne = reader.readLine()) != null) {
                json.append(ligne).append("\n");
            }
        }
        
        ProjetData data = deserialiserJSON(json.toString());
        return convertirDepuisData(data);
    }

    // ========== Classe interne pour la sérialisation ==========
    
    private static class ProjetData {
        PieceData piece;
        List<MeubleData> meubles = new ArrayList<>();
        List<ElementChauffantData> elementsChauffants = new ArrayList<>();
    }

    private static class PieceData {
        String forme;
        double longueur;
        double largeur;
        List<PointData> sommets = new ArrayList<>();
    }

    private static class PointData {
        double x;
        double y;
    }

    private static class MeubleData {
        String type;
        double x;
        double y;
        double largeur;
        double longueur;
        String direction;
        List<DrainData> drains = new ArrayList<>();
    }

    private static class DrainData {
        double x;
        double y;
    }

    private static class ElementChauffantData {
        int indexMur;
        double offset;
        double longueurMurale;
        double profondeur;
    }

    // ========== Conversion Projet <-> Data ==========

    private static ProjetData convertirVersData(Projet projet) {
        ProjetData data = new ProjetData();
        
        Piece piece = projet.getPiece();
        if (piece != null) {
            data.piece = convertirPieceVersData(piece);
        }
        
        List<Meuble> meubles = projet.getMeubles();
        for (Meuble meuble : meubles) {
            data.meubles.add(convertirMeubleVersData(meuble));
        }
        
        List<org.example.domain.models.chauffants.ElementChauffantMur> elements = projet.getElementsChauffants();
        for (org.example.domain.models.chauffants.ElementChauffantMur element : elements) {
            data.elementsChauffants.add(convertirElementChauffantVersData(element));
        }
        
        return data;
    }

    private static PieceData convertirPieceVersData(Piece piece) {
        PieceData data = new PieceData();
        data.forme = piece.getForme().name();
        
        List<Point> sommets = piece.getSommets();
        for (Point point : sommets) {
            PointData pointData = new PointData();
            pointData.x = point.getX();
            pointData.y = point.getY();
            data.sommets.add(pointData);
        }
        
        // Pour les pièces rectangulaires, on stocke aussi les dimensions
        if (piece.getForme() == FormePiece.RECTANGULAIRE) {
            data.longueur = piece.getLongueur();
            data.largeur = piece.getLargeur();
        }
        
        return data;
    }

    private static MeubleData convertirMeubleVersData(Meuble meuble) {
        MeubleData data = new MeubleData();
        data.type = meuble.getType();
        data.x = meuble.getX();
        data.y = meuble.getY();
        data.largeur = meuble.getLargeur();
        data.longueur = meuble.getLongueur();
        data.direction = meuble.getDirection().name();
        
        if (meuble.aDesDrains()) {
            List<Drain> drains = meuble.getDrains();
            for (Drain drain : drains) {
                DrainData drainData = new DrainData();
                drainData.x = drain.getX();
                drainData.y = drain.getY();
                data.drains.add(drainData);
            }
        }
        
        return data;
    }

    private static ElementChauffantData convertirElementChauffantVersData(org.example.domain.models.chauffants.ElementChauffantMur element) {
        ElementChauffantData data = new ElementChauffantData();
        data.indexMur = element.getIndexMur();
        data.offset = element.getOffset();
        data.longueurMurale = element.getLongueurMurale();
        data.profondeur = element.getProfondeur();
        return data;
    }

    private static Projet convertirDepuisData(ProjetData data) {
        Projet projet = new Projet();
        
        if (data.piece != null) {
            Piece piece = convertirPieceDepuisData(data.piece);
            projet.setPiece(piece);
        }
        
        for (MeubleData meubleData : data.meubles) {
            Meuble meuble = convertirMeubleDepuisData(meubleData);
            projet.addMeuble(meuble);
        }
        
        // Charger les éléments chauffants après la pièce (car ils ont besoin de la pièce pour être créés)
        Piece pieceChargee = projet.getPiece();
        if (pieceChargee != null) {
            for (ElementChauffantData elementData : data.elementsChauffants) {
                org.example.domain.models.chauffants.ElementChauffantMur element = convertirElementChauffantDepuisData(elementData, pieceChargee);
                projet.addElementChauffant(element);
            }
        }
        
        return projet;
    }

    private static Piece convertirPieceDepuisData(PieceData data) {
        // Vérifier si c'est une pièce irrégulière (a des sommets et forme IRREGULIERE)
        if (data.forme != null && data.forme.equals("IRREGULIERE") && 
            data.sommets != null && !data.sommets.isEmpty()) {
            // Pièce irrégulière
            List<Point> sommets = new ArrayList<>();
            for (PointData pointData : data.sommets) {
                sommets.add(new Point(pointData.x, pointData.y));
            }
            // Vérifier qu'on a au moins 3 sommets pour créer une pièce valide
            if (sommets.size() >= 3) {
                return new Piece(sommets);
            }
        }
        // Pièce rectangulaire (par défaut ou si les données irrégulières sont invalides)
        double longueur = data.longueur > 0 ? data.longueur : 144.0;
        double largeur = data.largeur > 0 ? data.largeur : 96.0;
        return new Piece(longueur, largeur);
    }

    private static Meuble convertirMeubleDepuisData(MeubleData data) {
        Direction direction = Direction.valueOf(data.direction);
        Meuble meuble = creerMeubleParType(data.type, data.x, data.y, data.largeur, data.longueur, direction);
        
        // Ajouter les drains si c'est un meuble avec drains
        if (meuble instanceof MeubleAvecDrain && data.drains != null && !data.drains.isEmpty()) {
            MeubleAvecDrain meubleAvecDrain = (MeubleAvecDrain) meuble;
            for (DrainData drainData : data.drains) {
                meubleAvecDrain.ajouterDrain(new Drain(drainData.x, drainData.y));
            }
        }
        
        return meuble;
    }

    private static Meuble creerMeubleParType(String type, double x, double y, 
                                             double largeur, double longueur, Direction direction) {
        org.example.domain.models.meubles.TypeMeuble typeEnum = 
            org.example.domain.models.meubles.TypeMeuble.fromString(type);
        if (typeEnum == null) {
            throw new IllegalArgumentException("Type de meuble inconnu: " + type);
        }
        
        switch (typeEnum) {
            case Armoire:
                return new Armoire(x, y, largeur, longueur, direction);
            case Placard:
                return new Placard(x, y, largeur, longueur, direction);
            case Douche:
                return new Douche(x, y, largeur, longueur, direction);
            case Toilette:
                return new Toilette(x, y, largeur, longueur, direction);
            case Bain:
                return new Bain(x, y, largeur, longueur, direction);
            case Vanite:
                return new Vanite(x, y, largeur, longueur, direction);
            default:
                throw new IllegalArgumentException("Type de meuble inconnu: " + type);
        }
    }

    private static org.example.domain.models.chauffants.ElementChauffantMur convertirElementChauffantDepuisData(
            ElementChauffantData data, Piece piece) {
        return new org.example.domain.models.chauffants.ElementChauffantMur(
            data.indexMur,
            data.offset,
            data.longueurMurale,
            data.profondeur,
            piece
        );
    }

    // ========== Sérialisation JSON manuelle ==========

    private static String serialiserJSON(ProjetData dto) {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        
        // Pièce
        json.append("  \"piece\": ");
        if (dto.piece != null) {
            json.append(serialiserPiece(dto.piece));
        } else {
            json.append("null");
        }
        json.append(",\n");
        
        // Meubles
        json.append("  \"meubles\": [\n");
        for (int i = 0; i < dto.meubles.size(); i++) {
            json.append("    ");
            json.append(serialiserMeuble(dto.meubles.get(i)));
            if (i < dto.meubles.size() - 1) {
                json.append(",");
            }
            json.append("\n");
        }
        json.append("  ],\n");
        
        // Éléments chauffants
        json.append("  \"elementsChauffants\": [\n");
        for (int i = 0; i < dto.elementsChauffants.size(); i++) {
            json.append("    ");
            json.append(serialiserElementChauffant(dto.elementsChauffants.get(i)));
            if (i < dto.elementsChauffants.size() - 1) {
                json.append(",");
            }
            json.append("\n");
        }
        json.append("  ]\n");
        
        json.append("}");
        return json.toString();
    }

    private static String serialiserPiece(PieceData piece) {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("      \"forme\": \"").append(escapeJSON(piece.forme)).append("\",\n");
        json.append("      \"longueur\": ").append(piece.longueur).append(",\n");
        json.append("      \"largeur\": ").append(piece.largeur).append(",\n");
        json.append("      \"sommets\": [\n");
        for (int i = 0; i < piece.sommets.size(); i++) {
            PointData p = piece.sommets.get(i);
            json.append("        {\"x\": ").append(p.x).append(", \"y\": ").append(p.y).append("}");
            if (i < piece.sommets.size() - 1) json.append(",");
            json.append("\n");
        }
        json.append("      ]\n");
        json.append("    }");
        return json.toString();
    }

    private static String serialiserMeuble(MeubleData meuble) {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("      \"type\": \"").append(escapeJSON(meuble.type)).append("\",\n");
        json.append("      \"x\": ").append(meuble.x).append(",\n");
        json.append("      \"y\": ").append(meuble.y).append(",\n");
        json.append("      \"largeur\": ").append(meuble.largeur).append(",\n");
        json.append("      \"longueur\": ").append(meuble.longueur).append(",\n");
        json.append("      \"direction\": \"").append(escapeJSON(meuble.direction)).append("\",\n");
        json.append("      \"drains\": [\n");
        for (int i = 0; i < meuble.drains.size(); i++) {
            DrainData d = meuble.drains.get(i);
            json.append("        {\"x\": ").append(d.x).append(", \"y\": ").append(d.y).append("}");
            if (i < meuble.drains.size() - 1) json.append(",");
            json.append("\n");
        }
        json.append("      ]\n");
        json.append("    }");
        return json.toString();
    }

    private static String serialiserElementChauffant(ElementChauffantData element) {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("      \"indexMur\": ").append(element.indexMur).append(",\n");
        json.append("      \"offset\": ").append(element.offset).append(",\n");
        json.append("      \"longueurMurale\": ").append(element.longueurMurale).append(",\n");
        json.append("      \"profondeur\": ").append(element.profondeur).append("\n");
        json.append("    }");
        return json.toString();
    }

    private static String escapeJSON(String str) {
        if (str == null) return "null";
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }

    // ========== Désérialisation JSON manuelle ==========

    private static ProjetData deserialiserJSON(String json) throws IOException {
        ProjetData dto = new ProjetData();
        
        // Parser JSON simple (basique mais fonctionnel)
        json = json.trim();
        if (!json.startsWith("{") || !json.endsWith("}")) {
            throw new IOException("Format JSON invalide");
        }
        
        // Extraire la pièce
        int pieceStart = json.indexOf("\"piece\":");
        if (pieceStart >= 0) {
            int pieceValueStart = json.indexOf("{", pieceStart);
            if (pieceValueStart >= 0 && json.substring(pieceStart + 8, pieceValueStart).trim().equals("")) {
                int pieceEnd = trouverFinObjet(json, pieceValueStart);
                String pieceJson = json.substring(pieceValueStart, pieceEnd + 1);
                dto.piece = deserialiserPiece(pieceJson);
            }
        }
        
        // Extraire les meubles
        int meublesStart = json.indexOf("\"meubles\":");
        if (meublesStart >= 0) {
            int arrayStart = json.indexOf("[", meublesStart);
            if (arrayStart >= 0) {
                int arrayEnd = trouverFinTableau(json, arrayStart);
                String arrayJson = json.substring(arrayStart + 1, arrayEnd);
                dto.meubles = deserialiserMeubles(arrayJson);
            }
        }
        
        // Extraire les éléments chauffants
        int elementsStart = json.indexOf("\"elementsChauffants\":");
        if (elementsStart >= 0) {
            int arrayStart = json.indexOf("[", elementsStart);
            if (arrayStart >= 0) {
                int arrayEnd = trouverFinTableau(json, arrayStart);
                String arrayJson = json.substring(arrayStart + 1, arrayEnd);
                dto.elementsChauffants = deserialiserElementsChauffants(arrayJson);
            }
        }
        
        return dto;
    }

    private static PieceData deserialiserPiece(String json) throws IOException {
        PieceData dto = new PieceData();
        
        // Extraire forme
        dto.forme = extraireValeurString(json, "forme");
        
        // Extraire dimensions
        dto.longueur = extraireValeurDouble(json, "longueur");
        dto.largeur = extraireValeurDouble(json, "largeur");
        
        // Extraire sommets
        int sommetsStart = json.indexOf("\"sommets\":");
        if (sommetsStart >= 0) {
            int arrayStart = json.indexOf("[", sommetsStart);
            if (arrayStart >= 0) {
                int arrayEnd = trouverFinTableau(json, arrayStart);
                String arrayJson = json.substring(arrayStart + 1, arrayEnd);
                dto.sommets = deserialiserPoints(arrayJson);
            }
        }
        
        return dto;
    }

    private static List<MeubleData> deserialiserMeubles(String json) throws IOException {
        List<MeubleData> meubles = new ArrayList<>();
        
        int pos = 0;
        while (pos < json.length()) {
            int objStart = json.indexOf("{", pos);
            if (objStart < 0) break;
            
            int objEnd = trouverFinObjet(json, objStart);
            String objJson = json.substring(objStart, objEnd + 1);
            meubles.add(deserialiserMeuble(objJson));
            
            pos = objEnd + 1;
        }
        
        return meubles;
    }

    private static MeubleData deserialiserMeuble(String json) throws IOException {
        MeubleData dto = new MeubleData();
        
        dto.type = extraireValeurString(json, "type");
        dto.x = extraireValeurDouble(json, "x");
        dto.y = extraireValeurDouble(json, "y");
        dto.largeur = extraireValeurDouble(json, "largeur");
        dto.longueur = extraireValeurDouble(json, "longueur");
        dto.direction = extraireValeurString(json, "direction");
        
        // Extraire drains
        int drainsStart = json.indexOf("\"drains\":");
        if (drainsStart >= 0) {
            int arrayStart = json.indexOf("[", drainsStart);
            if (arrayStart >= 0) {
                int arrayEnd = trouverFinTableau(json, arrayStart);
                String arrayJson = json.substring(arrayStart + 1, arrayEnd);
                dto.drains = deserialiserDrains(arrayJson);
            }
        }
        
        return dto;
    }

    private static List<DrainData> deserialiserDrains(String json) throws IOException {
        List<DrainData> drains = new ArrayList<>();
        
        int pos = 0;
        while (pos < json.length()) {
            int objStart = json.indexOf("{", pos);
            if (objStart < 0) break;
            
            int objEnd = trouverFinObjet(json, objStart);
            String objJson = json.substring(objStart, objEnd + 1);
            
            double x = extraireValeurDouble(objJson, "x");
            double y = extraireValeurDouble(objJson, "y");
            DrainData drain = new DrainData();
            drain.x = x;
            drain.y = y;
            drains.add(drain);
            
            pos = objEnd + 1;
        }
        
        return drains;
    }

    private static List<PointData> deserialiserPoints(String json) throws IOException {
        List<PointData> points = new ArrayList<>();
        
        int pos = 0;
        while (pos < json.length()) {
            int objStart = json.indexOf("{", pos);
            if (objStart < 0) break;
            
            int objEnd = trouverFinObjet(json, objStart);
            String objJson = json.substring(objStart, objEnd + 1);
            
            double x = extraireValeurDouble(objJson, "x");
            double y = extraireValeurDouble(objJson, "y");
            PointData point = new PointData();
            point.x = x;
            point.y = y;
            points.add(point);
            
            pos = objEnd + 1;
        }
        
        return points;
    }

    private static List<ElementChauffantData> deserialiserElementsChauffants(String json) throws IOException {
        List<ElementChauffantData> elements = new ArrayList<>();
        
        int pos = 0;
        while (pos < json.length()) {
            int objStart = json.indexOf("{", pos);
            if (objStart < 0) break;
            
            int objEnd = trouverFinObjet(json, objStart);
            String objJson = json.substring(objStart, objEnd + 1);
            
            ElementChauffantData element = new ElementChauffantData();
            element.indexMur = (int) extraireValeurDouble(objJson, "indexMur");
            element.offset = extraireValeurDouble(objJson, "offset");
            element.longueurMurale = extraireValeurDouble(objJson, "longueurMurale");
            element.profondeur = extraireValeurDouble(objJson, "profondeur");
            elements.add(element);
            
            pos = objEnd + 1;
        }
        
        return elements;
    }

    private static String extraireValeurString(String json, String cle) {
        String pattern = "\"" + cle + "\"\\s*:\\s*\"([^\"]+)\"";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
        java.util.regex.Matcher m = p.matcher(json);
        if (m.find()) {
            return m.group(1).replace("\\\"", "\"").replace("\\\\", "\\");
        }
        return null;
    }

    private static double extraireValeurDouble(String json, String cle) {
        String pattern = "\"" + cle + "\"\\s*:\\s*([0-9]+\\.?[0-9]*)";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
        java.util.regex.Matcher m = p.matcher(json);
        if (m.find()) {
            try {
                return Double.parseDouble(m.group(1));
            } catch (NumberFormatException e) {
                return 0.0;
            }
        }
        return 0.0;
    }

    private static int trouverFinObjet(String json, int start) {
        int depth = 0;
        boolean inString = false;
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"' && (i == 0 || json.charAt(i - 1) != '\\')) {
                inString = !inString;
            } else if (!inString) {
                if (c == '{') depth++;
                else if (c == '}') {
                    depth--;
                    if (depth == 0) return i;
                }
            }
        }
        return json.length() - 1;
    }

    private static int trouverFinTableau(String json, int start) {
        int depth = 0;
        boolean inString = false;
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"' && (i == 0 || json.charAt(i - 1) != '\\')) {
                inString = !inString;
            } else if (!inString) {
                if (c == '[') depth++;
                else if (c == ']') {
                    depth--;
                    if (depth == 0) return i;
                }
            }
        }
        return json.length() - 1;
    }
}
