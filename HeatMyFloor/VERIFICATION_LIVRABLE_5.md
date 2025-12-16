# Rapport de Vérification - Livrable 5

## Scénario de démonstration - Vérification des fonctionnalités

Ce rapport vérifie que les fonctionnalités mentionnées dans le scénario du livrable 5 sont implémentées dans le code.

---

## ✅ Fonctionnalités IMPLÉMENTÉES

### 1. Ouverture de l'application (double-clic sur jar)
**Status:** ✅ **IMPLÉMENTÉ**
- `MANIFEST.MF` définit `Main-Class: org.example.App`
- `pom.xml` configure `maven-jar-plugin` et `maven-shade-plugin` pour créer un jar exécutable
- Point d'entrée: `App.main()`

### 2. Créer une pièce en forme d'hexagone (6 côtés)
**Status:** ✅ **IMPLÉMENTÉ**
- `IrregularRoomCreationHandler.java` - Gère la création interactive de pièces irrégulières
- `IrregularRoomDialog.java` - Dialog pour créer une pièce irrégulière
- `StartupWindow.java` - Interface pour créer des pièces irrégulières avec sommets
- `ControleurHeatMyFloor.definirPieceIrreguliere()` - Méthode pour définir une pièce irrégulière
- Support pour un nombre variable de sommets (minimum 3, donc hexagone possible)

### 3. Placer des éléments dans la pièce (meubles, éléments chauffants, drain)
**Status:** ✅ **IMPLÉMENTÉ**
- `ControleurHeatMyFloor.ajouterMeubleSansDrain()` - Ajout de meubles
- `ControleurHeatMyFloor.ajouterMeubleParType()` - Ajout par type
- `ControleurHeatMyFloor.ajouterElementChauffant()` - Ajout d'éléments chauffants
- Support pour différents types de meubles (Armoire, Placard, Douche, Toilette, Bain, Vanite)
- Les drains sont gérés via `MeubleAvecDrain`

### 4. Déplacer l'élément chauffant sur le mur avec la souris
**Status:** ✅ **IMPLÉMENTÉ**
- `EditorPanel.java` lignes 455-466 - Gestion du drag d'élément chauffant
- `ControleurHeatMyFloor.deplacerElementChauffant()` - Déplacement le long du mur
- La méthode `offsetDepuisSouris()` calcule l'offset depuis la position de la souris

### 5. Déplacer le drain de la vanité avec la souris
**Status:** ✅ **IMPLÉMENTÉ**
- `EditorPanel.java` lignes 433-440 - Gestion du drag de drain
- `ControleurHeatMyFloor.deplacerDrainMeuble()` - Déplacement du drain
- Support pour déplacer les drains sur le périmètre des meubles

### 6. Configurer la longueur du fil et la distance entre intersections
**Status:** ✅ **IMPLÉMENTÉ (partiellement)**
- `Membrane.java` - Gère la génération des intersections avec `pasIntersectionsPouces`
- `Grille.java` - Construit le graphe à partir de la membrane
- La membrane supporte la configuration du pas entre intersections
- **Note:** L'interface utilisateur pour configurer ces valeurs n'a pas été vérifiée dans les fichiers GUI

### 7. Générer la membrane
**Status:** ✅ **IMPLÉMENTÉ**
- `Membrane.genererNoeuds()` - Génère les nœuds de la grille
- `Grille.construire()` - Construit le graphe avec les connexions

### 8. Déplacer le placard au milieu de la pièce avec la souris
**Status:** ✅ **IMPLÉMENTÉ**
- `EditorPanel.java` lignes 441-452 - Gestion du drag de meuble
- `ControleurHeatMyFloor.deplacerMeuble()` - Déplacement avec contraintes
- Les meubles sont contraints à rester dans la pièce (même irrégulière)

### 9. Export de la pièce en format PNG
**Status:** ✅ **IMPLÉMENTÉ**
- `ExportManager.java` - Gestionnaire d'export PNG
- `App.handleExportPNG()` - Menu Fichier > Exporter en PNG
- `EditorPanel.exportAsPng()` - Méthode d'export

### 10. Undo/Redo
**Status:** ✅ **IMPLÉMENTÉ**
- `GestionnaireAnnulation.java` - Système complet undo/redo
- `CommandeDeplacerMeuble`, `CommandeRedimmensionnerMeuble`, `CommandeSupprimerMeuble` - Commandes undo/redo
- `App.handleUndo()`, `App.handleRedo()` - Raccourcis clavier
- Support pour un nombre illimité d'opérations (utilise des Deque)

### 11. Undo seulement au relâchement du clic (pas chaque pixel)
**Status:** ✅ **IMPLÉMENTÉ**
- `EditorPanel.java` lignes 356-391 - `mouseReleased()` enregistre la commande undo
- La commande est enregistrée seulement quand `mouseReleased` est appelé, pas pendant `mouseDragged`
- Vérification que la position a changé avant d'enregistrer (lignes 375-383)

