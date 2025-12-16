*GLO-2004 et IFT-2007 – Automne 2025 – Description du projet de session* 

***HeatMyFloor***

1. **Consignes à propos du projet** 
- Le travail doit être réalisé en équipe de 5. 
- Votre équipe doit être constituée sur le portail des cours avant la date limite prévue à cet effet.  
- Le projet doit être réalisé en Java avec l’environnement de développement NetBeans (gratuit) ou IntelliJ  IDEA  Community  (gratuit).  Chacun  a  ses  avantages  et  inconvénients :  coder  est généralement plus agréable sur IntelliJ, mais la conception de l’interface utilisateur est plus simple et intuitive sur Netbeans. Le choix vous revient donc de prendre celui qui vous convient le mieux (il est également possible d’utiliser les deux, mais sachez que l’édition des interfaces utilisateurs n’est pas compatible d’un à l’autre). 
- Un dépôt Git **vous sera attribué** au début de la session, généralement une semaine avant la date de remise du livrable 1. Vous devez **absolument** l’utiliser, car vos travaux y seront récupérés automatiquement via un script pour la correction.  
- Il est primordial que chacun utilise un compte associé à son vrai prénom et nom et que l’adresse de courriel ulaval.ca y soit associée pour que l’on sache qui travaille sur quoi. 
- Chacun doit déposer lui-même son propre code dans le dépôt Git au fur et à mesure que le projet avance étant donné que nous évaluons les contributions individuelles (voir les notes à ce sujet dans le plan de cours) 
- Une contribution équitable de chaque membre est demandée **au niveau du code** puisque l’apprentissage autonome du langage Java fait partie des objectifs du cours (voir plan de cours au sujet de l’évaluation individuelle). Tel qu’expliqué dans le plan de cours, la note individuelle sera influencée par l’évaluation par les pairs et par l’évaluation faite par l’enseignant de votre contribution au travail d’équipe. Notamment, pour les livrables 3, 4 et 5 nous ferons usage d’outils statistiques pour évaluer votre contribution individuelle au code de l’application. Vous ne pouvez donc pas faire plus d’analyse (ou plus de travail sur le rapport) pour compenser un manque en programmation. **Vous pourriez perdre jusqu’à 75% des points de chaque livrable.** 
- Il est interdit de faire des *merges* de branches tout au long de la session (car cela fausse l’analyse du code). Vous devrez donc fusionner vos branches en utilisant l’opération *rebase*. Il est donc fortement recommandé de faire des petites branches pour simplifier l’opération. 
  - L’énoncé  de  chaque  remise  spécifiera  comment  remettre  le  travail  (en  créant  une nouvelle branche spécifique sur le GIT). 
- Procédez de manière incrémentale plutôt que de souhaiter qu’à la dernière minute toutes vos contributions au code puissent se connecter par magie. 
- L’utilisation de toute autre librairie que les librairies standards de Java est interdite. 
- Vous devez utiliser la librairie Swing pour faire la programmation de votre interface. 
- Vous devez utiliser Java 21 pour ce projet. 
- Les diagrammes UML **doivent** être produits avec le logiciel Visual Paradigm Community Edition [(https://www.visual-paradigm.com/download/community.jsp)](https://www.visual-paradigm.com/download/community.jsp). 
2. **Mise en contexte** 

L’installation d’un plancher chauffant, que ce soit pour une salle de bain ou pour une autre pièce de la maison, est un processus qui demande de nombreuses étapes de planifications. En effet, cela requiert de planifier l’installation du fils sur notre surface de façon à bien la couvrir tout en s’assurant de respecter plusieurs contraintes physiques. Par exemple, le fil doit être à une certaine distance des murs et des autres meubles, il possède une distance maximale en ligne droite et il vient en longueur prédéterminée qu’il n’est pas possible de couper. Ainsi, son installation demande bien souvent de faire un plan détaillé ou plusieurs essais erreurs avant d’arriver à une configuration satisfaisante. 

L’image suivante présente un exemple de l’installation d’un plancher chauffant. On remarque que celui- ci s’installe généralement sur une membrane (orange sur cet exemple) et que le fil fait généralement des aller-retours en serpentins. Finalement, on remarque également que les contraintes comme la distance minimale avec les murs et les meubles de la salle de bain sont respectées. 

![](Aspose.Words.2366f76e-d0ae-466e-aa0f-a31eb723cb70.001.jpeg)

Votre mission, si vous l’acceptez, consiste à créer un logiciel qui permet de modéliser l’installation d’un plancher chauffant qui permettra de le faire de façon intuitive tout en s’assurant de respecter toutes les contraintes associées ! 

Le logiciel s’utilisera en deux modes : 1) mode édition de la pièce permettant de modéliser la pièce dans laquelle on souhaite installer le plancher chauffant, décrit dans la section 3 et 2) mode modélisation du fil, permettant de visualiser l’installation du fil dans la pièce préalablement modélisée, décrit dans la section 5. 

