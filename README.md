# Behemoon : Paliers

Mod Forge 1.20.1 (Forge 47) du modpack **Behemoon** : la difficulté par paliers, par joueur.

| # | Palier | Niveau des monstres | Boss |
|---|---|---|---|
| 0 | Débutant | 1-5 | — |
| 1 | Aventurier | 6-15 | — |
| 2 | Expert | 16-20 | +15 % |
| 3 | Maître | 21-30 | +30 % |
| 4 | Légende | 31-40 | +80 % |
| 5 | Ascendant | 41-50 | +110 % |
| 6 | Héros astral | 51-70 | +150 % |

**1.13.0 — les deux derniers paliers partout.** Les niveaux 41-50 et 51-70, leurs bonus et ceux des boss suivent le joueur dans toutes les dimensions (avant : seulement sur Béhémoon). Une créature ou un boss encore à pleine vie que l'ancienne limite avait arrêté à Légende est retiré quand il est rechargé près d'un Ascendant ou d'un Héros astral.

**1.5.0 — paliers du voyage.** Ascendant (indice 5, id historique `mystere` conservé pour les sauvegardes et les progrès) se gagne quand un joueur Légende pose vraiment le pied sur Béhémoon : arrivé par la lumière d'un autel, le titre passé, descendu de l'autel sur le sol (appel `AstralTiers.firstSteps` par Behemoth Moon 2.18+), Héros astral (6) à la première victoire contre Khar'Zuul (progrès `behemothmoon:kharzuul_first_victory`, posé par Behemoth Moon quand le combat existera). Aucune condition à remplir, pas de bouton « Je suis prêt » : le palier est donné au moment de l'événement seulement, au joueur du palier juste en dessous (ni `/paliers set` ni la connexion ne promeuvent). Behemoth Moon 2.16+ exige Légende pour le voyage. Tests : `/paliers set <joueur> 5` ou `6`. 1.5.1 : niveaux 41-50 et 51-70, vie/dégâts/résistance et boss renforcés, **seulement sur Béhémoon** (ailleurs, la bande Légende) ; toutes les créatures de Behemoth Moon et tous les mobs de Béhémoon reçoivent un niveau. Un fichier de config à 6 paliers garde ses valeurs pour les 5 premiers. 1.5.2 : sur Béhémoon, tout est au moins Ascendant (41-50), même si le joueur était encore Légende quand la créature est apparue ; les créatures sauvages de Béhémoon déjà notées plus bas, ou sous le palier du joueur le plus proche, sont retirées au chargement.

**1.12.0 — chercher un mod.** Une barre de recherche en haut du livre (clic ou Ctrl+F) trouve un mod, un cadre ou une quête, en français comme en anglais, avec ou sans accents et malgré une faute de frappe ; un clic ouvre la page au bon endroit (`client/QuestSearch`, `client/QuestSearchScreen`, index `kubejs/assets/behemoon/search.json` écrit par le générateur). Les mods sans quête y sont aussi. Si FTB Quests change, la barre s'éteint toute seule. Les quêtes sont corrigées avec les vraies données du pack (`/paliers exporter`) : recettes, butins, lieux des boss.

**1.11.0 — chaque mod en entier.** Le livre passe à environ 6 700 quêtes : une trentaine de mods trop courts (Dwarf's Tyranny, Samurai Dynasty, Eternal Starlight, Sky Lands, Saint's Dragons, Born in Chaos, Legendary Monsters…) ont maintenant leurs arbres complets (`tools/quests/sheets/90` à `95`). Le « ? » d'un cadre s'affiche au survol et ouvre sa première quête (FTB Quests ne montre le texte que des images cliquables). Les noms des cadres et des catégories sont écrits par le jeu dans la langue du joueur (`paliers:title/CLÉ/COULEUR.png`, `client/Schema`). `/paliers exporter` réunit les textes des mods installés (recettes, succès, butins, lieux, livres, noms) dans `config/paliers/export_N.zip`, sans aucune image, aucun son ni code.

**1.10.1 — « Invalid player data ».** Le livre de quêtes dézippé par-dessus l'ancien dépassait 1 Mo : le jeu refusait la connexion. La limite passe à 8 Mo (`BigMessageMixin`), les chapitres qui n'existent plus sont rangés au démarrage dans `config/ftbquests/anciens_chapitres`, et une erreur de Paliers à la connexion ne peut plus empêcher d'entrer.

**1.10.0 — l'arrivée, et un livre à suivre.** Scène d'entrée dans le monde (9 s la première fois, 5 s ensuite, elle attend que les chunks soient chargés, un clic la passe) ; inventaire vide au premier jour et chat propre (section `arrival` de la config, les messages cachés sont dans le journal). Béhémoon est la 19e et dernière épreuve d'Ascendant : la lumière de l'autel repousse un joueur en survie qui n'a pas fini les 18 autres (section `journey`). `/paliers set` met aussi toutes les compétences de Just Leveling au niveau du palier. Quêtes : un chapitre par mod (`tools/quests/book.txt`), une catégorie Dimensions, un parcours numéroté en haut des pages, et des dessins faits par le jeu lui-même (vraies recettes, constructions couche par couche, plans, chaînes de machines : `tools/quests/schemas.txt`). Le travail `views` photographie la scène et les dessins dans le vrai jeu (branche `views`).

