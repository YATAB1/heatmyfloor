# Analyse des Services - État Actuel

## ✅ Services Utilisés et Fonctionnels

### 1. **SelectionService** ✅
- **État**: Utilisé partout (App.java, EditorPanel.java, SidePropertiesPanel.java)
- **Fonction**: Gère la sélection courante avec système de listeners
- **Action**: Aucune - fonctionne correctement

### 2. **GestionnaireAnnulation** ✅
- **État**: Utilisé dans App.java, EditorPanel.java, SidePropertiesPanel.java
- **Fonction**: Gère undo/redo avec pile de commandes
- **Action**: Aucune - fonctionne correctement

### 3. **CommandeAjouterMeuble** ✅
- **État**: Utilisé dans EditorPanel.java (ligne 731)
- **Fonction**: Commande undo/redo pour ajout de meuble
- **Action**: Aucune - fonctionne correctement

### 4. **CommandeDeplacerMeuble** ✅
- **État**: Utilisé dans EditorPanel.java (ligne 376) et SidePropertiesPanel.java (ligne 689)
- **Fonction**: Commande undo/redo pour déplacement de meuble
- **Action**: Aucune - fonctionne correctement

### 5. **CommandeSupprimerMeuble** ✅
- **État**: Utilisé dans EditorPanel.java (ligne 313)
- **Fonction**: Commande undo/redo pour suppression de meuble
- **Action**: Aucune - fonctionne correctement

### 6. **CommandeRedimmensionnerMeuble** ✅
- **État**: Utilisé dans SidePropertiesPanel.java (ligne 698)
- **Fonction**: Commande undo/redo pour redimensionnement de meuble
- **Problème**: Dans ToolPanel.java ligne 477, `redimensionnerMeuble()` est appelé SANS créer de commande undo/redo
- **Action**: Ajouter l'enregistrement de la commande dans ToolPanel.appliquerMeuble()

### 7. **ServicePersistance** ⚠️
- **État**: Utilisé dans App.java pour sauvegarder/charger
- **Fonction**: Sérialisation JSON des projets
- **Sauvegarde:**
  - ✅ Pièce (rectangulaire et irrégulière avec sommets)
  - ✅ Meubles (avec drains)
  - ✅ Éléments chauffants
  - ❌ **Fil:** NON sauvegardé - `ProjetData` ne contient pas de champ pour le fil
- **Action**: Ajouter la sauvegarde/chargement du fil si nécessaire

### 8. **OptionsApplication** ✅
- **État**: Utilisé dans ConfigurationPanel.java et EditorPanel.java
- **Fonction**: Gère les unités (pouces, pieds, cm)
- **Status**: ✅ **CORRIGÉ** - `EditorPanel.updateCoordLabel()` (ligne 1352-1360) utilise maintenant `OptionsApplication` pour afficher dans l'unité sélectionnée
- **Note**: Le format impérial avec fractions (X' Y'' Z/W) n'est pas encore implémenté, mais l'unité est respectée

---

## ❌ Services Vides ou Non Utilisés

### 1. **RouteParams** ❌
- **État**: Classe vide, jamais utilisée
- **Action**: **À SUPPRIMER**

### 2. **SelectionCourante** (dans services) ⚠️
- **État**: Classe vide dans `org.example.domain.services`
- **Note**: Il existe une autre classe `SelectionCourante` dans `org.example.domain.models.projet` qui implémente `IVueSelection` et qui référence celle-ci
- **Problème**: Confusion entre deux classes avec le même nom
- **Action**: Vérifier si la classe dans services est vraiment nécessaire ou si c'est une duplication

### 3. **ConvertisseurCoordonnees** ❌
- **État**: Service complet mais JAMAIS utilisé dans le code
- **Fonction**: Convertit entre coordonnées monde (pouces) et écran (pixels)
- **Note**: EditorPanel fait ces conversions manuellement (screenToWorldX, screenToWorldY, pixelsParPouce)
- **Action**: 
  - Option 1: **SUPPRIMER** si on garde les conversions manuelles (prioriser ce qui fonctionne)
  - Option 2: Utiliser ce service pour centraliser les conversions (mais nécessite refactoring)

---

## 📋 Recommandations par Priorité

### Priorité 1 - Corrections Importantes (ne casse rien)
1. ✅ **EditorPanel.updateCoordLabel()**: Utiliser OptionsApplication pour afficher dans l'unité sélectionnée - **CORRIGÉ**
2. ⚠️ **ToolPanel.appliquerMeuble()**: Ajouter CommandeRedimmensionnerMeuble pour undo/redo - **NOTE**: La méthode a `idx = -1` donc non fonctionnelle actuellement, correction reportée
3. ⚠️ **Format impérial des coordonnées**: Implémenter le format X' Y'' Z/W (pieds et pouces avec fraction) dans `updateCoordLabel()`

### Priorité 2 - Nettoyage (suppression de code mort)
1. ✅ **RouteParams**: Supprimé (classe vide, non utilisée) - **SUPPRIMÉ**
2. ⚠️ **SelectionCourante** (services): Classe vide mais référencée dans IVueSelection - **LAISSÉ** (pour éviter de casser l'interface)

### Priorité 3 - Refactoring (optionnel, peut attendre)
1. **ConvertisseurCoordonnees**: Décider si on l'utilise ou on le supprime

---

## 🔍 Détails des Problèmes Identifiés

### Problème 1: ToolPanel.appliquerMeuble() manque undo/redo
**Fichier**: `src/main/java/org/example/ToolPanel.java` ligne 477
```java
c.redimensionnerMeuble(idx, L, H);  // Pas de commande undo/redo
```
**Solution**: Ajouter CommandeRedimmensionnerMeuble comme dans SidePropertiesPanel

### Problème 2: Format impérial des coordonnées (résolu partiellement)
**Fichier**: `src/main/java/org/example/EditorPanel.java` ligne 1346-1360
- ✅ **CORRIGÉ:** Utilise maintenant `OptionsApplication` pour respecter l'unité sélectionnée
- ⚠️ **MANQUE:** Format impérial avec fractions (X' Y'' Z/W) non implémenté
- Format actuel: `"x = %.1f %s,  y = %.1f %s"` où %s est le symbole (", ft, cm)
- **Solution**: Utiliser `ConvertisseurImperial.inchesToFeet()` et `inchesRemainder()` pour formater en X' Y'' Z/W