3. **Modélisation d’une pièce** 

Une pièce peut soit être rectangulaire (incluant la forme carrée) ou irrégulière. Par défaut, une pièce rectangulaire est visible lors de l’ouverture de l’application. On aura toujours une vue de dessus de la pièce en cours d’édition. Une pièce rectangulaire est définie par sa largeur (sur l’axe des y) et sa longueur (sur l’axe des x) que l’utilisateur peut modifier à tout moment. Une pièce irrégulière est définie par une série de points formant un polygone. L’utilisateur doit pouvoir créer une pièce irrégulière en cliquant dans l’interface pour placer chacun des points formant le polygone. 

Il sera également possible d’ajouter des meubles dans la pièce. Il existe deux catégories de meubles : a) les meubles sans drain et b) les meubles avec drain. Un meuble sans drain inclut le placard et les armoires alors qu’un meuble avec drain inclut la douche, la toilette, le bain et la vanité. Un meuble a toujours une forme  rectangulaire  (incluant  la  forme  carrée).  Pour  les  meubles  avec  drain,  l’utilisateur  aura  la possibilité de placer le drain à l’emplacement qui lui convient à l’intérieur du rectangle représentant le meuble ou collé sur sa bordure extérieure (pour un meuble collé sur le mur il est possible de placer le drain dans le mur). Finalement, l’utilisateur pourra ajouter des éléments chauffants (ayant une forme rectangulaire) sur les murs de la pièce. 

De plus, l’utilisateur pourra ajouter des zones d’interdictions rectangulaires. Ces zones permettent de désigner des endroits pour lesquels on ne souhaite pas que le fil chauffant passe (par exemple pour délimiter l’intérieur d’une garde-robe, l’arrière du bain, etc.). Finalement, des zones tampons pourront être ajoutées. Ces zones représentent des emplacements qu’on peut utiliser au besoin, mais pour lesquelles il n’est pas nécessaire d’avoir du fil chauffant. 

L’utilisateur pourra également positionner un thermostat sur un des murs de la pièce, qui sera utilisé par la suite comme point de départ pour le fil du plancher chauffant. 

Lorsque l’on redimensionne une pièce, celui-ci est réalisé de façon proportionnelle, ce qui veut dire qu’un meuble positionné au milieu de la pièce avant le redimensionnement sera au milieu de la pièce après le redimensionnement.

4. **Contraintes** 

L’installation  d’un  plancher  chauffant  demande  de  respecter  plusieurs  contraintes  pour  assurer  la sécurité, la durée de vie du système ainsi que pour éviter des accidents. L’utilisateur souhaite donc que l’application valide en temps réel la validité de la configuration actuelle en fonction des différents éléments présents dans la pièce. Voici la liste des contraintes à respecter : 

- Le fil doit être à au moins 8 pouces d’un autre élément chauffant 
- Le fil doit être à au moins 6 pouces d’un drain 
- Le fil doit être à au moins 10 pouces d’un drain de toilette 
- Le fil ne peut pas avoir des segments droits de plus de 10 pieds 
- Le fil doit être à au moins 3 pouces des murs et des meubles 
- Le fil ne doit pas se croiser 
- Le fil doit être à au moins 3 pouces d’un autre fil 
- Le fil ne peut pas être coupé ni rallongé 
- Le fil ne peut pas passer dans une zone interdite 

Ces contraintes devront être vérifiées en temps réel dans l’application et un message d’erreur sera affiché dans une section dédiée de l’application lorsque la configuration actuelle n’est pas valide. Notez que ces valeurs ne seront pas configurables.  

5. **Modélisation du fil** 

La modélisation du fil se fera à l’aide d’un graphe. Nous supposerons une installation sur membrane comme dans l’image en exemple. L’utilisateur pourra donc entrer la distance entre deux intersections de la membrane. Par la suite un graphe sera généré représentant chaque intersection et on connecte les intersections en haut, bas, gauche et droite de chaque intersection ensemble. On élimine automatiquement les intersections qui violent les contraintes (trop près d’un mur, etc.). L’utilisateur peut également appliquer une translation sur les intersections pour correspondre à son installation (la membrane ne démarre pas toujours collée sur un mur). 

L’utilisateur choisi ensuite la distance entre les fils qu’il désire et la longueur de son fil. L’application trouve ensuite automatiquement un chemin dans ce graphe qui respectent les contraintes. Il est possible qu’aucun chemin n’existe dans le graphe (par exemple si le fil est trop long), dans ce cas on affiche un message d’erreur dans la zone dédiée. Pour simplifier la recherche, nous recommandons d’opter pour des chemins en serpentins. 