**1.9.0 — livre de quêtes complet.** Dans les quêtes, cliquer sur l'objet demandé ouvre JEI. JEI montre l'assemblage des robots d'AutonomRobotic (trois blocs empilés). Une coche apparaît à côté d'un chapitre fini, son pourcentage sinon, et une petite barre en bas de la page du chapitre. `/paliers quetes` pèse aussi le livre : FTB Quests l'envoie en un seul message, limité à 1 Mio (au-delà, personne ne peut rejoindre). Béhémoon ne compte plus parmi les « N dimensions ».

**1.8.0 — robots et quêtes.** 122 conditions : automate mécanique (Create) pour Maître, automate arcanique (Ars Nouveau) et robot technologique (Mekanism) pour Légende. `/paliers quetes` cherche dans le jeu tout ce que les quêtes nomment (`config/paliers/quetes_verif.txt`) et liste les identifiants du pack (`config/paliers/ids_du_pack.txt`).

**1.7.0 — conditions de Héros astral.** 119 conditions au total, dont 20 pour Héros astral, toutes liées à Béhémoon ; le palier vient tout seul pour un Ascendant quand tout est rempli, victoire sur Khar'Zuul comprise (jamais sans elle). Deux types : `kill_each` (un mob de chaque groupe, détail dans le menu, victoires passées comptées) et `masters` (un maître de chaque métier listé). `/paliers set` retire aussi les validations manuelles des paliers au-dessus. Plus de barre de progression sur la page du palier actuel : elle est sur celle du prochain.

**1.6.0 — 99 conditions, Ascendant compris.** Ascendant demande maintenant 19 conditions, dont les premiers pas sur Béhémoon ; il vient tout seul quand tout est rempli, dans n'importe quel ordre (le voyage reste ouvert dès Légende). Sceau du Golden Warden muet avant Maître (`boss_seals`). Marine de Thieves of the Tides avec un niveau. Une condition que rien ne peut remplir dans le pack (mod absent, objet renommé) n'est jamais demandée et est signalée par `/paliers verifier`. Les victoires passées comptent (statistiques du jeu). `/paliers valider|annuler <joueur> <condition|tout>` pour tester ou débloquer un joueur. `/paliers set` sous Ascendant oublie le voyage. Tests automatiques : `logic/PaliersGameTests` (`./gradlew runGameTestServer`, résultat dans `tests.log` sur la branche `builds`).

## Ce que fait le mod

- **Menu des paliers** (touche P) : une page par palier, de plus en plus sombre ; conditions cochées avec la progression ; « Je suis prêt » quand tout est rempli (deux clics, pas de retour).
- **Journal par joueur dès le premier jour** : monstres tués, dimensions, armures portées, objets obtenus, golems, pêche, abeilles, villageois, réseau ME… dans n'importe quel ordre.
- **Niveaux des monstres** : tirés dans la tranche du palier du joueur le plus proche (les créatures apprivoisées / recrutées suivent le palier de leur propriétaire). Vie, dégâts et XP augmentent avec le niveau ; le niveau s'affiche au-dessus de la tête.
- **Boss** : bonus de vie et de dégâts selon le palier le plus haut présent, +25 % de vie par joueur en plus.
- **L'End** est la seule porte fermée : il s'ouvre quand toutes les autres conditions de Maître sont remplies ; tuer le dragon donne Maître.
- **Lunes (Behemoth Moon)** : super lunes et Lune Béhémoth seulement si un joueur Expert ou plus est connecté ; pas d'apparitions autour des joueurs en dessous ; sceaux avancés bloqués. Behemoth Moon n'est pas modifié (le mod lit sa liste de lunes et la filtre, et tout se désactive tout seul si Behemoth Moon change).
- **Majrusz's Progressive Difficulty** : le stade du joueur suit son palier (`/gamestage`).
- **Résistance** : les mobs à niveau et les boss encaissent moins de dégâts selon le palier (après leur armure).
- **Just Leveling Fork** : le palier plafonne les compétences (8 / 16 / 24 / 32 / 32). L'équipement moddé (armes, armures, outils, boucliers, arcs) est réservé à son palier d'après ses stats (comme le diamant = Aventurier, la Netherite = Expert, au-dessus = Maître) et demande le niveau de compétence correspondant ; c'est recalculé à chaque démarrage, sans limite de nombre (les mods ajoutés ensuite sont pris en compte tout seuls). La liste de verrous de JLF n'est plus remplie par Paliers : elle est vérifiée à chaque démarrage et gardée sous 1 024 entrées (au-delà, JLF déconnecte les joueurs). `/paliers jlf` refait ces vérifications et écrit `config/paliers/equipement_par_palier.txt`.

## Config

`config/paliers/paliers.json` (créé au premier lancement). Identifiants modifiables sans recompiler, expressions régulières acceptées.

Commandes : `/paliers`, `/paliers menu`, `/paliers info <joueur>`, `/paliers set <joueur> <0-6>`, `/paliers valider <joueur> <condition|tout>`, `/paliers annuler <joueur> <condition|tout>`, `/paliers verifier`, `/paliers candidats`, `/paliers jlf`, `/paliers reload`.

## Compilation

GitHub Actions compile à chaque push sur `main` ; le `.jar` est publié sur la branche `builds`.
