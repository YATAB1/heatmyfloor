# Tentatives de correction - Contrainte rectangle dans pièce irrégulière

## Problème initial

Le meuble sortait de la pièce quand le mur était concave ou convexe. Le meuble se positionnait juste à la longueur max ou largeur max du mur (bounding box), sans tenir compte de la forme réelle du polygone.

## Tentative 1: Recherche itérative vers le centre (ÉCHEC)

**Date:** 2025-12-13
**Approche:**

- Calculer le centre du polygone
- Se déplacer progressivement du point clampé vers le centre
- Recherche par spirale si la recherche linéaire échoue

**Problèmes identifiés:**

- Ne fonctionne pas du tout pour les pièces concaves
- Bug même pour les pièces convexes
- Le calcul du centre pour les polygones concaves est incorrect
- La recherche par spirale peut ne pas trouver de position valide
- Trop complexe et sujet aux erreurs

**Code retiré:** Méthode `chercherPositionValideProche()` avec recherche itérative

## Tentative 2: Vérification des bords pour les murs concaves (ÉCHEC - A FAIT BUGGER LES AUTRES DÉTECTIONS)

**Date:** 2025-12-13
**Problème identifié:**

- La vérification ne portait que sur les 4 coins du rectangle
- Sur un mur concave (sommet en "montagne"), les 4 coins peuvent être valides
- Mais un bord du rectangle peut traverser le mur concave et sortir du polygone
- Il n'y avait rien pour détecter que le mur (bord) du meuble traverse un mur concave

**Solution tentée:**

- Modification de `estPositionValide()` pour vérifier aussi les bords
- Vérification de nombreux points le long des bords (5 à 20 points)

**Problèmes:**

- A fait bugger les autres détections
- Validation trop stricte qui invalide des positions valides
- Ralentit le code

**Code retiré:** Modification de `estPositionValide()`

## Tentative 4: Empêcher le déplacement au lieu de corriger + Détection correcte des murs concaves (ABANDONNÉ)

**Date:** 2025-12-13
**Statut:** ❌ **ABANDONNÉ** - Ne sera pas évalué, pas de temps à perdre dessus

**Problèmes identifiés:**

1. **Ajustement de position incorrect**: La méthode `contraindreRectangle` modifiait toujours la position du meuble même quand la souris était à l'extérieur. Il faut EMPÊCHER le déplacement vers un endroit invalide, sans "geler" le meuble incorrectement.

2. **Détection des murs concaves incorrecte**: La méthode précédente ne détectait pas correctement quand un bord du rectangle traverse un mur concave.

**Solution tentée:**

1. **Empêcher le déplacement au lieu de corriger**:

   - Modification de `deplacerMeuble()` pour vérifier d'abord si la nouvelle position est valide
   - Si invalide, ne PAS changer la position du meuble (garder la position actuelle)
   - Si valide, déplacer normalement

2. **Détection correcte des murs concaves**:
   - Nouvelle méthode `estPositionValideAvecVerificationBords()` qui vérifie les coins + bords
   - Nouvelle méthode `rectangleTraverseMurConcave()` qui détecte les intersections avec les murs concaves
   - Détection des sommets convexes (murs concaves)

**Résultat:** Abandonné - retour au code original avec `contraindreRectangle()`

**Date:** 2025-12-13
**Problèmes identifiés:**

1. **Ajustement de position incorrect**: La méthode `contraindreRectangle` modifiait toujours la position du meuble même quand la souris était à l'extérieur. Il faut EMPÊCHER le déplacement vers un endroit invalide, sans "geler" le meuble incorrectement.

2. **Détection des murs concaves incorrecte**: La méthode précédente ne détectait pas correctement quand un bord du rectangle traverse un mur concave.

**Solution:**

1. **Empêcher le déplacement au lieu de corriger**:

   - Modification de `deplacerMeuble()` pour vérifier d'abord si la nouvelle position est valide
   - Si invalide, ne PAS changer la position du meuble (garder la position actuelle)
   - Si valide, déplacer normalement
   - Le meuble ne "gèle" plus incorrectement, il reste simplement à sa position actuelle

