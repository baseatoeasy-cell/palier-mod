# Behemoon : Menu

Menu principal animé du modpack Behemoon (client uniquement).

- Trois territoires de gauche à droite, qui se fondent l'un dans l'autre (ciel, brume, voiles, particules qui
  changent de couleur en passant la frontière) :
  - **Séléniens** (vert / turquoise) : jour sous le regard du **Veilleur de l'Aube** (sage de jade et d'or, couronne de lumière, anneau de glyphes qui tourne, bâton), nuages blancs, tours blanches, temple au
    cristal, arbres, étang qui scintille, pétales et lucioles turquoise ;
  - **Peuple du Croissant** (violet) : nuit, croissant de lune, montagnes déchiquetées frappées d'éclairs, champ de
    bataille où les traits des deux camps se percutent ;
  - **Légion Écarlate** (rouge) : ciel de sang sous le **Veilleur du Crépuscule** (tyran de fer noir et de cristal écarlate, cornes, mains sur sa grande épée, soleil éclipsé), volcan qui fume,
    château aux fenêtres vacillantes, flammes, braises et cendres.
  Les Présences (de Behemoth Moon) réagissent au regard : laisser la souris sur l'une d'elles fait s'ouvrir ses yeux.
  Logo BEHEMOON tricolore (BE vert, HEM violet, OON rouge), boutons au liseré des trois couleurs.
- Avec **Cumulus** (bouton « Menu List ») : le menu « Behemoon » apparaît dans la liste ; il est choisi une fois
  par défaut au premier lancement (`config/behemoon_menu/menu_par_defaut_applique.txt`), et les fonds des écrans
  d'options passent au thème quand il est actif. Cumulus est utilisé par réflexion : aucune dépendance.
- Sans Cumulus : remplace l'écran titre vanilla.
- Config : `config/behemoon_menu-client.toml` (version du pack affichée, parallaxe, particules...).
- Les images sont générées par `tools/art/menu3.py` et `tools/art/presences.py` ; le resource pack d'interface (`resourcepack/`) par `tools/art/pack.py`.
