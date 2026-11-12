# Behemoon : Menu

Menu principal animé du modpack Behemoon (client uniquement).

- Trois territoires de gauche à droite, qui se fondent l'un dans l'autre (ciel, brume, voiles, particules qui
  changent de couleur en passant la frontière) :
  - **Séléniens** (vert / turquoise) : jour, soleil aux rayons tournants, nuages blancs, tours blanches, temple au
    cristal, arbres, étang qui scintille, pétales et lucioles turquoise ;
  - **Peuple du Croissant** (violet) : nuit, croissant de lune, montagnes déchiquetées frappées d'éclairs, champ de
    bataille où les traits des deux camps se percutent ;
  - **Légion Écarlate** (rouge) : ciel de sang, lune rouge au visage menaçant (yeux qui s'allument), volcan qui fume,
    château aux fenêtres vacillantes, flammes, braises et cendres.
  Logo BEHEMOON tricolore (BE vert, HEM violet, OON rouge), boutons au liseré des trois couleurs.
- Avec **Cumulus** (bouton « Menu List ») : le menu « Behemoon » apparaît dans la liste ; il est choisi une fois
  par défaut au premier lancement (`config/behemoon_menu/menu_par_defaut_applique.txt`), et les fonds des écrans
  d'options passent au thème quand il est actif. Cumulus est utilisé par réflexion : aucune dépendance.
- Sans Cumulus : remplace l'écran titre vanilla.
- Config : `config/behemoon_menu-client.toml` (version du pack affichée, parallaxe, particules...).
- Les images sont générées par `tools/art/menu3.py` ; le resource pack d'interface (`resourcepack/`) par `tools/art/pack.py`.