2. **Détection correcte des murs concaves**:
   - Nouvelle méthode `estPositionValideAvecVerificationBords()` qui vérifie:
     - Les 4 coins (comme avant)
     - Que les bords ne traversent pas un mur concave
   - Nouvelle méthode `rectangleTraverseMurConcave()` qui:
     - Vérifie si un bord du rectangle intersecte avec un segment du polygone
     - Détecte les sommets convexes (murs concaves) avec `estSommetConvexe()`
     - Un sommet est convexe si le point au milieu entre ses voisins est à l'extérieur du polygone
     - Vérifie que le point au milieu du bord intersecté est à l'extérieur

**Méthodes ajoutées:**

- `estPositionValideAvecVerificationBords()`: Vérifie coins + bords pour murs concaves
- `rectangleTraverseMurConcave()`: Détecte si un bord traverse un mur concave
- `segmentsIntersectent()`: Vérifie si deux segments s'intersectent
- `orientation()`: Calcule l'orientation de trois points
- `estSurSegment()`: Vérifie si un point est sur un segment
- `estSommetConvexe()`: Détecte si un sommet est convexe (mur concave)

**Avantages:**

- Le meuble ne se déplace plus vers une position invalide
- Le meuble reste à sa position actuelle si on essaie de le déplacer vers un endroit invalide
- Détection correcte des murs concaves en vérifiant les intersections de segments
- Détection des sommets convexes (murs concaves) basée sur la géométrie réelle

## Tentative 3: Vérification supplémentaire uniquement après clamp (ÉCHEC)

**Date:** 2025-12-13
**Approche:**

- Ne PAS modifier `estPositionValide()` pour préserver les autres détections
- Ajouter une vérification supplémentaire UNIQUEMENT après le clamp au bounding box
- Méthode séparée `rectangleNeTraversePasMurConcave()` qui vérifie seulement quelques points clés:
  - Milieu de chaque bord (4 points)
  - Centre du rectangle (1 point)
  - Total: 5 points seulement (au lieu de 5-20 points par bord)
- Si la vérification échoue après le clamp, chercher une position valide en se déplaçant vers l'intérieur

**Avantages:**

- Ne casse pas les autres détections (estPositionValide reste inchangée)
- Vérification légère (seulement 5 points au lieu de beaucoup)
- Solution ciblée uniquement pour le cas problématique (après clamp)
- Si ça échoue, recherche progressive vers l'intérieur

## Tentative 3: Méthode de "push" vers l'intérieur (ANCIENNE APPROCHE - REJETÉE)

**Date:** 2025-01-XX
**Approche:**

- Pour chaque coin invalide, trouver le point le plus proche à l'intérieur du polygone
- Calculer le déplacement moyen nécessaire pour tous les coins invalides
- Appliquer progressivement ce déplacement jusqu'à ce que tous les coins soient valides
- Utiliser une méthode itérative qui pousse le rectangle vers l'intérieur

**Détails de l'implémentation:**

1. `pousserRectangleVersInterieur()`: Méthode principale qui itère jusqu'à trouver une position valide
2. `trouverPointInterieurLePlusProche()`: Pour chaque coin invalide, trouve le point le plus proche à l'intérieur
3. `calculerNormaleVersInterieur()`: Calcule la direction vers l'intérieur depuis un point sur le bord
4. `trouverPointInterieurParSommets()`: Fallback pour trouver un point à l'intérieur en utilisant les sommets

**Avantages:**

- Plus simple et direct que la recherche vers le centre
- Pousse progressivement le rectangle jusqu'à ce qu'il soit valide
- Ne dépend pas du calcul d'un centre qui pourrait être à l'extérieur

**Amélioration pour les murs concaves (sommets convexes/montagnes):**

