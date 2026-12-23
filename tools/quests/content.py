# -*- coding: utf-8 -*-
"""
Behemoon quest content. Every text is a (French, English) pair; descriptions are two lists of lines
of the same length ("" = empty line). Colors: §e highlight, §6 tier condition, §7 grey, §c warning, §r reset.

Quest keys are permanent (the ids come from them): rename a key = the quest is new for everybody.
"""

BOOK_TITLE = ("Behemoon", "Behemoon")


def T(fr, en):
    return (fr, en)


def D(fr, en):
    return (fr, en)


PB = "{@pagebreak}"  # next page in the quest window


def xp(n):
    return {"type": "xp", "xp": n}


def loot(table):
    return {"type": "loot", "table": table}


def check(title=None):
    t = {"type": "checkmark"}
    if title:
        t["title"] = title
    return t


def have(item_id, count=1):
    return {"type": "item", "item": item_id, "count": count}


def adv(advancement, title=None):
    t = {"type": "advancement", "advancement": advancement}
    if title:
        t["title"] = title
    return t


def cond(condition, title):
    """Quest task ticked by Paliers when the tier condition is met (same check as the P menu)."""
    return adv("paliers:conditions/" + condition, title)


TURQUOISE = (79, 224, 198)
VIOLET = (181, 123, 255)
SCARLET = (255, 90, 79)
GOLD = (255, 201, 74)
GREEN = (127, 211, 90)
SKY = (90, 180, 255)
MAGENTA = (224, 112, 255)

# one color per tier, used everywhere (titles, frames, halos)
TIER_COLORS = {"debutant": GREEN, "aventurier": SKY, "expert": MAGENTA, "maitre": GOLD, "legende": SCARLET,
               "mystere": VIOLET}

GROUPS = [
    {"key": "comprendre", "title": T("Comprendre", "Understand"), "color": TURQUOISE},
    {"key": "chemin", "title": T("Le chemin de la Lune", "The Path to the Moon"), "color": VIOLET},
    {"key": "survivre", "title": T("Survivre", "Surviving"), "color": GREEN},
    {"key": "maison", "title": T("Maison et rangement", "Home and storage"), "color": GOLD},
    {"key": "voyager", "title": T("Voyager", "Travelling"), "color": SKY},
    {"key": "dimensions", "title": T("Dimensions", "Dimensions"), "color": MAGENTA},
    {"key": "creatures", "title": T("Créatures et alliés", "Creatures and allies"), "color": (190, 240, 90)},
    {"key": "combattre", "title": T("Styles de combat", "Fighting styles"), "color": (255, 150, 70)},
    {"key": "boss", "title": T("Boss et invasions", "Bosses and invasions"), "color": SCARLET},
    {"key": "equipement", "title": T("Équipement", "Gear"), "color": GOLD},
    {"key": "magie", "title": T("Magie", "Magic"), "color": VIOLET},
    {"key": "machines", "title": T("Machines", "Machines"), "color": (222, 172, 96)},
    {"key": "reseaux", "title": T("Réseaux et logistique", "Networks and logistics"), "color": SKY},
    {"key": "ressources", "title": T("Ressources infinies", "Endless resources"), "color": GREEN},
]

TABLES = [
    {
        "key": "sac_debutant",
        "title": T("Sac du Débutant", "Beginner's Bag"),
        "icon": "minecraft:chest",
        "color": 0x7FD35A,
        "text_color": GREEN,
        "loot_size": 2,
        "rewards": [
            {"item": "minecraft:bread", "count": 8, "weight": 10},
            {"item": "minecraft:cooked_beef", "count": 6, "weight": 8},
            {"item": "minecraft:torch", "count": 24, "weight": 10},
            {"item": "minecraft:iron_ingot", "count": 6, "weight": 8},
            {"item": "minecraft:arrow", "count": 16, "weight": 6},
            {"item": "minecraft:leather", "count": 6, "weight": 6},
            {"item": "minecraft:emerald", "count": 4, "weight": 6},
            {"item": "toughasnails:purified_water_bottle", "count": 3, "weight": 6},
            {"item": "waystones:warp_scroll", "count": 2, "weight": 3},
            {"item": "minecraft:golden_apple", "count": 1, "weight": 2},
        ],
    },
    {
        "key": "sac_aventurier",
        "title": T("Sac de l'Aventurier", "Adventurer's Bag"),
        "icon": "minecraft:chest",
        "color": 0x5AB4FF,
        "text_color": SKY,
        "loot_size": 3,
        "rewards": [
            {"item": "minecraft:diamond", "count": 2, "weight": 6},
            {"item": "minecraft:ender_pearl", "count": 4, "weight": 6},
            {"item": "minecraft:emerald", "count": 10, "weight": 8},
            {"item": "minecraft:golden_carrot", "count": 12, "weight": 8},
            {"item": "minecraft:experience_bottle", "count": 8, "weight": 6},
            {"item": "minecraft:obsidian", "count": 10, "weight": 5},
            {"item": "minecraft:name_tag", "count": 1, "weight": 4},
            {"item": "minecraft:saddle", "count": 1, "weight": 4},
            {"item": "waystones:warp_scroll", "count": 4, "weight": 4},
            {"item": "minecraft:golden_apple", "count": 2, "weight": 3},
        ],
    },
    {
        "key": "sac_expert",
        "title": T("Sac de l'Expert", "Expert's Bag"),
        "icon": "minecraft:chest",
        "color": 0xE070FF,
        "text_color": MAGENTA,
        "loot_size": 3,
        "rewards": [
            {"item": "minecraft:diamond", "count": 4, "weight": 8},
            {"item": "minecraft:ender_pearl", "count": 8, "weight": 6},
            {"item": "minecraft:quartz", "count": 32, "weight": 8},
            {"item": "minecraft:blaze_rod", "count": 4, "weight": 6},
            {"item": "minecraft:experience_bottle", "count": 16, "weight": 8},
            {"item": "minecraft:golden_apple", "count": 3, "weight": 6},
            {"item": "waystones:return_scroll", "count": 3, "weight": 6},
            {"item": "minecraft:lapis_lazuli", "count": 32, "weight": 6},
            {"item": "minecraft:emerald", "count": 20, "weight": 7},
            {"item": "mekanism:ingot_osmium", "count": 24, "weight": 5},
            {"item": "create:brass_ingot", "count": 12, "weight": 5},
            {"item": "ars_nouveau:source_gem", "count": 12, "weight": 5},
            {"item": "minecraft:enchanted_golden_apple", "count": 1, "weight": 1},
        ],
    },
    {
        "key": "sac_maitre",
        "title": T("Sac du Maître", "Master's Bag"),
        "icon": "minecraft:chest",
        "color": 0xFFC94A,
        "text_color": GOLD,
        "loot_size": 3,
        "rewards": [
            {"item": "minecraft:diamond_block", "count": 1, "weight": 6},
            {"item": "minecraft:netherite_scrap", "count": 2, "weight": 5},
            {"item": "minecraft:experience_bottle", "count": 32, "weight": 8},
            {"item": "minecraft:golden_apple", "count": 6, "weight": 7},
            {"item": "minecraft:totem_of_undying", "count": 1, "weight": 3},
            {"item": "minecraft:shulker_shell", "count": 2, "weight": 5},
            {"item": "minecraft:emerald_block", "count": 4, "weight": 6},
            {"item": "mekanism:alloy_reinforced", "count": 8, "weight": 5},
            {"item": "powah:crystal_niotic", "count": 4, "weight": 4},
            {"item": "mysticalagriculture:tertium_essence", "count": 16, "weight": 5},
            {"item": "apotheosis:gem_dust", "count": 16, "weight": 6},
            {"item": "minecraft:enchanted_golden_apple", "count": 1, "weight": 3},
        ],
    },
    {
        "key": "sac_legende",
        "title": T("Sac de la Légende", "Legend's Bag"),
        "icon": "minecraft:chest",
        "color": 0xFF5A4F,
        "text_color": SCARLET,
        "loot_size": 4,
        "rewards": [
            {"item": "minecraft:netherite_ingot", "count": 1, "weight": 6},
            {"item": "minecraft:nether_star", "count": 1, "weight": 2},
            {"item": "minecraft:diamond_block", "count": 3, "weight": 7},
            {"item": "minecraft:experience_bottle", "count": 64, "weight": 8},
            {"item": "minecraft:enchanted_golden_apple", "count": 2, "weight": 6},
            {"item": "minecraft:totem_of_undying", "count": 2, "weight": 5},
            {"item": "mysticalagriculture:supremium_essence", "count": 1, "weight": 4},
            {"item": "mekanism:alloy_atomic", "count": 8, "weight": 5},
            {"item": "behemothmoon:behemoth_shard", "count": 2, "weight": 4},
            {"item": "draconicevolution:draconium_ingot", "count": 8, "weight": 4},
            {"item": "minecraft:shulker_box", "count": 1, "weight": 4},
        ],
    },
]

# ======================================================================== G1 - Welcome

