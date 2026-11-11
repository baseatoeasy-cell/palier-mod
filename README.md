# Behemoon : Paliers

Mod Forge 1.20.1 (Forge 47) du modpack **Behemoon** : la difficulté par paliers, par joueur.

| # | Palier | Niveau des monstres | Boss |
|---|---|---|---|
| 0 | Débutant | 1-5 | — |
| 1 | Aventurier | 6-15 | — |
| 2 | Expert | 16-20 | +15 % |
| 3 | Maître | 21-30 | +30 % |
| 4 | Légende | 31-40 | +80 % |
| 5 | ??? | verrouillé | |

## Ce que fait le mod

- **Menu des paliers** (touche P) : une page par palier, de plus en plus sombre ; conditions cochées avec la progression ; « Je suis prêt » quand tout est rempli (deux clics, pas de retour).
- **Journal par joueur dès le premier jour** : monstres tués, dimensions, armures portées, objets obtenus, golems, pêche, abeilles, villageois, réseau ME… dans n'importe quel ordre.
- **Niveaux des monstres** : tirés dans la tranche du palier du joueur le plus proche (les créatures apprivoisées / recrutées suivent le palier de leur propriétaire). Vie, dégâts et XP augmentent avec le niveau ; le niveau s'affiche au-dessus de la tête.
- **Boss** : bonus de vie et de dégâts selon le palier le plus haut présent, +25 % de vie par joueur en plus.
- **L'End** est la seule porte fermée : il s'ouvre quand toutes les autres conditions de Maître sont remplies ; tuer le dragon donne Maître.
- **Lunes (Behemoth Moon)** : super lunes et Lune Béhémoth seulement si un joueur Expert ou plus est connecté ; pas d'apparitions autour des joueurs en dessous ; sceaux avancés bloqués. Behemoth Moon n'est pas modifié (le mod lit sa liste de lunes et la filtre, et tout se désactive tout seul si Behemoth Moon change).
- **Majrusz's Progressive Difficulty** : le stade du joueur suit son palier (`/gamestage`).

## Config

`config/paliers/paliers.json` (créé au premier lancement). Identifiants modifiables sans recompiler, expressions régulières acceptées.

Commandes : `/paliers`, `/paliers menu`, `/paliers info <joueur>`, `/paliers set <joueur> <0-5>`, `/paliers verifier`, `/paliers candidats`, `/paliers reload`.

## Compilation

GitHub Actions compile à chaque push sur `main` ; le `.jar` est publié sur la branche `builds`.