### 12. Sauvegarder l'application
**Status:** ✅ **IMPLÉMENTÉ (partiellement)**
- `ServicePersistance.java` - Service de persistance JSON
- `App.handleSave()`, `App.handleSaveAs()` - Menu Fichier > Sauvegarder
- Sauvegarde en format `.hmf` ou `.json`
- ✅ Sauvegarde: pièce (rectangulaire et irrégulière), meubles, drains, éléments chauffants
- ❌ **Ne sauvegarde PAS:** le fil (pas de champ dans `ProjetData`)

### 13. Réouvrir le jar et ouvrir la pièce
**Status:** ✅ **IMPLÉMENTÉ (partiellement)**
- `ServicePersistance.charger()` - Charge un projet depuis un fichier
- `App.handleOpen()` - Menu Fichier > Ouvrir
- `ControleurHeatMyFloor.chargerProjet()` - Charge le projet dans le contrôleur
- ✅ La pièce est restaurée avec tous ses éléments (meubles, drains, éléments chauffants)
- ❌ **Le fil n'est PAS restauré** car il n'est pas sauvegardé

### 14. Voir exactement la même pièce après chargement
**Status:** ✅ **IMPLÉMENTÉ (partiellement)**
- `ServicePersistance` sérialise/désérialise:
  - ✅ La pièce (forme, sommets, dimensions) - **INCLUT les pièces irrégulières**
  - ✅ Tous les meubles (type, position, dimensions, direction, drains)
  - ✅ Les éléments chauffants (indexMur, offset, longueurMurale, profondeur)
  - ❌ **Le fil n'est PAS sauvegardé** - `ServicePersistance` ne contient pas de champ pour le fil
- Le chargement restaure l'état complet sauf le fil

---

## ⚠️ Fonctionnalités PARTIELLEMENT IMPLÉMENTÉES ou NON VÉRIFIABLES

### 15. Les intersections dans ou trop près des meubles sont identifiées comme invalides
**Status:** ⚠️ **PARTIELLEMENT IMPLÉMENTÉ**
- `project_details.md` mentionne que les intersections qui violent les contraintes sont éliminées automatiquement
- `Membrane.java` génère les nœuds mais ne filtre pas explicitement ceux trop près des meubles
- **Note:** La validation des intersections pourrait être dans un service de routage non vérifié