- Détection des points proches d'un sommet (tolérance 0.5 pouce)
- Utilisation de la bissectrice des segments adjacents pour calculer la normale
- Test des deux directions de la bissectrice pour trouver celle qui pointe vers l'intérieur
- Essai de plusieurs offsets (0.1, 0.5, 1.0, 2.0, 5.0 pouces) pour trouver un point à l'intérieur
- Fallback vers la direction du centre si la bissectrice ne fonctionne pas

**Méthodes ajoutées:**

- `calculerNormaleDepuisSommet()`: Calcule la normale depuis un sommet en utilisant la bissectrice
- `calculerDirectionVersCentre()`: Calcule la direction vers le centre du polygone (méthode utilitaire)

## Tentative 5: Chercher position optimale près du mur pour murs convexes (ÉCHEC - A CASSÉ LA LOGIQUE DES MEUBLES)

**Date:** 2025-01-XX
**Statut:** ❌ **ÉCHEC** - A complètement cassé la logique des meubles

**Problème identifié:**

L'utilisateur a signalé que l'ajustement de position pour les murs convexes ne fonctionnait pas bien - le meuble était poussé trop loin du mur au lieu d'être positionné au maximum possible (permettant de glisser le long du mur).

**Solution tentée:**

- Ajout d'une nouvelle méthode `chercherPositionOptimalePresDuMur()` qui :
  - Trouve le segment de mur le plus proche du centre du rectangle
  - Cherche le long du mur la position la plus proche qui reste valide
  - Permet de glisser le long du mur au lieu de pousser le meuble trop loin
- Intégration dans `contraindreRectangle()` comme première tentative avant les projections individuelles

**Problèmes identifiés:**

- **A complètement cassé la logique des meubles** : Les meubles ne se positionnent plus correctement
- La méthode était appelée trop tôt dans le processus de contrainte, interférant avec la logique existante
- La recherche itérative le long du mur était trop complexe et produisait des résultats incorrects
- A cassé le comportement normal des meubles même pour les pièces rectangulaires

**Code retiré:**

- Méthode `chercherPositionOptimalePresDuMur()` complètement supprimée
- Retour au code original avec projections individuelles des coins invalides

**Leçon apprise:**

- Ne pas modifier la logique de contrainte de base sans tests approfondis
- Les améliorations pour des cas spécifiques (murs convexes) ne doivent pas casser le comportement général
- La méthode de projection individuelle des coins était suffisante et ne devait pas être remplacée

## Tentative 6: Empêcher le déplacement dans une direction invalide (ÉCHEC - A CASSÉ LE DÉPLACEMENT LINÉAIRE)

**Date:** 2025-01-XX
**Statut:** ❌ **ÉCHEC** - A empêché le déplacement de manière linéaire et a tout cassé

**Problème identifié:**

L'utilisateur voulait que le déplacement des meubles fonctionne comme les éléments chauffants : permettre le glissement le long du mur, mais empêcher le déplacement dans une direction si il n'y a pas d'espace.

**Solution tentée:**

- Modification de `deplacerMeuble()` pour :
  - Vérifier si la position complète est valide
  - Si invalide, essayer de déplacer seulement en X (garder Y actuel) si valide
  - Essayer de déplacer seulement en Y (garder X actuel ou nouveau X si valide) si valide
  - Si aucune direction n'est valide, garder la position actuelle

**Problèmes identifiés:**

- **A empêché le déplacement de manière linéaire** : Le meuble ne peut plus se déplacer librement
- **A tout cassé** : Le comportement normal de déplacement est complètement cassé
- La logique de déplacement séparé en X et Y ne fonctionne pas bien pour les déplacements diagonaux
- Interfère avec le comportement naturel de glissement le long du mur

**Code retiré:**

- Retour au code original avec `contraindreRectangle()` qui ajuste la position de manière continue

**Leçon apprise:**

- Ne pas essayer de séparer le déplacement en composantes X et Y indépendantes
- La méthode `contraindreRectangle()` existante gère déjà correctement le déplacement
- Les éléments chauffants ont une logique différente (glissement le long d'un mur spécifique) qui ne s'applique pas directement aux meubles