Finalement, l’utilisateur peut modifier manuellement le chemin pris par le fil. Il peut sélectionner une intersection du chemin, puis le logiciel lui permettra de choisir parmi les directions disponibles. Le logiciel recalcule ensuite la suite du chemin en respectant le choix de l’utilisateur. Il pourra répéter cette action autant de fois que souhaité. 

6. **Dernières petites choses** 
- La sélection des intersections doit être conviviale. 
- Il faut permettre à l’utilisateur de sauvegarder dans des fichiers en vue d’une réouverture et utilisation future.  
- Undo/redo (minimum 9999999 opérations). 
- Zoomer/dézoomer **à l’infini** (en utilisant la roulette de la souris). **Important : le zoom se fait par rapport à la position du curseur de la souris.** 
- Le logiciel peut exporter un fichier png représentant la configuration actuelle de la pièce** 
- Lorsque la souris passe au-dessus d’un point quelconque, on affiche les coordonnées dans une zone dédiée de l’interface.  
- L’utilisation  de  fenêtres  flottantes  (popup)  est  interdite,  à  l’exception  de  la  fenêtre d’ouverture/enregistrement d’un fichier, de messages d’erreur ou encore une fenêtre pour la sélection d’une couleur (advenant que vous en ayez besoin). En cas de doute, référez-vous au client, mais assurez-vous de ne pas le décevoir – votre client **déteste** les popups. 
- Les valeurs des différents paramètres des éléments sélectionnés sont modifiables à l’aide d’un 
  - panel » (typiquement situé à gauche ou à droite de la fenêtre du logiciel).  
- L’édition ne doit pas être séquentielle. En tout temps, je peux éditer n’importe quel élément de mon projet (notamment modifier la taille de la pièce, ajouter un meuble, etc). 
- L’usage de toute librairie externe est interdit sans l’autorisation d’un enseignant. 
- L’utilisation d’un trackpad/touchpad/magicpad/padthaï à la place d’une souris est interdit lors des démonstrations/évaluations. Selon nos statistiques cette consigne nous fait collectivement sauver plusieurs heures. Contrairement à la croyance populaire, un trackpad c’est vraiment lent 

  pour faire des dessins précis. 

**Prix Yves-Roy** 

La  meilleure  applicatio[n ](#_page4_x51.00_y672.00)[^1] remportera  le  prix  et  la  bourse  Yves-Roy  à  titre  de  «  meilleur  projet départemental en génie logiciel orienté-objet ». Il s’agirait là d’une réalisation digne de mention sur votre curriculum vitae!  

Vous êtes bien sûr encouragés à ajouter des fonctionnalités supplémentaires à votre application si vous le souhaitez. Voici quelques suggestions : 

- Ajout de la gestion du placement de la sonde 
- Vue 3D 
- Ajout d’images pour représenter les meubles 
- Simulation de la répartition de la chaleur dans la pièce selon la configuration actuelle 
- Etc. 

**Remarques** 

Certains éléments du descriptif de projet sont naturellement flous à ce stade (si nous vous transmettions des spécifications parfaites accompagnées de diagrammes UML… vous n’auriez pas à faire l’analyse et ce ne serait plus un projet complet). Il vous appartient de faire la lumière là-dessus et de développer une bonne  compréhension  du  projet.  Vous  serez  appelés  à  poser  des  questions  au  **client**  (un  de  vos enseignants) au début de chaque cours tout au long du projet. N’hésitez pas à poser des questions.  

Notez bien que certains éléments peuvent changer au courant de la session pour refléter exactement les besoins du client. Des versions mises à jour du présent document pourront être publiées par le client. Surveillez également les informations supplémentaires qui pourront apparaître dans les documents distincts associés à chaque livrable. 

Vous disposez également de **coachs** (auxiliaires d’enseignement). Vous pouvez les considérer comme des employés séniors de votre entreprise qui vous donneraient un coup de main.  

Consultez également la section « Méthodologie » du plan de cours pour les différentes façons d’obtenir de l’aide. 

Travaillez fort et amusez-vous bien! 
*© 2025, A. Deschênes, M.P. Parent, M.H. Taieb, Université Laval* 

[^1]: <a name="_page4_x51.00_y672.00"></a> Les enseignants et auxiliaires du cours voteront pour l’application dans laquelle ils investiraient s’ils devaient créer une entreprise. Nous tiendrons donc compte de l’expérience utilisateur, mais aussi de la qualité de la conception, du code, etc. Dans le cas où un gagnant ne pourrait être sélectionné de manière unanime, nous nous réservons le droit d’organiser un vote en faisant appel à un jury externe. 