### 16. Générer le fil chauffant qui respecte toutes les contraintes
**Status:** ⚠️ **PARTIELLEMENT IMPLÉMENTÉ**
- `Fil.java` - Modèle de fil avec contraintes (max 10 pieds segments droits)
- `PathFinder.java` - Classe trouvée mais **VIDE** (pas d'implémentation)
- `Grille.java` - Graphe créé mais pas d'algorithme de routage visible
- `EditorPanel.java` - Permet de dessiner le fil manuellement en mode "draw" (ligne 303-324)
- **Note:** L'algorithme de génération automatique du chemin n'est pas visible dans le code
- **Note:** Le fil fonctionne uniquement avec les pièces rectangulaires (pas de support pour pièces irrégulières)

### 17. Ajuster la longueur du fil pour couvrir approximativement toute la pièce
**Status:** ⚠️ **NON VÉRIFIABLE**
- Pas de méthode trouvée pour ajuster automatiquement la longueur du fil
- Pas d'interface utilisateur visible pour cette fonctionnalité

### 18. Le chemin du fil devrait se recalculer automatiquement quand un meuble est déplacé
**Status:** ⚠️ **NON VÉRIFIABLE**
- `ControleurHeatMyFloor.deplacerMeuble()` déplace le meuble mais ne mentionne pas de recalcul du fil
- Pas de listener ou callback visible pour recalculer le fil après déplacement
- **Note:** Cette fonctionnalité pourrait être dans un service non vérifié

### 19. Modifier la distance entre les intersections
**Status:** ⚠️ **PARTIELLEMENT IMPLÉMENTÉ**
- `Membrane` supporte `pasIntersectionsPouces` mais pas d'interface utilisateur visible
- Pas de méthode trouvée pour modifier dynamiquement cette valeur

### 20. Redimensionner la pièce proportionnellement (2x en x, 1.5x en y)
**Status:** ⚠️ **NON IMPLÉMENTÉ**
- `project_details.md` mentionne le redimensionnement proportionnel
- `EditorPanel.setPieceDimensionsPouces()` existe mais ne gère que les pièces rectangulaires
- **TODO explicite** dans `EditorPanel.java` ligne 482-486: Gérer la modification des pièces irrégulières
- **TODO explicite** dans `Piece.java` ligne 74: Ajouter une méthode pour modifier les pièces irrégulières (modifier les sommets)
- **TODO explicite** dans `SidePropertiesPanel.java` ligne 869: Gérer la modification des pièces irrégulières
- Pas de méthode trouvée pour redimensionner une pièce irrégulière proportionnellement

### 21. Sélectionner une intersection près du thermostat
**Status:** ⚠️ **NON VÉRIFIABLE**
- Pas de code trouvé pour sélectionner des intersections de la grille
- Pas d'interface utilisateur visible pour cette fonctionnalité

### 22. Changer la direction du fil pour une nouvelle direction
**Status:** ⚠️ **NON VÉRIFIABLE**
- `project_details.md` mentionne cette fonctionnalité
- Pas de code trouvé pour modifier manuellement le chemin du fil
- Pas d'interface pour choisir parmi les directions disponibles

### 23. Le chemin est recalculé après changement de direction
**Status:** ⚠️ **NON VÉRIFIABLE**
- Dépend de la fonctionnalité précédente (changement de direction)
- Pas de code visible pour ce recalcul

### 24. Forcer des directions menant à un fil non valide et montrer le message d'erreur
**Status:** ⚠️ **NON VÉRIFIABLE**
- Pas de code trouvé pour forcer des directions
- Pas de système de messages d'erreur visible pour les fils invalides
- `project_details.md` mentionne qu'un message d'erreur doit être affiché dans une zone dédiée

### 25. Passer la souris au-dessus de différents points - coordonnées affichées en format X' Y'' Z/W
**Status:** ⚠️ **PARTIELLEMENT IMPLÉMENTÉ**
- `EditorPanel.updateCoordLabel()` - Affiche les coordonnées au survol (ligne 1346-1360)
- ✅ **Utilise `OptionsApplication`** pour respecter l'unité sélectionnée (pouces, pieds, cm)
- ❌ **MANQUE:** Le format demandé est `X' Y'' Z/W` (pieds et pouces avec fraction)
- Format actuel: `"x = %.1f %s,  y = %.1f %s"` où %s est le symbole de l'unité
- `ConvertisseurImperial.java` existe avec `inchesToFeet()` et `inchesRemainder()` mais n'est pas utilisé pour l'affichage des coordonnées en format impérial avec fractions

---

## 📊 Résumé

### Fonctionnalités complètement implémentées: **13/25** (52%)
- Note: La fonctionnalité #14 (chargement) est partiellement implémentée (manque le fil)

### Fonctionnalités partiellement implémentées: **7/25** (28%)
- #6, #14, #15, #16, #19, #25

### Fonctionnalités non vérifiables/manquantes: **5/25** (20%)
- #17, #18, #21, #22, #23, #24

---

## 🔍 Points d'attention pour la démonstration

1. **Génération du fil:** Le `PathFinder` est vide - vérifier si l'implémentation existe ailleurs ou si elle doit être complétée
2. **Recalcul automatique:** Vérifier si un listener/observer pattern est utilisé pour recalculer le fil après déplacement de meuble
3. **Interface de configuration:** Vérifier les panneaux de configuration (ConfigurationPanel, SidePropertiesPanel) pour les paramètres de fil
4. **Format des coordonnées:** Implémenter le format impérial X' Y'' Z/W dans `updateCoordLabel()` (actuellement utilise OptionsApplication mais pas le format avec fractions)
5. **Redimensionnement proportionnel:** Implémenter pour les pièces irrégulières (TODOs présents dans le code)
6. **Sélection d'intersections:** Vérifier si cette fonctionnalité est dans un panneau non vérifié
7. **Sauvegarde du fil:** Le fil n'est pas sauvegardé dans `ServicePersistance` - à ajouter si nécessaire

---

## 📝 Notes

- Ce rapport est basé sur une analyse statique du code
- Certaines fonctionnalités pourraient être implémentées dans des fichiers non vérifiés
- Les fonctionnalités liées au fil (routage, génération, validation) semblent être les moins complètes
- Les fonctionnalités de base (création, déplacement, sauvegarde) sont bien implémentées

## 📝 Notes de développement

### État actuel vérifié (2025)

1. **Gestion du fil avec pièce irrégulière:** ❌ **NON IMPLÉMENTÉ**
   - Le fil fonctionne uniquement avec les pièces rectangulaires
   - `PathFinder.java` est vide (pas d'algorithme de routage)

2. **Undo/Redo pour la forme de la pièce:** ❌ **NON IMPLÉMENTÉ**
   - La modification de la forme de la pièce (sommets) n'est pas contrôlée par undo/redo
   - Seuls les meubles, éléments chauffants et drains ont undo/redo

3. **Modification des points de la pièce pendant l'édition:** ⚠️ **PARTIELLEMENT IMPLÉMENTÉ**
   - `IrregularRoomCreationHandler` permet de créer/modifier une pièce irrégulière
   - Mode création séparé (pas d'édition directe dans le panneau principal)
   - **TODO:** Permettre la modification des sommets directement dans le panneau d'édition

4. **Sauvegarde:**
   - ✅ **Pièce irrégulière:** Sauvegardée (forme, sommets)
   - ✅ **Éléments chauffants:** Sauvegardés (indexMur, offset, longueurMurale, profondeur)
   - ❌ **Fil:** **NON sauvegardé** - `ServicePersistance` ne contient pas de champ pour le fil

5. **Redimensionnement proportionnel:** ❌ **NON IMPLÉMENTÉ**
   - Pas de méthode pour multiplier les dimensions de la pièce (ex: 2x en x, 1.5x en y)
   - Nécessite l'implémentation des TODOs mentionnés dans `EditorPanel.java`, `Piece.java` et `SidePropertiesPanel.java`