G1 = [
    {
        "key": "g1_bienvenue", "x": 0, "y": -0.6, "shape": "diamond", "size": 2.2, "bold": True,
        "images_top": [("banner_welcome", 224, 126)],
        "icon": "ftbquests:book",
        "title": T("Bienvenue dans Behemoon !", "Welcome to Behemoon!"),
        "subtitle": T("Commence ici", "Start here"),
        "desc": D([
            "Bienvenue dans Behemoon, un monde où certaines nuits, une lune se lève et change tout.",
            "",
            "Ces quêtes sont ton guide. Elles sont rangées en onglets, à gauche :",
            "§e• Comprendre§r : tout ce qu'il faut savoir, à lire quand tu veux.",
            "§e• Le chemin de la Lune§r : le fil rouge, un grand voyage en plusieurs actes.",
            "§e• Survivre§r : la soif, le froid, la cuisine. À lire en premier.",
            "§e• Dimensions§r : chaque monde avec son parcours, étape par étape.",
            "§e• Les autres§r : un onglet par mod, avec un dessin pour chaque recette et chaque construction.",
            "",
            "Rien n'est obligatoire et tout se fait dans l'ordre que tu veux. Coche cette quête, récupère ta récompense, puis lis les autres.",
        ], [
            "Welcome to Behemoon, a world where, on some nights, a moon rises and changes everything.",
            "",
            "These quests are your guide. They are sorted in tabs, on the left:",
            "§e• Understand§r: everything you need to know, to read whenever you like.",
            "§e• The Path to the Moon§r: the main thread, a great journey in several acts.",
            "§e• Surviving§r: thirst, cold, cooking. Read it first.",
            "§e• Dimensions§r: each world with its path, step by step.",
            "§e• The others§r: one tab per mod, with a drawing for each recipe and each structure.",
            "",
            "Nothing is mandatory and you can do things in any order. Tick this quest, claim your reward, then read the others.",
        ]),
        "tasks": [check(T("J'ai lu", "I've read it"))],
        "rewards": [xp(25), loot("sac_debutant")],
    },
    {
        "key": "g1_quetes", "x": 3.2, "y": 2.2, "color": VIOLET,
        "icon": "minecraft:writable_book",
        "title": T("Comment marchent les quêtes", "How quests work"),
        "desc": D([
            "Clique sur une quête pour l'ouvrir : ses §etâches§r sont à gauche, ses §erécompenses§r à droite.",
            "",
            "Une tâche « objet » se valide dès que l'objet est dans ton inventaire. Les autres se valident quand tu fais l'action : tuer, visiter, fabriquer, monter de palier…",
            "",
            "Les traits relient les quêtes : une quête verrouillée attend celle d'avant. Clique sur une récompense pour la récupérer.",
            "",
            "En multijoueur, les quêtes sont partagées par ton équipe (FTB Teams).",
        ], [
            "Click a quest to open it: its §etasks§r are on the left, its §erewards§r on the right.",
            "",
            "An \"item\" task completes as soon as the item is in your inventory. The others complete when you do the action: kill, visit, craft, reach a tier…",
            "",
            "Lines link quests together: a locked quest waits for the one before it. Click a reward to claim it.",
            "",
            "In multiplayer, quests are shared by your team (FTB Teams).",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g1_jei", "x": -5.6, "y": 2.2, "shot": "jei_recette",
        "icon": "minecraft:crafting_table",
        "title": T("Trouver une recette : JEI", "Finding a recipe: JEI"),
        "desc": D([
            "La liste d'objets à droite de ton inventaire, c'est §eJEI§r.",
            "",
            "Survole un objet et appuie sur §eR§r pour voir comment le fabriquer, sur §eU§r pour voir à quoi il sert.",
            "La barre de recherche en bas filtre la liste. Astuce : §e@create§r n'affiche que les objets de Create (marche avec chaque mod).",
            "",
            "Des onglets en plus t'aident :",
            "§e• Just Enough Resources§r : à quelle hauteur trouver chaque minerai, ce que lâche chaque créature.",
            "§e• Just Enough Professions§r : le bloc de travail de chaque métier de villageois.",
            "§e• Just Enough Breeding§r : la nourriture qui fait se reproduire chaque animal.",
            PB,
            "§bEn détail§r",
            "",
            "Un clic gauche sur un objet de la liste fait comme §eR§r, un clic droit comme §eU§r.",
            "Dans une recette, le bouton §e+§r remplit l'établi tout seul avec ce que tu as sur toi.",
            "Les flèches en haut d'une recette montrent les autres façons d'obtenir l'objet : four, Create, Mekanism, magie…",
            "",
            "Appuie sur §eA§r sur un objet pour le mettre en §efavori§r : il reste dans une liste à gauche de l'écran, pratique pour garder sous les yeux ce que tu prépares."
        ], [
            "The item list to the right of your inventory is §eJEI§r.",
            "",
            "Hover an item and press §eR§r to see how to make it, §eU§r to see what it's used for.",
            "The search bar at the bottom filters the list. Tip: §e@create§r shows only Create's items (works with every mod).",
            "",
            "Extra tabs help you:",
            "§e• Just Enough Resources§r: at which height each ore is found, what each creature drops.",
            "§e• Just Enough Professions§r: the workstation of each villager profession.",
            "§e• Just Enough Breeding§r: the food that makes each animal breed.",
            PB,
            "§bIn detail§r",
            "",
            "Left-clicking an item in the list works like §eR§r, right-clicking like §eU§r.",
            "In a recipe, the §e+§r button fills the crafting grid for you with what you carry.",
            "The arrows at the top of a recipe show the other ways to get the item: furnace, Create, Mekanism, magic…",
            "",
            "Press §eA§r on an item to §ebookmark§r it: it stays in a list on the left of the screen, handy to keep in sight what you're working on."
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g1_jade", "x": -3.2, "y": 2.2, "shot": "jade_monstre",
        "icon": "minecraft:spyglass",
        "title": T("Lire ce que tu regardes : Jade", "Reading what you look at: Jade"),
        "desc": D([
            "En haut de l'écran, §eJade§r décrit le bloc ou la créature que tu vises : son nom, le mod qui l'ajoute, sa vie…",
            "",
            "Sur les monstres, Behemoon ajoute leur §eniveau§r et leur §erésistance§r (tout est expliqué dans l'onglet « Les paliers »).",
            "",
            "Avant d'attaquer quelque chose que tu ne connais pas, regarde-le : Jade te dit à qui tu as affaire.",
            PB,
            "§bEn détail§r",
            "",
            "Jade ne sert pas qu'aux monstres. Sur un bloc, il indique l'outil qu'il faut pour le casser ; sur une culture, où en est sa pousse ; sur un four, ce qu'il cuit.",
            "Sur un animal, il montre s'il est adulte ; sur une créature apprivoisée, à qui elle appartient.",
            "",
            "Le réflexe à prendre : quand tu ne sais pas ce qu'est une chose, vise-la et lis le haut de l'écran, puis cherche son nom dans JEI."
        ], [
            "At the top of the screen, §eJade§r describes the block or creature you're aiming at: its name, the mod that adds it, its health…",
            "",
            "On monsters, Behemoon adds their §elevel§r and their §eresistance§r (everything is explained in the \"The Tiers\" tab).",
            "",
            "Before attacking something you don't know, look at it: Jade tells you what you're dealing with.",
            PB,
            "§bIn detail§r",
            "",
            "Jade isn't just for monsters. On a block, it shows which tool breaks it; on a crop, how far it has grown; on a furnace, what it's cooking.",
            "On an animal, it shows whether it's grown up; on a tamed creature, who owns it.",
            "",
            "The habit to pick up: when you don't know what something is, aim at it and read the top of the screen, then look its name up in JEI."
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g1_carte", "x": -5.6, "y": 4.4, "shot": "carte_monde",
        "icon": "minecraft:filled_map",
        "title": T("La carte et les repères", "The map and waypoints"),
        "desc": D([
            "La minicarte en haut de l'écran vient de §eXaero's Minimap§r.",
            "",
            "Appuie sur §eM§r pour ouvrir la carte du monde (§eXaero's World Map§r) : tout ce que tu as exploré y reste.",
            "Sur la carte, fais un §eclic droit§r pour créer un repère : ta base, un village, l'entrée d'une grotte rare… Les repères s'affichent ensuite dans le monde.",
            "",
            "Toutes les touches se changent dans Options > Contrôles.",
            PB,
            "§bEn détail§r",
            "",
            "Sous terre, la minicarte passe toute seule en vue des grottes.",
            "Les petits points autour de toi sont les créatures et les joueurs proches.",
            "",
            "Astuce : avant une longue expédition (une grotte d'Alex's Caves, une structure lointaine), crée un repère sur ta base. Tu retrouveras toujours le chemin."
        ], [
            "The minimap at the top of the screen comes from §eXaero's Minimap§r.",
            "",
            "Press §eM§r to open the world map (§eXaero's World Map§r): everything you've explored stays there.",
            "On the map, §eright-click§r to create a waypoint: your base, a village, the entrance of a rare cave… Waypoints then show up in the world.",
            "",
            "Every key can be changed in Options > Controls.",
            PB,
            "§bIn detail§r",
            "",
            "Underground, the minimap switches to a cave view on its own.",
            "The small dots around you are nearby creatures and players.",
            "",
            "Tip: before a long expedition (an Alex's Caves cave, a distant structure), set a waypoint on your base. You'll always find your way back."
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g1_waystones", "x": 5.6, "y": 2.2, "color": VIOLET, "shot": "waystone_menu",
        "icon": "waystones:waystone",
        "title": T("Voyager : les Waystones", "Travelling: Waystones"),
        "desc": D([
            "Les §eWaystones§r sont des pierres de téléportation, souvent au cœur des villages.",
            "",
            "Fais un clic droit sur une Waystone pour l'§eactiver§r. Depuis n'importe quelle Waystone, tu peux ensuite te téléporter vers toutes celles que tu as activées.",
            "Le voyage coûte un peu d'expérience selon la distance. Les §eparchemins de téléportation§r (Warp Scroll) et la §epierre de voyage§r (Warp Stone) permettent de partir de n'importe où.",
            PB,
            "§bEn détail§r",
            "",
            "Tu peux aussi fabriquer ta propre Waystone et lui donner un nom en la posant : idéal près de ta base.",
            "Les §eSharestones§r sont des pierres de couleur : toutes celles de la même couleur sont reliées entre elles. Parfait pour un réseau entre amis.",
            "La §eplaque de téléportation§r (Warp Plate) envoie celui qui marche dessus vers la plaque à laquelle elle est reliée.",
            "",
            "Les recettes sont dans JEI : §e@waystones§r."
        ], [
            "§eWaystones§r are teleportation stones, often at the heart of villages.",
            "",
            "Right-click a Waystone to §eactivate§r it. From any Waystone, you can then teleport to every one you've activated.",
            "Travelling costs a little experience depending on the distance. §eWarp Scrolls§r and the §eWarp Stone§r let you leave from anywhere.",
            PB,
            "§bIn detail§r",
            "",
            "You can also craft your own Waystone and name it when you place it: ideal near your base.",
            "§eSharestones§r are colored stones: all those of the same color are linked together. Perfect for a network between friends.",
            "The §eWarp Plate§r sends whoever steps on it to the plate it's linked to.",
            "",
            "Recipes are in JEI: §e@waystones§r."
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g1_tombe", "x": 3.2, "y": 4.4, "color": VIOLET, "shot": "tombe",
        "icon": "minecraft:skeleton_skull",
        "title": T("La mort n'est pas la fin", "Death is not the end"),
        "desc": D([
            "Quand tu meurs, une §etombe§r apparaît là où tu es tombé, avec toutes tes affaires (Simple Tomb). Personne d'autre ne peut l'ouvrir.",
            "",
            "Tu réapparais avec une §eclé§r qui indique où se trouve ta tombe.",
            "Pour tout récupérer, retourne à la tombe et §eaccroupis-toi dessus§r.",
            "",
            "Pense à créer un repère sur la carte avant d'y retourner.",
        ], [
            "When you die, a §etomb§r appears where you fell, holding all your belongings (Simple Tomb). Nobody else can open it.",
            "",
            "You respawn with a §ekey§r that shows where your tomb is.",
            "To get everything back, go back to the tomb and §esneak on it§r.",
            "",
            "Remember to create a waypoint on the map before heading back.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g1_livres", "x": -3.2, "y": 4.4, "shot": "ponder_create",
        "icon": "minecraft:book",
        "title": T("Les guides des mods", "The mods' own guides"),
        "desc": D([
            "Beaucoup de mods ont leur propre guide. En cas de doute, c'est la meilleure source :",
            "",
            "§e• Create§r : survole une pièce et maintiens §eW§r pour voir une animation qui l'explique (Ponder).",
            "§e• Applied Energistics 2§r : maintiens §eG§r sur un de ses objets pour ouvrir son guide.",
            "§e• Les livres§r : Ars Nouveau (Worn Notebook), Occultism (Dictionary of Spirits), Nature's Aura… JEI te montre leur recette.",
            "",
            "Et JEI reste ton meilleur ami : §eR§r et §eU§r sur n'importe quel objet.",
        ], [
            "Many mods have their own guide. When in doubt, it's the best source:",
            "",
            "§e• Create§r: hover a part and hold §eW§r to watch an animation that explains it (Ponder).",
            "§e• Applied Energistics 2§r: hold §eG§r over one of its items to open its guide.",
            "§e• Books§r: Ars Nouveau (Worn Notebook), Occultism (Dictionary of Spirits), Nature's Aura… JEI shows you their recipe.",
            "",
            "And JEI stays your best friend: §eR§r and §eU§r on any item.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g1_ensuite", "x": 5.6, "y": 4.4, "color": VIOLET,
        "icon": "minecraft:compass",
        "title": T("Et maintenant ?", "What now?"),
        "desc": D([
            "À lire ensuite :",
            "§e• « La Lune Béhémoth »§r, juste en dessous : ce monde, ses peuples, ce qui se trouve là-haut… et l'Almanach lunaire, à garder avec ce livre.",
            "§e• « Les paliers »§r : comment Behemoon devient plus dur, et ce que tu gagnes en progressant.",
            "§e• « Premiers pas »§r, dans Le chemin de la Lune : ta route de Débutant à Aventurier.",
            "",
            "Bonne chance. Et garde un œil sur le ciel la nuit.",
        ], [
            "Read next:",
            "§e• \"The Behemoth Moon\"§r, right below: this world, its peoples, what lies up there… and the Lunar Almanac, to keep with this book.",
            "§e• \"The Tiers\"§r: how Behemoon gets harder, and what you gain by progressing.",
            "§e• \"First Steps\"§r, in The Path to the Moon: your road from Beginner to Adventurer.",
            "",
            "Good luck. And keep an eye on the sky at night.",
        ]),
        "tasks": [check(T("C'est parti", "Let's go"))],
        "rewards": [xp(10)],
    },
]

# ======================================================================== G2 - Tiers

def tier_quest(key, x, deps, title, color, fr, en):
    return {
        "key": "g2_t_" + key, "x": x, "y": -3, "size": 1.6, "shape": "rsquare", "color": color,
        "bold": True, "icon": "tex:tier_" + key, "title": title, "shot": "menu_" + key,
        "desc": D(fr, en), "tasks": [check(T("Compris", "Got it"))], "rewards": [xp(10)],
    }


G2_TIERS = [
    tier_quest("debutant", -6.25, [], T("Débutant", "Beginner"), GREEN, [
        "§aTon point de départ.§r Tout le monde commence ici.",
        "",
        "§7• Monstres :§r niveaux 1 à 5, sans résistance.",
        "§7• Équipement :§r jusqu'au niveau du fer.",
        "§7• Compétences :§r jusqu'à 8.",
        "§7• Lunes :§r seulement les lunes classiques.",
        "",
        "§bPour passer Aventurier :§r 11 conditions. Elles sont toutes dans le chapitre « Premiers pas ».",
    ], [
        "§aYour starting point.§r Everybody begins here.",
        "",
        "§7• Monsters:§r levels 1 to 5, no resistance.",
        "§7• Gear:§r up to iron level.",
        "§7• Skills:§r up to 8.",
        "§7• Moons:§r classic moons only.",
        "",
        "§bTo become an Adventurer:§r 11 conditions. They're all in the \"First Steps\" chapter.",
    ]),
    tier_quest("aventurier", -3.75, ["g2_t_debutant"], T("Aventurier", "Adventurer"), SKY, [
        "§bLe monde s'ouvre.§r",
        "",
        "§7• Monstres :§r niveaux 6 à 15, jusqu'à 5 % de résistance.",
        "§7• Équipement :§r jusqu'au diamant.",
        "§7• Compétences :§r jusqu'à 16.",
        "",
        "§dPour passer Expert :§r 4 dimensions dont le Nether, une armure en diamant ou mieux, un équipement complet enchanté, un avion, un rottweiler, 50 poissons dans l'Overworld et 10 dans la lave du Nether, 500 monstres, un golem en or, une créature de Hedge's Bestiary apprivoisée.",
        "",
        "§dEt aussi :§r un rituel d'Occultism, un nid de dragon, 50 illageois, 5 structures océaniques, un capitaine pirate, une arme de Create, un mutant, un grimoire d'Ars Nouveau, un stockage Refined Storage et la barre d'un navire pirate.",
    ], [
        "§bThe world opens up.§r",
        "",
        "§7• Monsters:§r levels 6 to 15, up to 5% resistance.",
        "§7• Gear:§r up to diamond.",
        "§7• Skills:§r up to 16.",
        "",
        "§dTo become an Expert:§r 4 dimensions including the Nether, diamond armor or better, a fully enchanted set of gear, an aircraft, a rottweiler, 50 fish in the Overworld and 10 in Nether lava, 500 monsters, a gold golem, a tamed Hedge's Bestiary creature.",
        "",
        "§dAnd also:§r an Occultism ritual, a dragon's nest, 50 illagers, 5 ocean structures, a pirate captain, a Create weapon, a mutant, an Ars Nouveau spell book, a Refined Storage system and the helm of a pirate ship.",
    ]),
    tier_quest("expert", -1.25, ["g2_t_aventurier"], T("Expert", "Expert"), MAGENTA, [
        "§dLes lunes se réveillent.§r",
        "",
        "§7• Monstres :§r niveaux 16 à 20, 5 à 10 % de résistance.",
        "§7• Boss :§r +15 % de vie et de dégâts.",
        "§7• Équipement :§r jusqu'à la Netherite. §7Compétences :§r jusqu'à 24.",
        "§7• Lunes :§r les super lunes et la §5Lune Béhémoth§r peuvent se lever quand un Expert est connecté.",
        "§7• Pirates :§r ceux qui t'en veulent commencent leurs §eraids§r (Thieves of the Tides).",
        "",
        "§6Pour passer Maître :§r armures Netherite et Imperium, un masque Kitsune ou Oni, survivre à une Lune Béhémoth, 1 000 monstres, un villageois Maître, un golem de diamant, un cristal Spirited, 2 abeilles Productive Bees, un raid gagné, une éolienne, un Murk, un échange avec un nain, un Soul Extractor. Puis l'End s'ouvre : l'Ender Dragon est la dernière marche.",
        "",
        "§6Et aussi :§r survivre au raid pirate le plus fort, tuer le Warden et un creeper mutant, 3 grottes d'Alex's Caves, une Explorer's Compass, un planeur de Sky Lands, 5 modèles de données (Hostile Neural Networks) et un Digital Miner.",
    ], [
        "§dThe moons awaken.§r",
        "",
        "§7• Monsters:§r levels 16 to 20, 5 to 10% resistance.",
        "§7• Bosses:§r +15% health and damage.",
        "§7• Gear:§r up to Netherite. §7Skills:§r up to 24.",
        "§7• Moons:§r super moons and the §5Behemoth Moon§r can rise when an Expert is online.",
        "§7• Pirates:§r those who hold a grudge start their §eraids§r (Thieves of the Tides).",
        "",
        "§6To become a Master:§r Netherite and Imperium armor, a Kitsune or Oni mask, survive a Behemoth Moon, 1,000 monsters, a Master villager, a diamond golem, a Spirited crystal, 2 Productive Bees, a won raid, a wind turbine, a Murk, a trade with a dwarf, a Soul Extractor. Then the End opens: the Ender Dragon is the last step.",
        "",
        "§6And also:§r survive the strongest pirate raid, kill the Warden and a mutant creeper, 3 Alex's Caves caves, an Explorer's Compass, a Sky Lands glider, 5 data models (Hostile Neural Networks) and a Digital Miner.",
    ]),
    tier_quest("maitre", 1.25, ["g2_t_expert"], T("Maître", "Master"), GOLD, [
        "§6Plus rien ne t'est interdit.§r",
        "",
        "§7• Monstres :§r niveaux 21 à 30, 10 à 20 % de résistance.",
        "§7• Boss :§r +30 % de vie et de dégâts.",
        "§7• Équipement :§r tout. §7Compétences :§r jusqu'à 32.",
        "§7• Golden Warden :§r son sceau te répond enfin.",
        "",
        "§cPour passer Légende :§r les grands boss (Wither, 3 boss de Cataclysm, un de BOMD, un dragon d'Ice and Fire, un de Saint's Dragons, l'Hydre), toutes les dimensions, le Phare météore, une pièce d'armure Béhémoth, un golem de Netherite, le Supremium, 2 000 monstres, une caméra SecurityCraft, un set Ars Nouveau, un réseau ME, une armure en Enderite, et commercer avec chaque métier de villageois.",
        "",
        "§cEt aussi :§r le Golden Warden, 2 boss de Goety, la Monstruosité de redstone, 3 serviteurs, un Varasuchus, un rottweiler à 100 victimes, une usine de broyage avancée, une armure de Samurai Dynasty, 10 simulations de monstres et un réacteur draconique.",
    ], [
        "§6Nothing is off limits anymore.§r",
        "",
        "§7• Monsters:§r levels 21 to 30, 10 to 20% resistance.",
        "§7• Bosses:§r +30% health and damage.",
        "§7• Gear:§r everything. §7Skills:§r up to 32.",
        "§7• Golden Warden:§r its seal answers you at last.",
        "",
        "§cTo become a Legend:§r the great bosses (Wither, 3 Cataclysm bosses, a BOMD boss, an Ice and Fire dragon, a Saint's Dragons dragon, the Hydra), every dimension, the Meteor Beacon, a piece of Behemoth armor, a Netherite golem, Supremium, 2,000 monsters, a SecurityCraft camera, an Ars Nouveau set, an ME network, Enderite armor, and trading with every villager profession.",
        "",
        "§cAnd also:§r the Golden Warden, 2 Goety bosses, the Redstone Monstrosity, 3 servants, a Varasuchus, a rottweiler with 100 kills, an Advanced Crushing Factory, Samurai Dynasty armor, 10 mob simulations and a Draconic Reactor.",
    ]),
    tier_quest("legende", 3.75, ["g2_t_maitre"], T("Légende", "Legend"), SCARLET, [
        "§cTu as fini Behemoon.§r",
        "",
        "§7• Monstres :§r niveaux 31 à 40, 20 à 30 % de résistance.",
        "§7• Boss :§r +80 % de vie et de dégâts, 20 % de résistance.",
        "",
        "Le monde entier te connaît. Mais là-haut, la Lune attend toujours…",
    ], [
        "§cYou have finished Behemoon.§r",
        "",
        "§7• Monsters:§r levels 31 to 40, 20 to 30% resistance.",
        "§7• Bosses:§r +80% health and damage, 20% resistance.",
        "",
        "The whole world knows your name. But up there, the Moon is still waiting…",
    ]),
]


G2 = [
    {
        "key": "g2_paliers", "x": 0, "y": -6.2, "shape": "diamond", "size": 2.2, "bold": True,
        "icon": "minecraft:nether_star",
        "title": T("Qu'est-ce qu'un palier ?", "What is a tier?"),
        "subtitle": T("Le cœur de Behemoon", "The heart of Behemoon"),
        "desc": D([
            "Dans Behemoon, ta progression se mesure en §epaliers§r : §aDébutant§r, §bAventurier§r, §dExpert§r, §6Maître§r, §cLégende§r… et deux autres, là-haut.",
            "",
            "Ton palier décide de la force des monstres autour de toi, de l'équipement que tu peux porter et de jusqu'où tu peux pousser tes compétences.",
            "",
            "Tout le monde commence §aDébutant§r. Atteindre §cLégende§r, c'est finir le pack.",
        ], [
            "In Behemoon, your progress is measured in §etiers§r: §aBeginner§r, §bAdventurer§r, §dExpert§r, §6Master§r, §cLegend§r… and two more, up there.",
            "",
            "Your tier decides how strong the monsters around you are, which gear you can wear and how far you can push your skills.",
            "",
            "Everybody starts as a §aBeginner§r. Reaching §cLegend§r means finishing the pack.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(25)],
    },
    {
        "key": "g2_menu", "x": -6, "y": 0.5, "shot": "menu_aventurier",
        "icon": "minecraft:compass",
        "title": T("Le menu des paliers : touche P", "The tier menu: P key"),
        "desc": D([
            "Appuie sur §eP§r : le menu s'ouvre sur ton palier actuel. Les flèches §e← →§r montrent les autres.",
            "",
            "Chaque page liste les §econditions§r à remplir, avec une barre de progression. Le bouton §e?§r donne l'aide détaillée.",
            "Quand une condition se remplit, un message s'affiche au-dessus de ta barre d'objets.",
            "",
            "Quand tout est rempli, c'est §etoi§r qui choisis le moment de monter, depuis ce menu.",
        ], [
            "Press §eP§r: the menu opens on your current tier. The §e← →§r arrows show the others.",
            "",
            "Each page lists the §econditions§r to meet, with a progress bar. The §e?§r button gives the detailed help.",
            "When a condition gets met, a message shows above your hotbar.",
            "",
            "Once everything is met, §eyou§r choose when to move up, from this menu.",
        ]),
        "tasks": [check(T("J'ai ouvert le menu P", "I opened the P menu"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g2_conditions", "x": -3, "y": 0.5,
        "icon": "minecraft:writable_book",
        "title": T("Les conditions", "The conditions"),
        "desc": D([
            "Les conditions se remplissent §edans l'ordre que tu veux§r, et tout compte dès le premier jour : un monstre tué au début compte aussi pour les paliers suivants.",
            "",
            "Le chapitre §e« Le chemin de la Lune »§r reprend ces conditions en quêtes, avec des conseils pour chacune : elles se cochent en même temps que dans le menu P.",
        ], [
            "Conditions can be met §ein any order§r, and everything counts from day one: a monster killed early on also counts for the next tiers.",
            "",
            "The §e\"The Path to the Moon\"§r chapter turns these conditions into quests, with advice for each one: they tick at the same time as in the P menu.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g2_monstres", "x": -6, "y": 2.7, "color": SCARLET, "shot": "jade_niveau",
        "icon": "minecraft:zombie_head",
        "title": T("Le niveau des monstres", "Monster levels"),
        "desc": D([
            "Chaque monstre reçoit un §eniveau§r selon le palier du joueur le plus proche. Plus il est haut, plus le monstre a de vie, frappe fort… et donne d'expérience (+3 % par niveau).",
            "",
            "§aDébutant§7 : niveaux 1 à 5",
            "§bAventurier§7 : niveaux 6 à 15",
            "§dExpert§7 : niveaux 16 à 20",
            "§6Maître§7 : niveaux 21 à 30",
            "§cLégende§7 : niveaux 31 à 40",
            "",
            "Dès Aventurier, les monstres gagnent aussi une §erésistance§r : une part des dégâts qu'ils reçoivent est annulée (jusqu'à 30 % en Légende). Jade affiche les deux, par exemple « Niveau 12 • Résistance 3 % ».",
        ], [
            "Every monster gets a §elevel§r based on the tier of the nearest player. The higher it is, the more health the monster has, the harder it hits… and the more experience it gives (+3% per level).",
            "",
            "§aBeginner§7: levels 1 to 5",
            "§bAdventurer§7: levels 6 to 15",
            "§dExpert§7: levels 16 to 20",
            "§6Master§7: levels 21 to 30",
            "§cLegend§7: levels 31 to 40",
            "",
            "From Adventurer on, monsters also gain a §eresistance§r: part of the damage they take is cancelled (up to 30% at Legend). Jade shows both, for example \"Level 12 • Resistance 3%\".",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g2_boss", "x": -3, "y": 2.7, "color": SCARLET,
        "icon": "minecraft:wither_skeleton_skull",
        "title": T("Les boss renforcés", "Empowered bosses"),
        "desc": D([
            "Les boss (Wither, gardiens de Cataclysm, dragons, Hydre…) n'ont pas de niveau : ils deviennent §eplus forts selon le palier le plus haut§r présent à moins de 128 blocs.",
            "",
            "§dExpert§7 : +15 % de vie et de dégâts, 5 % de résistance",
            "§6Maître§7 : +30 %, 10 % de résistance",
            "§cLégende§7 : +80 %, 20 % de résistance",
            "",
            "À plusieurs, chaque joueur en plus donne §e+25 %§r de vie au boss. Jade l'indique : « Boss renforcé ».",
        ], [
            "Bosses (Wither, Cataclysm guardians, dragons, Hydra…) have no level: they get §estronger based on the highest tier§r within 128 blocks.",
            "",
            "§dExpert§7: +15% health and damage, 5% resistance",
            "§6Master§7: +30%, 10% resistance",
            "§cLegend§7: +80%, 20% resistance",
            "",
            "In a group, each extra player gives the boss §e+25%§r health. Jade shows it: \"Empowered boss\".",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g2_equipement", "x": 3, "y": 2.7, "color": TURQUOISE, "shot": "palier_requis",
        "icon": "minecraft:iron_chestplate",
        "title": T("L'équipement réservé", "Restricted gear"),
        "desc": D([
            "Une armure ou une arme trop puissante pour ton palier est §everrouillée§r : tu ne peux pas l'équiper, et son info-bulle affiche « Palier requis ».",
            "",
            "En gros : §aDébutant§r jusqu'au niveau du fer, §bAventurier§r jusqu'au diamant, §dExpert§r jusqu'à la Netherite, §6Maître§r et §cLégende§r : tout.",
            "",
            "Just Leveling ajoute ses propres exigences de compétence : il faut avoir §eles deux§r.",
            "Bonne nouvelle : un objet demandé par une condition se débloque un palier plus tôt, pour que tu puisses le porter au moment où on te le demande.",
        ], [
            "Armor or a weapon too powerful for your tier is §elocked§r: you can't equip it, and its tooltip shows \"Required tier\".",
            "",
            "Roughly: §aBeginner§r up to iron level, §bAdventurer§r up to diamond, §dExpert§r up to Netherite, §6Master§r and §cLegend§r: everything.",
            "",
            "Just Leveling adds its own skill requirements: you need §eboth§r.",
            "Good news: an item asked for by a condition unlocks one tier earlier, so you can wear it when it's asked of you.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g2_competences", "x": 6, "y": 2.7, "color": TURQUOISE,
        "icon": "minecraft:experience_bottle",
        "title": T("Le plafond des compétences", "The skill cap"),
        "desc": D([
            "Avec §eJust Leveling§r, tu dépenses ton expérience pour monter des compétences : force, défense, magie…",
            "",
            "Ton palier fixe le niveau maximum de chaque compétence : §a8§r en Débutant, §b16§r en Aventurier, §d24§r en Expert, §632§r en Maître et en Légende.",
            "",
            "L'expérience sert aussi à enchanter (Apotheosis) : choisis bien où la dépenser.",
        ], [
            "With §eJust Leveling§r, you spend your experience to raise skills: strength, defense, magic…",
            "",
            "Your tier sets the maximum level of every skill: §a8§r as a Beginner, §b16§r as an Adventurer, §d24§r as an Expert, §632§r as a Master and a Legend.",
            "",
            "Experience is also used for enchanting (Apotheosis): choose wisely where to spend it.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g2_logo", "x": 0, "y": 0.5, "shot": "logos_tab",
        "icon": "minecraft:name_tag",
        "title": T("Ton logo de palier", "Your tier badge"),
        "desc": D([
            "Un petit logo devant ton pseudo montre ton palier à tout le monde : dans le chat, dans la liste des joueurs (Tab) et au-dessus de ta tête.",
            "",
            "§aPousse§r : Débutant. §bÉtoile§r : Aventurier. §dBouclier§r : Expert. §6Couronne§r : Maître. §cLune§r : Légende.",
            "",
            "Et chaque montée de palier a sa propre fanfare.",
        ], [
            "A small badge in front of your name shows your tier to everyone: in the chat, in the player list (Tab) and above your head.",
            "",
            "§aSprout§r: Beginner. §bStar§r: Adventurer. §dShield§r: Expert. §6Crown§r: Master. §cMoon§r: Legend.",
            "",
            "And every tier promotion has its own fanfare.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g2_lunes", "x": 0, "y": 2.7, "color": SCARLET,
        "icon": "minecraft:clock",
        "title": T("Les lunes", "The moons"),
        "desc": D([
            "Certaines nuits, la lune change (Enhanced Celestials) : lune de sang, lune bleue, lune des moissons… et la plus redoutable, la §5Lune Béhémoth§r.",
            "",
            "Les lunes les plus dangereuses (les « super » lunes et la Lune Béhémoth) ne se lèvent que si un joueur §dExpert§r ou plus est connecté. Même là, elles ne font rien apparaître autour d'un joueur qui n'est pas encore Expert, et leurs sceaux restent bloqués avant Expert.",
            "",
            "Survivre à une Lune Béhémoth est une condition de §6Maître§r.",
        ], [
            "On some nights, the moon changes (Enhanced Celestials): blood moon, blue moon, harvest moon… and the most fearsome of all, the §5Behemoth Moon§r.",
            "",
            "The most dangerous moons (the \"super\" moons and the Behemoth Moon) only rise if an §dExpert§r or higher player is online. Even then, they spawn nothing around a player who isn't Expert yet, and their seals stay locked before Expert.",
            "",
            "Surviving a Behemoth Moon is a §6Master§r condition.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g2_end", "x": 6, "y": 0.5,
        "icon": "minecraft:ender_eye",
        "title": T("La porte de l'End", "The End's door"),
        "desc": D([
            "Toutes les dimensions sont ouvertes dès le début, sauf l'§eEnd§r.",
            "",
            "Il s'ouvre quand tu as rempli §etoutes les autres conditions de Maître§r. Tuer l'Ender Dragon devient alors la dernière : c'est elle qui te fait passer §6Maître§r.",
        ], [
            "Every dimension is open from the start, except §ethe End§r.",
            "",
            "It opens once you've met §eall the other Master conditions§r. Killing the Ender Dragon then becomes the last one: it's what makes you a §6Master§r.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g2_plusieurs", "x": 3, "y": 0.5,
        "icon": "minecraft:player_head",
        "title": T("À plusieurs", "Playing together"),
        "desc": D([
            "Chaque joueur a §eson propre palier§r. Les monstres sauvages prennent le palier du joueur le plus proche : un Débutant qui suit un Expert affronte des monstres d'Expert.",
            "",
            "Les créatures qui t'appartiennent (recrues, animaux apprivoisés) prennent §eton§r palier.",
            "",
            "Les quêtes, elles, sont partagées par toute ton équipe FTB Teams.",
        ], [
            "Every player has §etheir own tier§r. Wild monsters take the tier of the nearest player: a Beginner following an Expert faces Expert monsters.",
            "",
            "Creatures that belong to you (recruits, tamed animals) take §eyour§r tier.",
            "",
            "Quests, on the other hand, are shared by your whole FTB Teams team.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "g2_mystere", "x": 6.25, "y": -3, "shape": "hexagon", "size": 1.6, "color": VIOLET, "shot": "menu_mystere",
        "icon": "tex:tier_mystere",
        "title": T("Ascendant", "Ascendant"),
        "desc": D([
            "Après Légende vient §dAscendant§r : les plus grandes épreuves de ce monde (Ignivorus, un dragon de stade 5 à tuer et un autre à chevaucher, 10 Grands Corsaires, 10 raids, 10 000 récoltes…) dans l'ordre que tu veux. La toute dernière : tes premiers pas sur Béhémoon. Avant d'avoir fini les autres, la lumière de l'autel sélénien te repousse.",
            "",
            "Au-delà, un dernier palier attend : §6Héros astral§r. Il se gagne sur Béhémoon : ses peuples, ses créatures, ses poissons, la Légion et ses deux bras, puis Khar'Zuul, le Cœur Noir.",
        ], [
            "After Legend comes §dAscendant§r: the greatest trials of this world (Ignivorus, a stage 5 dragon to kill and another to ride, 10 Grand Corsairs, 10 raids, 10,000 crops…) in any order. The very last one: your first steps on Behemoon. Until the others are done, the light of the Selenian altar pushes you back.",
            "",
            "Beyond it, one last tier waits: §6Astral Hero§r. It is won on Behemoon: its peoples, its creatures, its fish, the Legion and its two arms, then Khar'Zuul, the Black Heart.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
]


# ======================================================================== LUNE - lore and the final goal (stays vague on purpose)

PB = "{@pagebreak}"

LUNE = [
    {
        "key": "lune_blessure", "x": 0, "y": -4.2, "shape": "diamond", "size": 2.4, "bold": True,
        "icon": "tex:crescent",
        "title": T("Une blessure dans le ciel", "A wound in the sky"),
        "subtitle": T("Ce que racontent les anciens", "What the elders tell"),
        "desc": D([
            "§oCe monde n'a pas toujours eu peur de la nuit.§r",
            "",
            "Les anciens parlent d'un temps où la lune n'était qu'une lune. Puis, une nuit, quelque chose s'est ouvert là-haut, et personne n'a su le refermer.",
            "",
            "Depuis, certaines nuits, elle saigne de violet. Ce qui dort sous la terre et au fond des mers remonte alors pour jouer.",
            "On l'appelle la §5Lune Béhémoth§r.",
            PB,
            "Personne ne sait ce qu'elle veut. Ceux qui sont partis la chercher ne sont jamais revenus le dire.",
            "",
            "Pourtant, chaque Lune Béhémoth laisse derrière elle des §déclats§r tombés du ciel… et un §eJour Heureux§r, comme si le ciel s'excusait.",
            "",
            "§7Lis les quêtes de cet onglet dans l'ordre que tu veux. Rien n'y est obligatoire, mais tout y compte.",
        ], [
            "§oThis world was not always afraid of the night.§r",
            "",
            "The elders speak of a time when the moon was just a moon. Then, one night, something opened up there, and no one could close it again.",
            "",
            "Since then, on some nights, it bleeds violet. Whatever sleeps beneath the earth and at the bottom of the seas then rises to play.",
            "They call it the §5Behemoth Moon§r.",
            PB,
            "No one knows what it wants. Those who went looking for it never came back to tell.",
            "",
            "And yet, every Behemoth Moon leaves behind §dshards§r fallen from the sky… and a §eHappy Day§r, as if the sky were apologizing.",
            "",
            "§7Read the quests of this tab in any order. Nothing here is mandatory, but everything matters.",
        ]),
        "tasks": [check(T("Je lève les yeux", "I look up"))],
        "rewards": [xp(25)],
    },
    {
        "key": "lune_aube", "x": -7.5, "y": -4.2, "size": 1.6, "shape": "hexagon", "color": TURQUOISE,
        "icon": "tex:sun_ring",
        "title": T("Le Grand Gardien", "The Great Guardian"),
        "desc": D([
            "Quand le jour se lève, certains disent voir une silhouette immense au bord du ciel : couronnée, un bâton à la main, entourée d'un anneau de lumière. On l'appelle le §bGrand Gardien§r.",
            "",
            "Elle ne parle pas. Elle §bveille§r.",
            "",
            "Les Séléniens la saluent chaque matin. Ils ne disent pas pourquoi.",
        ], [
            "When day breaks, some claim to see an immense figure at the edge of the sky: crowned, a staff in hand, circled by a ring of light. They call it the §bGreat Guardian§r.",
            "",
            "It does not speak. It §bwatches§r.",
            "",
            "The Selenians greet it every morning. They won't say why.",
        ]),
        "tasks": [check(T("J'ai compris", "I understand"))],
        "rewards": [xp(10)],
    },
    {
        "key": "lune_crepuscule", "x": 7.5, "y": -4.2, "size": 1.6, "shape": "hexagon", "color": SCARLET,
        "icon": "tex:eclipse",
        "title": T("Le Chef des Légions", "The Chief of the Legions"),
        "desc": D([
            "À l'autre bout du ciel, quand le soleil meurt, une autre silhouette se dresse : cornue, couverte de pointes, le visage noyé dans une §céclipse§r. On l'appelle le §cChef des Légions§r.",
            "",
            "Ses yeux ne quittent jamais la Lune.",
            "",
            "La Légion Écarlate jure qu'elle lui répond. Peut-être est-ce l'inverse.",
        ], [
            "At the other end of the sky, when the sun dies, another figure rises: horned, covered in spikes, its face drowned in an §ceclipse§r. They call it the §cChief of the Legions§r.",
            "",
            "Its eyes never leave the Moon.",
            "",
            "The Scarlet Legion swears it answers to them. Perhaps it's the other way around.",
        ]),
        "tasks": [check(T("J'ai compris", "I understand"))],
        "rewards": [xp(10)],
    },
    {
        "key": "lune_seleniens", "x": -4.5, "y": -0.6, "size": 1.5, "color": TURQUOISE,
        "icon": "tex:q_seleniens",
        "title": T("Les Séléniens", "The Selenians"),
        "desc": D([
            "Là où l'eau est calme et la lumière douce vivent les §bSéléniens§r : jardins, temples blancs, bassins clairs.",
            "",
            "On dit qu'ils sont les plus anciens, et qu'ils se souviennent de la lune d'avant.",
            "Ils accueillent les voyageurs. Ils posent peu de questions… et répondent à encore moins.",
        ], [
            "Where water is calm and light is gentle live the §bSelenians§r: gardens, white temples, clear pools.",
            "",
            "They are said to be the oldest, and to remember the moon from before.",
            "They welcome travellers. They ask few questions… and answer even fewer.",
        ]),
        "tasks": [check(T("J'ai compris", "I understand"))],
        "rewards": [xp(10)],
    },
    {
        "key": "lune_croissant", "x": 0, "y": -0.6, "size": 1.5, "color": VIOLET,
        "icon": "behemothmoon:behemoth_shard",
        "title": T("Le Peuple du Croissant", "The Crescent People"),
        "desc": D([
            "Entre les deux, sur des terres de pierre violette, campe le §5Peuple du Croissant§r.",
            "",
            "Leurs bannières portent le croissant, et leurs champs sont des champs de bataille. Ici, on se mesure sous la lune, et les tombes sont nombreuses.",
            "",
            "Ils ne choisissent aucun camp. Ou ils n'ont pas encore choisi.",
        ], [
            "Between the two, on lands of violet stone, camps the §5Crescent People§r.",
            "",
            "Their banners bear the crescent, and their fields are battlefields. Here, people test themselves under the moon, and graves are many.",
            "",
            "They take no side. Or they haven't chosen yet.",
        ]),
        "tasks": [check(T("J'ai compris", "I understand"))],
        "rewards": [xp(10)],
    },
    {
        "key": "lune_legion", "x": 4.5, "y": -0.6, "size": 1.5, "color": SCARLET,
        "icon": "tex:q_legion",
        "title": T("La Légion Écarlate", "The Scarlet Legion"),
        "desc": D([
            "Plus loin, là où la terre brûle, se dressent les forteresses de la §cLégion Écarlate§r : cendres, remparts noirs et guerriers qui ne dorment jamais.",
            "",
            "La Légion n'oublie rien et ne pardonne pas davantage.",
            "Elle dit vouloir la Lune. Elle ne dit pas pour quoi faire.",
        ], [
            "Further on, where the earth burns, rise the fortresses of the §cScarlet Legion§r: ashes, black ramparts and warriors who never sleep.",
            "",
            "The Legion forgets nothing and forgives even less.",
            "It says it wants the Moon. It doesn't say what for.",
        ]),
        "tasks": [check(T("J'ai compris", "I understand"))],
        "rewards": [xp(10)],
    },
    # ---- the almanac and the moons (gold frame)
    {
        "key": "lune_almanach", "x": -1.6, "y": 3.2, "size": 1.8, "shape": "rsquare", "bold": True, "color": GOLD,
        "icon": "behemothmoon:lunar_almanac",
        "title": T("L'Almanach lunaire", "The Lunar Almanac"),
        "subtitle": T("À garder avec ce livre", "Keep it with this book"),
        "desc": D([
            "Ce livre de quêtes est ton §eguide§r : il te dit quoi faire et comment.",
            "L'§6Almanach lunaire§r est ta §emémoire du ciel§r : il te dit §oquand§r. Garde les deux sur toi.",
            "",
            "Il se fabrique dès le début : un livre, une longue-vue, une horloge, deux améthystes, deux poches d'encre lumineuse, et de l'or (ou des plaques de laiton de Create). Le détail est dans JEI.",
            PB,
            "Fais un clic droit pour le lire. Ses chapitres :",
            "§6• Ce soir§r : la lune de cette nuit, et combien de temps elle dure.",
            "§6• Calendrier§r : les lunes à venir et passées, jour par jour.",
            "§6• Codex des lunes§r : ce que fait chaque lune, ses dons et ses malédictions, et à quelle fréquence elle vient.",
            "§6• Et le reste§r : tout ce qui touche à la Lune Béhémoth.",
            "",
            "Quand la prochaine §5Lune Béhémoth§r approche, c'est là que tu l'apprendras en premier.",
        ], [
            "This quest book is your §eguide§r: it tells you what to do and how.",
            "The §6Lunar Almanac§r is your §ememory of the sky§r: it tells you §owhen§r. Keep both on you.",
            "",
            "It can be crafted from the start: a book, a spyglass, a clock, two amethyst shards, two glow ink sacs, and gold (or Create brass sheets). The details are in JEI.",
            PB,
            "Right-click to read it. Its chapters:",
            "§6• Tonight§r: tonight's moon, and how long it lasts.",
            "§6• Calendar§r: upcoming and past moons, day by day.",
            "§6• Moon Codex§r: what each moon does, its gifts and curses, and how often it comes.",
            "§6• And the rest§r: everything about the Behemoth Moon.",
            "",
            "When the next §5Behemoth Moon§r draws near, this is where you'll learn it first.",
        ]),
        "tasks": [have("behemothmoon:lunar_almanac")],
        "rewards": [xp(50)],
        "min_width": 340,
    },
    {
        "key": "lune_lunes", "x": 1.6, "y": 3.2, "size": 1.4, "color": GOLD,
        "icon": "minecraft:clock",
        "title": T("Les lunes", "The moons"),
        "desc": D([
            "Chaque nuit, le ciel jette les dés. La plupart des nuits sont ordinaires. Les autres :",
            "",
            "§c• Lune de sang§r : bien plus de monstres, qui apparaissent même à la surface, et impossible de dormir.",
            "§9• Lune bleue§r : la chance. Le butin est meilleur.",
            "§6• Lune des moissons§r : les cultures poussent plus vite.",
            "§d• Les super lunes§r : les mêmes, en bien plus fort.",
            "§5• La Lune Béhémoth§r : impossible de dormir, les monstres ordinaires disparaissent… et les colosses sortent. En mer, les abysses répondent.",
            "",
            "Le Codex de l'Almanach donne les détails exacts de chacune.",
        ], [
            "Every night, the sky rolls the dice. Most nights are ordinary. The others:",
            "",
            "§c• Blood moon§r: far more monsters, spawning even on the surface, and no sleeping.",
            "§9• Blue moon§r: luck. Loot is better.",
            "§6• Harvest moon§r: crops grow faster.",
            "§d• Super moons§r: the same, much stronger.",
            "§5• The Behemoth Moon§r: no sleeping, ordinary monsters vanish… and the colossi come out. At sea, the abyss answers.",
            "",
            "The Almanac's Codex gives the exact details of each.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    # ---- the goal
    {
        "key": "lune_but", "x": 0, "y": 6.6, "shape": "hexagon", "size": 2.2, "bold": True, "color": VIOLET,
        "icon": "tex:tier_mystere",
        "title": T("Ce qui t'attend là-haut", "What awaits you up there"),
        "subtitle": T("Le but de Behemoon", "The goal of Behemoon"),
        "desc": D([
            "Les éclats de Béhémoth ne tombent pas par hasard. Le §dPhare météore§r, l'armure de Béhémoth, les sceaux… tout ramène là-haut.",
            "",
            "On murmure qu'un jour, un passage s'ouvrira vers la §5Lune elle-même§r.",
            PB,
            "Pour le franchir, il faudra tout ce que ce monde peut offrir : la magie et la machine, les bêtes et les dieux, l'or des nains et le feu des dragons.",
            "",
            "C'est pour ça que chaque mod compte, et que chaque palier te rapproche de la Lune.",
            "",
            "§5Les deux derniers paliers se gagnent là-bas.",
        ], [
            "Behemoth shards don't fall by chance. The §dMeteor Beacon§r, Behemoth armor, the seals… everything leads back up there.",
            "",
            "Some whisper that one day, a passage will open to the §5Moon itself§r.",
            PB,
            "To cross it, you'll need everything this world can offer: magic and machine, beasts and gods, dwarven gold and dragon fire.",
            "",
            "That's why every mod matters, and why every tier brings you closer to the Moon.",
            "",
            "§5The last two tiers are earned up there.",
        ]),
        "tasks": [check(T("Un jour…", "One day…"))],
        "rewards": [xp(25)],
    },
]

# ======================================================================== P0 - Beginner -> Adventurer

CONDITION_FR = "§6Condition d'Aventurier.§r "
CONDITION_EN = "§6Adventurer condition.§r "

P0 = [
    {
        "key": "p0_depart", "x": -8.2, "y": 0, "shape": "diamond", "size": 2.0, "bold": True,
        "icon": "tex:tier_debutant",
        "title": T("Premiers pas", "First steps"),
        "subtitle": T("De Débutant à Aventurier", "From Beginner to Adventurer"),
        "desc": D([
            "Ce chapitre te mène de §aDébutant§r à §bAventurier§r.",
            "",
            "Le cadre §6doré§r, à droite, contient les §6conditions du palier§r : elles se cochent en même temps que dans le menu §eP§r. Le cadre vert, à gauche, rassemble des conseils pour bien démarrer.",
            "",
            "Tout se fait dans l'ordre que tu veux.",
        ], [
            "This chapter takes you from §aBeginner§r to §bAdventurer§r.",
            "",
            "The §6golden§r frame, on the right, holds the §6tier's conditions§r: they tick at the same time as in the §eP§r menu. The green frame, on the left, gathers tips to get started.",
            "",
            "Do everything in any order you like.",
        ]),
        "tasks": [check(T("C'est parti", "Let's go"))],
        "rewards": [xp(10)],
    },
    # ---- getting started (left)
    {
        "key": "p0_etabli", "x": -5.6, "y": -2,
        "icon": "minecraft:crafting_table",
        "title": T("Le bois et l'établi", "Wood and a crafting table"),
        "desc": D([
            "Coupe du bois et fabrique un §eétabli§r.",
            "",
            "Tu ne sais pas fabriquer quelque chose ? Survole-le dans JEI et appuie sur §eR§r.",
        ], [
            "Chop some wood and craft a §ecrafting table§r.",
            "",
            "Don't know how to make something? Hover it in JEI and press §eR§r.",
        ]),
        "tasks": [have("minecraft:crafting_table")],
        "rewards": [xp(10)],
    },
    {
        "key": "p0_pierre", "x": -3.6, "y": -2,
        "icon": "minecraft:stone_pickaxe",
        "title": T("Des outils de pierre", "Stone tools"),
        "desc": D([
            "Une §epioche en pierre§r pour descendre chercher du fer.",
            "",
            "Just Enough Resources (onglet de JEI sur un minerai) te dit à quelle hauteur creuser.",
        ], [
            "A §estone pickaxe§r to go down and find iron.",
            "",
            "Just Enough Resources (a JEI tab on any ore) tells you at which height to dig.",
        ]),
        "tasks": [have("minecraft:stone_pickaxe")],
        "rewards": [xp(10)],
    },
    {
        "key": "p0_fer", "x": -1.6, "y": -2,
        "icon": "minecraft:iron_ingot",
        "title": T("Le fer", "Iron"),
        "desc": D([
            "Fais fondre ton premier lingot de §efer§r dans un four.",
            "",
            "Le fer ouvre l'armure, les seaux, les rails… et la première condition d'Aventurier, dans le cadre doré.",
        ], [
            "Smelt your first §eiron§r ingot in a furnace.",
            "",
            "Iron opens up armor, buckets, rails… and the first Adventurer condition, in the golden frame.",
        ]),
        "tasks": [adv("minecraft:story/smelt_iron", T("Faire fondre du fer", "Smelt iron"))],
        "rewards": [xp(25)],
    },
    {
        "key": "p0_eau", "x": -5.6, "y": 0, "shot": "tan_soif",
        "icon": "toughasnails:purified_water_bottle",
        "title": T("Boire de l'eau propre", "Drinking clean water"),
        "desc": D([
            "Avec §eTough As Nails§r, tu as une barre de §esoif§r en plus de la faim, et une §etempérature§r à surveiller.",
            "",
            "L'eau de la nature n'est pas sûre : la boire telle quelle peut te donner l'effet §cSoif§r. Purifie-la d'abord : dans JEI, appuie sur §eR§r sur la bouteille d'eau purifiée pour voir comment.",
            "",
            "Trop chaud ou trop froid ? Abrite-toi, change de vêtements, approche-toi d'un feu ou éloigne-t'en.",
        ], [
            "With §eTough As Nails§r, you have a §ethirst§r bar on top of hunger, and a §etemperature§r to watch.",
            "",
            "Water from the wild isn't safe: drinking it as is can give you the §cThirst§r effect. Purify it first: in JEI, press §eR§r on the purified water bottle to see how.",
            "",
            "Too hot or too cold? Take shelter, change clothes, move closer to a fire or away from it.",
        ]),
        "tasks": [have("toughasnails:purified_water_bottle")],
        "rewards": [xp(25)],
    },
    {
        "key": "p0_manger", "x": -3.6, "y": 0, "shot": "cuisine_farmers",
        "icon": "farmersdelight:flint_knife",
        "title": T("Bien manger", "Eating well"),
        "desc": D([
            "§eFarmer's Delight§r ajoute la vraie cuisine : couteaux, marmite, planche à découper… Les plats cuisinés nourrissent bien mieux que la viande seule.",
            "",
            "Commence par un §ecouteau en silex§r : il récupère la paille des herbes hautes et découpe les aliments sur la planche à découper.",
            "",
            "AppleSkin montre sur ta barre de faim ce que chaque aliment rend. Attention aux saisons (Serene Seasons) : toutes les cultures ne poussent pas en hiver.",
        ], [
            "§eFarmer's Delight§r adds real cooking: knives, cooking pot, cutting board… Cooked meals feed you far better than meat alone.",
            "",
            "Start with a §eflint knife§r: it gets straw from tall grass and cuts food on the cutting board.",
            "",
            "AppleSkin shows on your hunger bar what each food restores. Mind the seasons (Serene Seasons): not every crop grows in winter.",
        ]),
        "tasks": [have("farmersdelight:flint_knife")],
        "rewards": [xp(25)],
    },
    {
        "key": "p0_nuit", "x": -1.6, "y": 0,
        "icon": "minecraft:red_bed",
        "title": T("Passer la nuit", "Getting through the night"),
        "desc": D([
            "La nuit, les monstres sortent, et ici ils sont plus malins : les zombies t'§eentendent§r et suivent l'odeur du sang (Zombie Awareness).",
            "",
            "Dors dans un lit pour passer la nuit. Comforts ajoute aussi des §esacs de couchage§r pour l'aventure et des §ehamacs§r pour dormir le jour.",
        ], [
            "At night, monsters come out, and here they're smarter: zombies §ehear§r you and follow the smell of blood (Zombie Awareness).",
            "",
            "Sleep in a bed to skip the night. Comforts also adds §esleeping bags§r for adventuring and §ehammocks§r to sleep during the day.",
        ]),
        "tasks": [adv("minecraft:adventure/sleep_in_bed", T("Dormir dans un lit", "Sleep in a bed"))],
        "rewards": [xp(25)],
    },
    {
        "key": "p0_villageois", "x": -4.6, "y": 2, "optional": True, "color": TURQUOISE,
        "icon": "minecraft:emerald",
        "title": T("Les villageois", "Villagers"),
        "desc": D([
            "Les villages sont précieux : Waystones, commerce, et plus tard des recrues.",
            "",
            "Le métier d'un villageois dépend du bloc de travail qu'il prend (JEI : onglet Just Enough Professions). Des mods en ajoutent beaucoup.",
            "",
            "Conseil pour plus tard : pour devenir §cLégende§r, il faudra avoir commercé avec §echaque métier§r. Chaque nouveau métier compte dès maintenant.",
        ], [
            "Villages are precious: Waystones, trading, and later on, recruits.",
            "",
            "A villager's profession depends on the workstation it takes (JEI: Just Enough Professions tab). Mods add many of them.",
            "",
            "Tip for later: to become a §cLegend§r, you'll need to have traded with §eevery profession§r. Each new profession counts from now on.",
        ]),
        "tasks": [check(T("Compris", "Got it"))],
        "rewards": [xp(10)],
    },
    {
        "key": "p0_waystone", "x": -2.6, "y": 2, "optional": True, "color": TURQUOISE,
        "icon": "waystones:waystone",
        "title": T("Une première Waystone", "A first Waystone"),
        "desc": D([
            "Trouve une §eWaystone§r (souvent au centre d'un village) et active-la d'un clic droit.",
            "",
            "Tu pourras y revenir de n'importe quelle autre Waystone. Pense à en activer une près de ta base.",
        ], [
            "Find a §eWaystone§r (often in the middle of a village) and activate it with a right-click.",
            "",
            "You'll be able to come back to it from any other Waystone. Remember to activate one near your base.",
        ]),
        "tasks": [check(T("J'ai activé une Waystone", "I activated a Waystone"))],
        "rewards": [xp(10), {"type": "item", "item": "waystones:warp_scroll", "count": 2}],
    },
    # ---- the Adventurer conditions (right column)
    {
        "key": "p0_armure", "x": 2.2, "y": -2.7, "size": 1.5, "color": GOLD,
        "icon": "minecraft:iron_chestplate",
        "title": T("Une armure complète", "A full set of armor"),
        "desc": D([
            CONDITION_FR + "Porte une armure complète en §efer§r, ou mieux.",
            "",
            "Une armure de mod compte aussi, du moment que chaque pièce protège au moins autant que le fer.",
        ], [
            CONDITION_EN + "Wear a full set of §eiron§r armor, or better.",
            "",
            "Modded armor counts too, as long as each piece protects at least as much as iron.",
        ]),
        "tasks": [cond("aventurier_armure", T("Une armure complète en fer, ou mieux", "A full set of iron armor, or better"))],
        "rewards": [xp(50)],
    },
    {
        "key": "p0_sac", "x": 4.2, "y": -2.7, "size": 1.5, "color": GOLD, "shot": "sac_ouvert",
        "icon": "sophisticatedbackpacks:backpack",
        "title": T("Un sac à dos", "A backpack"),
        "desc": D([
            CONDITION_FR + "Fabrique un §esac à dos§r (Sophisticated Backpacks).",
            "",
            "Porte-le et ouvre-le avec sa touche (§eB§r par défaut), ou fais un clic droit en le tenant.",
            "Il s'améliore : plus de place, ramassage automatique, tri, repas automatiques… Les améliorations se fabriquent à part (JEI : §e@sophisticated§r).",
        ], [
            CONDITION_EN + "Craft a §ebackpack§r (Sophisticated Backpacks).",
            "",
            "Wear it and open it with its key (§eB§r by default), or right-click while holding it.",
            "It can be upgraded: more space, auto-pickup, sorting, auto-feeding… Upgrades are crafted separately (JEI: §e@sophisticated§r).",
        ]),
        "tasks": [cond("aventurier_sac", T("Fabriquer un sac à dos", "Craft a backpack"))],
        "rewards": [xp(50)],
    },
    {
        "key": "p0_monstres", "x": 2.2, "y": -0.9, "size": 1.5, "color": GOLD,
        "icon": "minecraft:iron_sword",
        "title": T("Chasseur de monstres", "Monster hunter"),
        "desc": D([
            CONDITION_FR + "Tue §e100 monstres hostiles§r.",
            "",
            "Le menu P tient le compte, et tout ce que tu as tué depuis le début compte.",
            "Astuce : regarde un monstre avec Jade avant de l'attaquer pour voir son niveau.",
        ], [
            CONDITION_EN + "Kill §e100 hostile monsters§r.",
            "",
            "The P menu keeps count, and everything you've killed since the start counts.",
            "Tip: look at a monster with Jade before attacking it to see its level.",
        ]),
        "tasks": [cond("aventurier_monstres", T("Tuer 100 monstres hostiles", "Kill 100 hostile monsters"))],
        "rewards": [xp(50)],
    },
    {
        "key": "p0_recrue", "x": 4.2, "y": -0.9, "size": 1.5, "color": GOLD, "shot": "recrue_embauche",
        "icon": "minecraft:shield",
        "title": T("Une première recrue", "A first recruit"),
        "desc": D([
            CONDITION_FR + "Engage une §erecrue§r (Villager Recruits).",
            "",
            "Dans les villages, des soldats villageois (avec leur nom au-dessus de la tête) attendent un employeur. Garde des §eémeraudes§r sur toi, fais un clic droit sur une recrue et §eembauche-la§r.",
            "",
            "Une recrue te suit, se bat pour toi, se soigne si elle a de quoi manger, et porte l'équipement que tu lui donnes. Elle prend ton palier.",
        ], [
            CONDITION_EN + "Hire a §erecruit§r (Villager Recruits).",
            "",
            "In villages, villager soldiers (with their name above their head) are waiting for an employer. Keep some §eemeralds§r on you, right-click a recruit and §ehire§r it.",
            "",
            "A recruit follows you, fights for you, heals itself if it has food, and wears the gear you give it. It takes your tier.",
        ]),
        "tasks": [cond("aventurier_recrue", T("Avoir une recrue", "Have a recruit"))],
        "rewards": [xp(50)],
    },
    {
        "key": "p0_boussole", "x": 2.2, "y": 0.9, "size": 1.5, "color": GOLD, "shot": "boussole_menu",
        "icon": "naturescompass:naturescompass",
        "title": T("La boussole de la nature", "The Nature's Compass"),
        "desc": D([
            CONDITION_FR + "Fabrique une §eNature's Compass§r.",
            "",
            "Clic droit pour choisir un biome : l'aiguille te guide jusqu'au plus proche. Parfait pour trouver un désert, une jungle ou un biome de Biomes O' Plenty.",
            "Sa cousine, l'§eExplorer's Compass§r, fait la même chose pour les structures.",
        ], [
            CONDITION_EN + "Craft a §eNature's Compass§r.",
            "",
            "Right-click to choose a biome: the needle guides you to the nearest one. Perfect to find a desert, a jungle or a Biomes O' Plenty biome.",
            "Its cousin, the §eExplorer's Compass§r, does the same for structures.",
        ]),
        "tasks": [cond("aventurier_boussole", T("Fabriquer une Nature's Compass", "Craft a Nature's Compass"))],
        "rewards": [xp(50)],
    },
    {
        "key": "p0_grotte", "x": 4.2, "y": 0.9, "size": 1.5, "color": GOLD, "shot": "grotte_alex",
        "icon": "minecraft:lantern",
        "title": T("Les grottes d'Alex", "Alex's caves"),
        "desc": D([
            CONDITION_FR + "Entre dans un biome d'§eAlex's Caves§r : des grottes immenses et rares, très loin sous l'Overworld.",
            "",
            "§cAttention :§r la Nature's Compass ne les trouve pas. Il te faut une §ecarte§r.",
            "Cherche une §ecabane souterraine§r (Underground Cabin) : les cartographes en vendent parfois la carte, et les coffres des mines abandonnées en cachent. Dans la cabane, tu trouveras des §etablettes de grotte§r.",
            "Une tablette révèle un §eCodex de grotte§r, et un Codex avec 8 papiers donne une §ecarte de biome de grotte§r qui mène au plus proche (détails dans JEI).",
            "",
            "Prévois de quoi creuser, de la lumière et de la nourriture : le voyage est long.",
        ], [
            CONDITION_EN + "Enter an §eAlex's Caves§r biome: huge, rare caves, deep below the Overworld.",
            "",
            "§cBeware:§r the Nature's Compass can't find them. You need a §emap§r.",
            "Look for an §eUnderground Cabin§r: cartographers sometimes sell its map, and abandoned mineshaft chests hide some. Inside the cabin, you'll find §ecave tablets§r.",
            "A tablet reveals a §eCave Codex§r, and a Codex with 8 paper makes a §ecave biome map§r that leads to the nearest one (details in JEI).",
            "",
            "Bring tools to dig, light and food: the journey is long.",
        ]),
        "tasks": [cond("aventurier_grotte", T("Visiter une grotte d'Alex's Caves", "Visit an Alex's Caves cave"))],
        "rewards": [xp(100)],
        "min_width": 340,
    },
    {
        "key": "p0_dimension", "x": 6.2, "y": 1.8, "size": 1.5, "color": GOLD, "shot": "portail_crepuscule",
        "icon": "minecraft:obsidian",
        "title": T("Une autre dimension", "Another dimension"),
        "desc": D([
            CONDITION_FR + "Franchis ta première §edimension§r, n'importe laquelle.",
            "",
            "Le §eNether§r (un portail d'obsidienne), la §eForêt du Crépuscule§r (un bassin d'eau de 2×2 entouré de fleurs, puis un diamant jeté dedans), l'§eAether§r (un cadre de glowstone qu'on allume avec un seau d'eau)… À toi de choisir.",
            "",
            "Toutes sont ouvertes sauf l'End, mais toutes ne sont pas faciles : regarde le niveau des monstres avec Jade.",
        ], [
            CONDITION_EN + "Cross into your first §edimension§r, any of them.",
            "",
            "§eThe Nether§r (an obsidian portal), the §eTwilight Forest§r (a 2×2 water pool surrounded by flowers, then a diamond thrown in), §ethe Aether§r (a glowstone frame lit with a water bucket)… Your choice.",
            "",
            "All are open except the End, but not all are easy: check the monsters' level with Jade.",
        ]),
        "tasks": [cond("aventurier_dimension", T("Franchir une dimension", "Cross into a dimension"))],
        "rewards": [xp(100)],
    },
    {
        "key": "p0_tourelle", "x": 2.2, "y": 2.7, "size": 1.5, "color": GOLD,
        "icon": "sentinelles:crossbow_turret",
        "title": T("Une première tourelle", "A first turret"),
        "desc": D([
            CONDITION_FR + "Fabrique une §etourelle§r (Sentinelles), n'importe laquelle.",
            "",
            "La plus simple est la tourelle arbalète : une arbalète, un distributeur, du fer, du bois et un châssis de tourelle (JEI : §e@sentinelles§r).",
            "Pose-la près de ta base et donne-lui des munitions : elle monte la garde pendant que tu dors.",
        ], [
            CONDITION_EN + "Craft a §eturret§r (Sentinelles), any of them.",
            "",
            "The simplest is the crossbow turret: a crossbow, a dispenser, iron, wood and a turret frame (JEI: §e@sentinelles§r).",
            "Place it near your base and give it ammunition: it keeps watch while you sleep.",
        ]),
        "tasks": [cond("aventurier_tourelle", T("Fabriquer une tourelle", "Craft a turret"))],
        "rewards": [xp(50)],
    },
    {
        "key": "p0_table", "x": 4.2, "y": 2.7, "size": 1.5, "color": GOLD,
        "icon": "linkedcrafting:linked_crafting_table",
        "title": T("L'établi relié", "The linked table"),
        "desc": D([
            CONDITION_FR + "Fabrique un §eÉtabli relié§r (Linked Crafting) : un établi et un coffre en bois.",
            "",
            "Colle-le à tes coffres et à tes tonneaux : il se sert dedans. Le bouton §e+§r de JEI remplit la grille tout seul, et un bouton range tout ton inventaire.",
        ], [
            CONDITION_EN + "Craft a §eLinked Crafting Table§r (Linked Crafting): a crafting table and a wooden chest.",
            "",
            "Put it against your chests and barrels: it takes what it needs from them. JEI's §e+§r button fills the grid by itself, and one button puts your whole inventory away.",
        ]),
        "tasks": [cond("aventurier_table", T("Fabriquer un Établi relié", "Craft a Linked Crafting Table"))],
        "rewards": [xp(50)],
    },
    {
        "key": "p0_relique", "x": 6.2, "y": -1.8, "size": 1.5, "color": GOLD,
        "icon": "relics:magic_mirror",
        "title": T("Une première relique", "A first relic"),
        "desc": D([
            CONDITION_FR + "Obtiens une §erelique§r (Relics).",
            "",
            "Les reliques dorment dans les §ecoffres des structures§r : ruines, temples, donjons, mines. Fouille tout ce que tu croises.",
            "Chacune a son pouvoir. Beaucoup se portent dans un emplacement d'accessoire plutôt que dans la main.",
        ], [
            CONDITION_EN + "Get a §erelic§r (Relics).",
            "",
            "Relics sleep in §estructure chests§r: ruins, temples, dungeons, mines. Search everything you come across.",
            "Each has its own power. Many are worn in an accessory slot rather than held.",
        ]),
        "tasks": [cond("aventurier_relique", T("Obtenir une relique", "Get a relic"))],
        "rewards": [xp(50)],
    },
    {
        "key": "p0_navire", "x": 6.2, "y": 0, "size": 1.5, "color": GOLD,
        "icon": "thieves_tides:ship_wheel",
        "title": T("Monter à bord", "Come aboard"),
        "desc": D([
            CONDITION_FR + "Pose le pied sur un navire de la §eMarine§r, des §epirates§r ou d'un §emarchand§r (Thieves of the Tides).",
            "",
            "Longe les côtes et l'océan : quand un navire est à l'arrêt, tu peux monter dessus. Celui d'un marchand est le plus tranquille, et il a de quoi vendre.",
            "",
            "§cAttention :§r les pirates n'oublient pas ceux qui les frappent. À partir du palier Expert, ils viennent se venger.",
        ], [
            CONDITION_EN + "Set foot on a ship of the §eNavy§r, of the §epirates§r or of a §emerchant§r (Thieves of the Tides).",
            "",
            "Follow the coasts and the ocean: when a ship lies still, you can climb aboard. A merchant's is the quietest, and has things to sell.",
            "",
            "§cBeware:§r pirates don't forget those who hit them. From the Expert tier on, they come for revenge.",
        ]),
        "tasks": [cond("aventurier_navire", T("Monter sur un navire", "Board a ship"))],
        "rewards": [xp(50)],
    },
    # ---- the tier
    {
        "key": "p0_aventurier", "x": 10.0, "y": 0, "shape": "gear", "size": 2.6, "bold": True, "color": SKY, "hide_lines": True,
        "deps": ["p0_armure", "p0_sac", "p0_monstres", "p0_recrue", "p0_boussole", "p0_grotte", "p0_dimension",
                 "p0_tourelle", "p0_table", "p0_relique", "p0_navire"],
        "icon": "tex:tier_aventurier",
        "title": T("Aventurier !", "Adventurer!"),
        "subtitle": T("Le premier palier", "The first tier"),
        "desc": D([
            "Toutes les conditions sont remplies ? Ouvre le menu §eP§r et monte au palier §bAventurier§r.",
            "",
            "Ce qui change :",
            "§7• Les monstres autour de toi passent aux niveaux 6 à 15, avec un peu de résistance.",
            "§7• Tes compétences Just Leveling montent jusqu'à 16.",
            "§7• L'équipement jusqu'au diamant se débloque.",
            "",
            "Ta prochaine étape : Expert, et les portes des autres mondes.",
        ], [
            "All conditions met? Open the §eP§r menu and move up to the §bAdventurer§r tier.",
            "",
            "What changes:",
            "§7• Monsters around you go to levels 6 to 15, with a little resistance.",
            "§7• Your Just Leveling skills go up to 16.",
            "§7• Gear up to diamond unlocks.",
            "",
            "Your next step: Expert, and the gates to other worlds.",
        ]),
        "tasks": [adv("paliers:paliers/aventurier", T("Atteindre le palier Aventurier", "Reach the Adventurer tier"))],
        "rewards": [xp(150), loot("sac_aventurier")],
    },
]

CHAPTERS = [
    {"key": "g1_bienvenue", "group": "comprendre", "order": 0, "icon": "tex:icon", "accent": TURQUOISE, "hl": "§b",
     "hide_lines": True, "wall": "welcome",
     "title": T("Bienvenue", "Welcome"), "subtitle": T("Commence ici", "Start here"), "quests": G1,
     "images": [
         {"tex": "logo", "x": 0, "y": -3.6, "w": 8.4, "h": 1.5},
         {"tex": ("halo", TURQUOISE), "x": 0, "y": -0.6, "w": 3.8, "h": 3.8, "order": -1},
         {"tex": ("frame", 4.8, 4.0, TURQUOISE), "x": -4.4, "y": 3.3, "w": 4.8, "h": 4.0, "order": -1},
         {"tex": ("frame", 4.8, 4.0, VIOLET), "x": 4.4, "y": 3.3, "w": 4.8, "h": 4.0, "order": -1},
     ]},
    {"key": "lune_lore", "group": "comprendre", "order": 2, "icon": "tex:crescent", "accent": VIOLET, "hl": "§d",
     "hide_lines": True, "wall": "moon",
     "title": T("La Lune Béhémoth", "The Behemoth Moon"), "subtitle": T("Ce monde, ses peuples, le but", "This world, its peoples, the goal"),
     "quests": LUNE,
     "images": [
         {"tex": ("halo", VIOLET), "x": 0, "y": -4.2, "w": 4.2, "h": 4.2, "order": -1},
         {"tex": ("line", 6.0, TURQUOISE), "x": -4.0, "y": -4.2, "w": 4.6, "h": 0.28, "order": -1},
         {"tex": ("line", 6.0, SCARLET), "x": 4.0, "y": -4.2, "w": 4.6, "h": 0.28, "order": -1},
         {"tex": ("frame", 13.0, 2.8, VIOLET), "x": 0, "y": -0.6, "w": 13.0, "h": 2.8, "order": -1},
         {"tex": ("frame", 6.4, 3.0, GOLD), "x": 0, "y": 3.2, "w": 6.4, "h": 3.0, "order": -1},
         {"tex": ("halo", VIOLET), "x": 0, "y": 6.6, "w": 4.0, "h": 4.0, "order": -1},
     ]},
    {"key": "g2_paliers", "group": "comprendre", "order": 3, "icon": "tex:tier_maitre", "accent": VIOLET, "hl": "§d",
     "hide_lines": True, "wall": "tiers",
     "title": T("Les paliers", "The Tiers"), "subtitle": T("Comment Behemoon devient plus dur", "How Behemoon gets harder"),
     "quests": G2 + G2_TIERS,
     "images": [
         {"tex": ("halo", VIOLET), "x": 0, "y": -6.2, "w": 3.8, "h": 3.8, "order": -1},
         {"tex": ("line", 12.5, VIOLET), "x": 0, "y": -3, "w": 12.5, "h": 0.28, "order": -2},
     ] + [
         {"tex": ("halo", TIER_COLORS[t]), "x": x, "y": -3, "w": 2.6, "h": 2.6, "order": -1}
         for t, x in (("debutant", -6.25), ("aventurier", -3.75), ("expert", -1.25), ("maitre", 1.25), ("legende", 3.75))
     ] + [
         {"tex": "eclipse", "x": 6.25, "y": -3, "w": 2.8, "h": 2.8, "alpha": 170, "order": -1},
         {"tex": ("divider", 14.0, VIOLET), "x": 0, "y": -1.2, "w": 14.0, "h": 0.28},
         {"tex": ("frame", 15.0, 4.6, VIOLET), "x": 0, "y": 1.6, "w": 15.0, "h": 4.6, "order": -1},
     ]},
    {"key": "p0_premiers_pas", "group": "chemin", "order": 0, "icon": "tex:tier_debutant", "accent": GREEN, "hl": "§a",
     "hide_lines": False, "wall": "first_steps",
     "title": T("Premiers pas", "First Steps"), "subtitle": T("Débutant → Aventurier", "Beginner → Adventurer"),
     "quests": P0,
     "images": [
         {"tex": ("frame", 6.4, 6.0, GREEN), "x": -3.6, "y": 0, "w": 6.4, "h": 6.0, "order": -1},
         {"tex": ("frame", 6.4, 7.6, GOLD), "x": 4.2, "y": 0, "w": 6.4, "h": 7.6, "order": -1},
         {"tex": ("halo", GREEN), "x": -8.2, "y": 0, "w": 3.4, "h": 3.4, "order": -1},
         {"tex": ("halo", SKY), "x": 10.0, "y": 0, "w": 4.6, "h": 4.6, "order": -1},
         {"tex": ("arrow", 1.2, 0.8, GOLD), "x": 8.0, "y": 0, "w": 1.2, "h": 0.8},
     ] + [
         {"tex": ("arrow", 0.6, 0.4, GREEN), "x": x, "y": y, "w": 0.6, "h": 0.4}
         for x in (-4.6, -2.6) for y in (-2, 0)
     ]},
]


# ======================================================================== the sheets (tools/quests/sheets) and the map

CONDITION_OF = {
    "aventurier": T("§6★ Condition du palier Aventurier§r", "§6★ Condition of the Adventurer tier§r"),
    "expert": T("§6★ Condition du palier Expert§r", "§6★ Condition of the Expert tier§r"),
    "maitre": T("§6★ Condition du palier Maître§r", "§6★ Condition of the Master tier§r"),
    "legende": T("§6★ Condition du palier Légende§r", "§6★ Condition of the Legend tier§r"),
    "ascendant": T("§6★ Condition du palier Ascendant§r", "§6★ Condition of the Ascendant tier§r"),
    "heros": T("§6★ Condition du palier Héros astral§r", "§6★ Condition of the Astral Hero tier§r"),
}


def goal(key, tier, icon, color, title, subtitle, desc, xp_points, bag):
    rewards = [xp(xp_points)] + ([loot(bag)] if bag else [])
    return {"key": key, "shape": "gear", "size": 2.6, "bold": True, "color": color, "icon": icon, "title": title, "subtitle": subtitle, "desc": desc,
            "tasks": [adv("paliers:paliers/" + tier, title)], "rewards": rewards}


GOALS = {
    "t2_expert": goal("t2_expert.fin", "expert", "tex:tier_expert", MAGENTA, T("Expert !", "Expert!"), T("Le deuxième palier", "The second tier"), D([
        "Ouvre le menu §eP§r et monte au palier §dExpert§r.", "",
        "Ce qui change :",
        "§7• Monstres de niveau 16 à 20, boss renforcés.",
        "§7• Compétences Just Leveling jusqu'à 24, équipement jusqu'à la Netherite.",
        "§7• Les lunes avancées se lèvent, et les pirates se vengent.",
    ], [
        "Open the §eP§r menu and move up to the §dExpert§r tier.", "",
        "What changes:",
        "§7• Monsters of level 16 to 20, empowered bosses.",
        "§7• Just Leveling skills up to 24, gear up to netherite.",
        "§7• Advanced moons rise, and pirates take their revenge.",
    ]), 400, "sac_expert"),
    "t3_maitre": goal("t3_maitre.fin", "maitre", "tex:tier_maitre", GOLD, T("Maître !", "Master!"), T("Le troisième palier", "The third tier"), D([
        "L'Ender Dragon est tombé : tu es §6Maître§r.", "",
        "Ce qui change :",
        "§7• Monstres de niveau 21 à 30, boss encore plus solides.",
        "§7• Toutes les compétences, tout l'équipement.",
        "§7• Le sceau du Golden Warden te répond.",
    ], [
        "The Ender Dragon has fallen: you are a §6Master§r.", "",
        "What changes:",
        "§7• Monsters of level 21 to 30, even tougher bosses.",
        "§7• Every skill, every gear.",
        "§7• The Golden Warden's seal answers you.",
    ]), 800, "sac_maitre"),
    "t4_legende": goal("t4_legende.fin", "legende", "tex:tier_legende", SCARLET, T("Légende !", "Legend!"), T("Le sommet de ton monde", "The summit of your world"), D([
        "Ouvre le menu §eP§r et deviens §cLégende§r.", "",
        "Il ne reste plus rien au-dessus de toi, ici-bas.",
        "Lève les yeux : la lumière de l'autel sélénien emporte désormais les tiens.",
    ], [
        "Open the §eP§r menu and become a §cLegend§r.", "",
        "Nothing is left above you, down here.",
        "Look up: the light of the Selenian altar now carries your kind.",
    ]), 1500, "sac_legende"),
    "t5_ascendant": goal("t5_ascendant.fin", "mystere", "tex:tier_mystere", VIOLET, T("Ascendant !", "Ascendant!"), T("Entre deux mondes", "Between two worlds"), D([
        "Toutes les épreuves réussies, et la poussière d'un autre monde sous tes pieds.", "",
        "Là-haut, les monstres sont de niveau 41 à 50. Et quelqu'un sait déjà que tu es arrivé.",
    ], [
        "Every trial passed, and the dust of another world beneath your feet.", "",
        "Up there, monsters are level 41 to 50. And someone already knows you have arrived.",
    ]), 3000, "sac_legende"),
    "t6_heros": goal("t6_heros.fin", "heros_astral", "tex:tier_heros", (225, 228, 240), T("Héros astral", "Astral Hero"), T("La fin du voyage", "The end of the journey"), D([
        "Le Cœur Noir ne bat plus.", "",
        "Il n'y a pas de palier au-dessus. Il n'y a que ce que l'on racontera de toi.",
    ], [
        "The Black Heart beats no more.", "",
        "There is no tier above. There is only what they will tell of you.",
    ]), 10000, "sac_legende"),
}


def summary(chapters):
    """The map of the book: every chapter as a big clickable object, one frame per group."""
    images, w, step = [], 14.6, 1.72
    tops = [0.6, 0.6]                       # two columns of categories
    heights = [0.3 + 1.8 * -(-sum(c["group"] == g["key"] for c in chapters) // 8) for g in GROUPS]
    half, done = sum(heights) / 2, 0
    for g, h in zip(GROUPS, heights):
        chs = [c for c in chapters if c["group"] == g["key"]]
        side = 0 if done + h / 2 < half else 1
        done += h
        x0, y = (-1 if side == 0 else 1) * (w / 2 + 0.3), tops[side]
        tops[side] += h + 0.55
        images.append({"tex": ("frame", w, h, g["color"]), "x": x0, "y": y + h / 2, "w": w, "h": h, "order": -5})
        images.append({"tex": ("hint", g["color"]), "x": x0 - w / 2 + 0.1, "y": y + 0.1, "w": 0.8, "h": 0.8, "order": 3, "hover": [g["title"]]})
        for i, c in enumerate(chs):
            row = chs[i - i % 8:i - i % 8 + 8]
            x, cy = x0 + (i % 8 - (len(row) - 1) / 2) * step, y + 1.05 + i // 8 * 1.8
            images.append({"tex": ("halo", c["accent"]), "x": x, "y": cy, "w": 2.0, "h": 2.0, "order": -4, "alpha": 170})
            images.append({"icon": c["icon"], "x": x, "y": cy, "w": 1.15, "h": 1.15, "order": 2, "click": c["key"],
                           "hover": [c["title"], c["subtitle"], T("Clique pour ouvrir ce chapitre", "Click to open this chapter")]})
    images.append({"tex": ("halo", TURQUOISE), "x": 0, "y": -1.4, "w": 4.0, "h": 4.0, "order": -3})
    q = {"key": "sommaire.intro", "x": 0, "y": -1.4, "shape": "diamond", "size": 2.2, "bold": True, "icon": "minecraft:compass", "color": TURQUOISE,
         "title": T("Le sommaire", "The contents"), "desc": D([
             "Chaque objet de cette page ouvre un chapitre : §eclique dessus§r. Passe la souris pour lire son nom.", "",
             "§6Le chemin de la Lune§r est le fil principal : une page par palier, avec ses conditions.",
             "Ensuite, §eun chapitre = un mod§r, rangé par catégorie. Va où tu veux, dans l'ordre que tu veux.",
             "Tu ne sais pas où aller ? Ouvre §bPar où commencer§r, dans Dimensions.", "",
             "§d?§r dans le coin d'un cadre : passe la souris dessus, il explique à quoi sert ce cadre et comment le lire.",
             "§eHexagone§r : par où commencer. §eEngrenage§r : la maîtrise, avec une meilleure récompense.",
             "Une ligne entre deux quêtes : fais la première d'abord.",
         ], [
             "Every object on this page opens a chapter: §eclick it§r. Hover it to read its name.", "",
             "§6The Path to the Moon§r is the main thread: one page per tier, with its conditions.",
             "After it, §eone chapter = one mod§r, sorted by category. Go where you want, in any order.",
             "Don't know where to go? Open §bWhere to start§r, in Dimensions.", "",
             "§d?§r in the corner of a frame: hover it, it explains what the frame is for and how to read it.",
             "§eHexagon§r: where to start. §eGear§r: mastery, with a better reward.",
             "A line between two quests: do the first one first.",
         ]), "tasks": [check(T("Compris", "Got it"))], "rewards": [xp(10)]}
    return {"key": "sommaire", "group": "comprendre", "order": 1, "icon": "minecraft:compass", "accent": TURQUOISE, "hl": "§b", "hide_lines": True,
            "wall": "dimensions", "title": T("Sommaire", "Contents"), "subtitle": T("Tout le livre en une page", "The whole book on one page"), "quests": [q],
            "images": images}


def all_chapters(sheet):
    chapters = CHAPTERS + sheet.load(GOALS)
    return [summary(chapters)] + chapters
