*IFT-2007 GLO-2004 Automne 2025 – Projet de session – Livrable 5* 

Exemple de scénario 

Voici un exemple de scénario qui pourrait être demandé lors de la démo. **Notez que ce n’est qu’un exemple et que  le  scénario  réel  de  la  démonstration  va  différer.  Notez  également  que  ce  n’est  pas  parce  qu’une fonctionnalité ne se retrouve pas dans cet exemple qu’elle ne sera pas demandée lors de la démonstration. Il est donc de votre responsabilité de vous assurer que votre application couvre bien toutes les fonctionnalités demandées.**  

1. Ouverture de l’application (en double-cliquant sur le jar) 
1. Créer une pièce en forme d’hexagone (6 côtés) avec chaque côté mesurant appriximativement 3 pieds 
1. Placez les éléments suivants dans la pièce pour obtenir un rendu similaire à ce schéma (les murs sont numérotés pour rendre les indications plus simple, ce n’est pas nécessaire d’avoir cette numérotation): 

![](Aspose.Words.5f47b84c-88bf-40a5-b1b6-e198e286dc96.001.jpeg)

4. Déplacer l’élément chauffant sur le mur 6 avec la souris 
4. Déplacer le drain de la vanité avec la souris pour le mettre sur le périmètre de la vanité à droite (vers le milieu de la pièce) 
4. Configurer la longueur du fil à 10 pieds et la distance entre deux intersections à 3 pouces, puis générer la membrane (si elle ne l’était pas déjà) 
   1. Les intersections dans ou trop près des meubles sont identifiées comme invalides ou retirées 
4. Générer le fil chauffant 

a.  Votre fil doit respecter toutes les contraintes 

8. Ajuster la longueur du fil pour couvrir approximativement toute la pièce 
8. Déplacer avec la souris le placard au milieu de la pièce 
   1. Le chemin du fil devrait se recalculer automatiquement 
   1. S’il n’en existe plus, modifier la longueur du fil en conséquence 
8. Modifier la distance entre les intersections à 3’’ ½  
8. Redéterminer les bonnes valeurs de longueur pour bien couvrir la pièce 
8. Exporter la pièce en format png 
8. Redimensionner la pièce pour qu’elle soit deux fois plus grande en x et 1.5 fois plus grande en y 
   1. Le redimensionnement est bien proprotionnel 
8. Faire des undo jusqu’à revenir à la pièce par défaut 
   1. Pour les déplacements avec la souris, seulement le relâchement du clic est compté comme une action (pas chaque pixel de déplacement) 
8. Faire des redo jusqu’à revenir à la pièce finale 
8. Sauvegarder votre application 
8. Fermer votre jar 
8. Réouvrer votre jar 
8. Ouvrez la pièce 
   1. On voit exactement la même pièce que lors de la sauvegarde 
8. Sélectionner une intersection près du thermostat 
8. Changer la direction du fil pour une nouvelle direction 
   1. Le chemin du fil est retracé en conséquence 
8. Sélectionner une autre direction un peu plus loin 
8. Changer la direction du fil encore une fois 
   1. Le chemin est recalculé 
8. Forcer maintenant une ou des directions au fil menant à un fil non valide 
   1. Par exemple le prendre entre la vanité et le bain avec trop long de fil restant 
   1. Montrer le message d’erreur résultant 
8. Passer la souris au dessus de différents points 

a.  Les coordonnées sont affichées dans le bon format X’ Y’’ Z/W 
*© 2025, A. Deschênes, J. Gaudreault, M.P. Parent, Université Laval* 
