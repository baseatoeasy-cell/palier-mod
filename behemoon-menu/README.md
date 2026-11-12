# Behemoon : Menu

Menu principal animé du modpack Behemoon (client uniquement).

- Scène de nuit sous la Lune Béhémoth : étoiles qui scintillent, lune qui pulse, nuages et brume qui dérivent,
  montagnes / collines / sol en parallaxe (suivent un peu la souris), phare météore qui clignote sur un pic,
  cristaux lumineux, braises, lucioles, étoiles filantes et météores qui tombent derrière les montagnes,
  éclairs magenta de temps en temps. Logo BEHEMOON, phrases d'accueil propres au pack, boutons stylisés.
- Avec **Cumulus** (bouton « Menu List ») : le menu « Behemoon » apparaît dans la liste ; il est choisi une fois
  par défaut au premier lancement (`config/behemoon_menu/menu_par_defaut_applique.txt`), et les fonds des écrans
  d'options passent au thème quand il est actif. Cumulus est utilisé par réflexion : aucune dépendance.
- Sans Cumulus : remplace l'écran titre vanilla.
- Config : `config/behemoon_menu-client.toml` (version du pack affichée, parallaxe, particules...).
- Les images sont générées par `tools/art/menu.py` ; le resource pack d'interface (`resourcepack/`) par `tools/art/pack.py`.
