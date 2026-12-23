#!/usr/bin/env python3
"""
Chapters written as text sheets (tools/quests/sheets/*.txt) -> the same dictionaries as content.py, laid out by code.

=== key | group | icon | wall | color | text code | FR title | EN title | FR subtitle | EN subtitle
> French text of the chapter's first quest   (several lines; "~" = empty line)
< English text, same number of lines
--- key | big object | color | FR name | EN name | options (chain, wide)
? why this mod is advised (French)
! same in English
* key | icon | FR title | EN title | tasks | rewards | options (opt, big, gear, sNAME)
> French
< English

tasks    ok | item:ID*N | kill:ID*N | dim:ID | adv:ID | cond:NAME, separated by commas
rewards  50 (xp) | +ID*N | bag:TABLE, separated by commas (default 25)
--- and three short forms, for the big trees (the mods' own recipes draw the branches, see tree.py):
@ns mekanism                                   the mod of the objects that follow
- crusher*2 <parent | FR sentence | EN sentence | rewards    one object with its own explanation
@ a b c*4 other:d | FR sentence | EN sentence | rewards      many objects sharing one explanation ("grid" option: no branches)
% ns:path ns:path/* ns:path> !ns:path>         the mod's own advancements, with their own texts and branches (> = and all that follow, ! = except)
+== key                                        more sections for a chapter written in another file
rewards may also be s, m or l: a small, medium or large random find.
In the texts: *word* = highlighted in the chapter's color, _word_ = grey, !!word!! = red.
"""
import glob
import math
import os
import re

import tree

HERE = os.path.dirname(os.path.abspath(__file__))
COLORS = {"TURQUOISE": (79, 224, 198), "VIOLET": (181, 123, 255), "SCARLET": (255, 90, 79), "GOLD": (255, 201, 74), "GREEN": (127, 211, 90),
          "SKY": (90, 180, 255), "MAGENTA": (224, 112, 255), "ORANGE": (255, 150, 70), "PINK": (255, 150, 200), "WHITE": (225, 228, 240),
          "BRASS": (222, 172, 96), "STEEL": (150, 176, 196), "BLUE": (110, 140, 255), "RED": (240, 80, 90), "LIME": (190, 240, 90),
          "AQUA": (90, 230, 240), "BROWN": (200, 150, 110), "GREY": (170, 170, 185)}

# pictures cannot be translated: a frame whose name differs between French and English shows this neutral name instead
LABELS = {
    "t2_expert.compagnons": "Rottweiler, Golem", "t2_expert.savoir": "Ars, Create, RS", "t3_maitre.equipement": "Netherite, Imperium",
    "t3_maitre.vivant": "Golem, Murk", "t3_maitre.fin": "The End", "t4_legende.mondes": "Dimensions", "t5_ascendant.batailles": "Raids",
    "t5_ascendant.recoltes": "Behemoth", "t5_ascendant.voyage": "Behemoon", "t6_heros.decouvrir": "Exploration", "t6_heros.vivre": "Val",
    "t6_heros.forger": "Arsenal", "t6_heros.guerre": "Khar'Zuul", "v_maison.atelier": "Craft", "v_village.villageois": "More Villagers",
    "e_voyage.trouver": "Compass", "e_voyage.voler": "Immersive Aircraft", "e_nether.entrer": "Nether", "e_cavernes.trouver": "Cave map",
    "e_end.base": "The End", "c_equip.plus": "Bonus", "c_lunes.alma": "Enhanced Celestials", "c_lunes.behe": "Behemoth Moon",
    "c_lunes.morts": "Majrusz's Difficulty", "c_lunes.meteores": "Pretty Meteors", "m_ars.debut": "Ars Nouveau I", "m_ars.source": "Ars Nouveau II",
    "m_ars.amis": "Starbuncle, Wixie", "m_ars.loin": "Ars Nouveau III", "m_sorts.debut": "Iron's Spells", "m_sorts.robes": "Mages",
    "m_sorts.objets": "Runes", "m_occulte.plus": "Bonus", "m_goety.debut": "Goety I", "m_goety.servir": "Goety II", "m_goety.maitres": "Goety III",
    "a_create.andesite": "Create I", "a_create.laiton": "Create II", "a_create.grand": "Create III", "a_create.addons": "Create IV",
    "a_mek.base": "Mekanism I", "a_mek.outils": "Mekanism II", "a_mek.fin": "Mekanism III", "a_energie.produire": "Production",
    "a_energie.partager": "Ender", "a_draco.draco": "Draconic I", "a_draco.energie": "Draconic II", "a_robots.laser": "Laser",
    "a_ae2.debut": "AE2 I", "a_ae2.auto": "AE2 II", "a_ae2.loin": "AE2 III", "a_rs.debut": "Refined Storage I", "a_rs.auto": "Refined Storage II",
    "tombe.mort": "Simple Tombstone", "raxi.betes": "Raxiores I", "raxi.bois": "Raxiores II", "netherd.parcours": "Nether", "b_ciel.parcours": "Behemoon", "alexsc.grottes": "Alex's Caves",  "endd.parcours": "The End", "portes.facile": "I", "portes.moyen": "II", "portes.dur": "III", "legendaires.petits": "Mini-boss",
    "natural.animaux": "Naturalist", "photo.appareil": "Camerapture", "poche.baton": "Crafting on a stick", "simplew.types": "Simple Weapons I",
    "simplew.metaux": "Simple Weapons II", "twilight.coins": "Bonus", "chaosb.fetes": "Krampus", "cataclysme.tresor": "Cataclysm: loot", "chippedm.etablis": "Chipped",
    "comfortsm.dormir": "Comforts", "fetesm.fetes": "Macaw's Holidays", "enigmatique.cadeaux": "Enigmatic Legacy I", "grimoiresc.livres": "Spellbooks",
    "grimoiresc.tenues": "Bonus", "illagersb.objets": "Bonus", "epicf.rapiere": "Refm", "ae2plus.petits": "Bonus", "bop.monde": "Biomes O' Plenty",
    "r_mystique.aide": "Mystical II", "r_abeilles.debut": "Productive Bees I", "r_abeilles.loin": "Productive Bees II", "r_monstres.poulets": "Bonus",
}

STEP = 1.55          # distance between two quests of a section
COLS = 5
PANEL_W = COLS * STEP + 0.75
GAP = 0.7


MISSING = set()
HOW_TITLE = ("À quoi sert ce cadre ?", "What is this frame for?")
HOW = {
    "path": ("Un parcours : commence par l'hexagone et suis les quêtes dans l'ordre. L'engrenage est la dernière étape.",
             "A path: start with the hexagon and follow the quests in order. The gear is the last step."),
    "free": ("Des idées, dans l'ordre que tu veux. L'hexagone est la plus simple pour commencer, l'engrenage la plus difficile.",
             "Ideas, in the order you like. The hexagon is the easiest to begin with, the gear the hardest."),
    "tree": ("Un arbre : une ligne va de ce qu'il faut avoir vers ce que cela permet de faire. Clique une quête : sa recette est dessinée.",
             "A tree: a line goes from what you need to what it lets you make. Click a quest: its recipe is drawn."),
    "grid": ("Une collection : aucun ordre. Chaque quête dit comment obtenir l'objet.",
             "A collection: no order. Each quest tells how to get the object."),
}


class SheetError(SystemExit):
    pass


def split(line, n, where):
    parts = [p.strip() for p in line.split("|")]
    if len(parts) < n:
        parts += [""] * (n - len(parts))
    if len(parts) > n:
        raise SheetError("%s: too many fields: %s" % (where, line))
    return parts


def style(text):
    text = re.sub(r"!!(.+?)!!", r"§c\1§r", text)
    text = re.sub(r"\*(.+?)\*", r"§e\1§r", text)
    return re.sub(r"(?<![\w:])_(.+?)_(?!\w)", r"§7\1§r", text)


def parse_tasks(text, title, where):
    out = []
    for part in [p.strip() for p in text.split(",") if p.strip()]:
        if part == "ok":
            out.append({"type": "checkmark", "title": ("Compris", "Got it")})
            continue
        kind, _, rest = part.partition(":")
        rest, _, n = rest.partition("*")
        n = int(n or 1)
        if kind == "item":
            out.append({"type": "item", "item": rest, "count": n})
        elif kind == "kill":
            out.append({"type": "kill", "entity": rest, "value": n})
        elif kind == "dim":
            out.append({"type": "dimension", "dimension": rest})
        elif kind == "adv":
            out.append({"type": "advancement", "advancement": rest, "title": title})
        elif kind == "cond":
            out.append({"type": "advancement", "advancement": "paliers:conditions/" + rest, "title": title})
        else:
            raise SheetError("%s: unknown task %s" % (where, part))
    if not out:
        raise SheetError(where + ": no task")
    return out


def parse_rewards(text):
    out = []
    for part in [p.strip() for p in (text or "25").split(",") if p.strip()]:
        if part.startswith("+"):
            rest, _, n = part[1:].partition("*")
            r = {"type": "item", "item": rest}
            if n:
                r["count"] = int(n)
            out.append(r)
        elif part.startswith("bag:"):
            out.append({"type": "loot", "table": part[4:]})
        elif part in ("s", "m", "l"):
            out.append({"type": "find", "size": part})
        else:
            out.append({"type": "xp", "xp": int(part)})
    return out


def full(ns, token):
    return token if ":" in token else ns + ":" + token


def auto(ch, sec, ns, token, fr, en, shared, rewards, where, parent=None):
    """A quest made from an object alone: its name, its picture and its recipe come from the game."""
    rest, _, n = token.partition("*")
    item = full(ns, rest)
    return {"key": "%s.%s.%s" % (ch["key"], sec["key"], item.replace(":", "_").replace("/", "_")), "icon": item, "title": None, "auto": item,
            "tasks": [{"type": "item", "item": item, "count": int(n or 1)}], "rewards": parse_rewards(rewards or "s"), "opt": [], "fr": [style(fr)] if fr else [],
            "en": [style(en)] if en else [], "shared": shared, "where": where, "parent": full(ns, parent) if parent else None}


def adv_quest(ch, sec, a, where):
    d = tree.DATA["adv"].get(a, {})
    return {"key": "%s.%s.%s" % (ch["key"], sec["key"], a.replace(":", "_").replace("/", "_")), "icon": d.get("icon") or ch["icon"], "title": None, "adv": a,
            "tasks": [{"type": "advancement", "advancement": a}], "rewards": parse_rewards("l" if d.get("frame") == "challenge" else "m" if d.get("frame") == "goal" else "s"),
            "opt": [], "fr": [], "en": [], "where": where, "parent": None}


def read(path, registry=None):
    chapters, ch, sec, quest = [], None, None, None
    texts, ns = None, None
    registry = {} if registry is None else registry
    ignored = {"fr": [], "en": []}
    for no, raw in enumerate(open(path, encoding="utf-8"), 1):
        line = raw.rstrip("\n")
        where = "%s:%d" % (os.path.basename(path), no)
        if not line.strip() or line.startswith("#"):
            continue
        if line.startswith("==="):
            k, group, icon, wall, color, hl, tf, te, sf, se = split(line[3:], 10, where)
            if k in registry:               # book.txt already says what this chapter is
                ch, sec, texts = registry[k], None, ignored
                continue
            ch = {"key": k, "group": group, "icon": icon, "wall": wall, "accent": COLORS[color], "hl": hl or "§e", "title": (tf, te),
                  "subtitle": (sf, se), "sections": [], "fr": [], "en": [], "where": where}
            chapters.append(ch)
            registry[k] = ch
            texts, sec = ch, None
        elif line.startswith("+=="):
            ch = registry[line[3:].strip()]
            texts, sec = None, None
        elif line.startswith("@ns "):
            ns = line[4:].strip()
        elif line.startswith("@ "):
            ids, fr, en, rewards = split(line[2:], 4, where)
            shared = "%s.%s.%d" % (ch["key"], sec["key"], sum(1 for q in sec["quests"] if q.get("shared")))
            for token in ids.split():
                sec["quests"].append(auto(ch, sec, ns, token, fr, en, shared, rewards, where))
            texts = None
        elif line.startswith("- "):
            ids, fr, en, rewards = split(line[2:], 4, where)
            token, _, parent = ids.partition("<")
            sec["quests"].append(auto(ch, sec, ns, token.strip(), fr, en, None, rewards, where, parent.strip() or None))
            texts = None
        elif line.startswith("% "):
            tokens, family = line[2:].split(), tree.DATA.get("family", {})
            without = {k for a in tokens if a.startswith("!") for k in family.get(a.strip("!>"), [])}
            for a in [a for a in tokens if not a.startswith("!")]:
                if a.endswith(">"):
                    found = [k for k in family.get(a[:-1], []) if k in tree.DATA["adv"] and k not in without]
                else:
                    found = sorted(k for k in tree.DATA["adv"] if k.startswith(a[:-1])) if a.endswith("*") else [a]
                for k in found:
                    if not any(q.get("adv") == k for q in sec["quests"]):
                        sec["quests"].append(adv_quest(ch, sec, k, where))
            texts = None
        elif line.startswith("---"):
            k, deco, color, nf, ne, opt = split(line[3:], 6, where)
            sec = {"key": k, "full": ch["key"] + "." + k, "deco": deco, "color": COLORS[color], "name": (nf, ne), "opt": opt.split(), "why": [None, None], "quests": []}
            ch["sections"].append(sec)
        elif line.startswith("= "):         # a drawing of schemas.txt, above the text of the quest
            (texts if texts is not None else sec["quests"][-1]).setdefault("schemas", []).extend(line[2:].split())
        elif line.startswith("? "):
            sec["why"][0] = style(line[2:].strip())
        elif line.startswith("! "):
            sec["why"][1] = style(line[2:].strip())
        elif line.startswith("* "):
            k, icon, tf, te, tasks, rewards, opt = split(line[2:], 7, where)
            quest = {"key": ch["key"] + "." + (sec["key"] + "." if sec else "") + k, "icon": icon, "title": (tf, te or tf), "tasks": parse_tasks(tasks, (tf, te or tf), where),
                     "rewards": parse_rewards(rewards), "opt": opt.split(), "fr": [], "en": [], "schemas": [], "where": where}
            (sec if sec else ch)["quests"].append(quest)
            texts = quest
        elif line[0] in "><":
            t = line[1:].strip()
            texts["fr" if line[0] == ">" else "en"].append("" if t == "~" else style(t))
        else:
            raise SheetError(where + ": what is this line? " + line)
    for c in chapters:
        for q in [c] + [q for s in c["sections"] for q in s["quests"] if not q.get("auto") and not q.get("adv")]:
            if not q["fr"] or len(q["fr"]) != len(q["en"]):
                raise SheetError("%s: %d French lines, %d English lines" % (q["where"], len(q["fr"]), len(q["en"])))
    return chapters


def build_section(sec, x0, y0, images, quests, width=PANEL_W, cols=COLS):
    """One framed panel: the mod's object, its name, the "?" that says why it is advised, its quests in reading order."""
    color = sec["color"]
    if any(q.get("auto") or q.get("adv") for q in sec["quests"]):
        return build_tree(sec, x0, y0, images, quests, width)
    n = len(sec["quests"])
    cols = max(cols, int((width - 0.6) / STEP))
    rows = max(1, math.ceil(n / cols))
    height = 1.55 + rows * STEP + 0.05
    head(sec, x0, y0, images, width, height)
    prev = None
    if "chain" in sec["opt"] and n > 2 and not any(re.match(r"\d", q["title"][0]) for q in sec["quests"]):
        for i, q in enumerate(sec["quests"], 1):        # a path: its steps are numbered
            q["title"] = tuple("%d. %s" % (i, t) for t in q["title"])
    for i, q in enumerate(sec["quests"]):
        row, col = divmod(i, cols)
        in_row = min(cols, n - row * cols)
        if "chain" in sec["opt"] and row % 2:
            col = cols - 1 - col            # the path turns back at the end of a line
            shift = 0
        else:
            shift = 0 if "chain" in sec["opt"] else (cols - in_row) * STEP / 2
        x = x0 + (width - (cols - 1) * STEP) / 2 + col * STEP + shift
        y = y0 + 2.05 + row * STEP
        out = {"key": q["key"], "x": round(x, 3), "y": round(y, 3), "color": color, "icon": q["icon"], "title": q["title"],
               "tasks": q["tasks"], "rewards": q["rewards"], "desc": (q["fr"], q["en"]), "deco": q["icon"], "schemas": q.get("schemas"), "opt": q["opt"]}
        if i == 0 and "plain" not in sec["opt"]:
            out.update(shape="hexagon", size=1.3)
        if "big" in q["opt"]:
            out.update(shape="rsquare", size=1.3)
        if "gear" in q["opt"]:
            out.update(shape="gear", size=1.4)
        if "opt" in q["opt"]:
            out["optional"] = True
        for o in q["opt"]:
            if o.startswith("s="):
                out["shot"] = o[2:]
        if "chain" in sec["opt"] and prev:
            out["deps"] = [prev]
        prev = q["key"]
        quests.append(out)
    return height


PATH_STEP = 1.95      # distance between two steps of a path
PATH_COLS = 12


def is_path(sec):
    return "chain" in sec["opt"] and len(sec["quests"]) > 2 and not any(q.get("auto") or q.get("adv") for q in sec["quests"])


def path_grid(sec):
    """Where each step goes: (column, lane). "a=x+y" in the options of a step = comes after these ones instead of the previous one."""
    names = [q["key"].rsplit(".", 1)[1] for q in sec["quests"]]
    after, prev = {}, None
    for name, q in zip(names, sec["quests"]):
        own = [o[2:] for o in q["opt"] if o.startswith("a=")]
        after[name] = own[0].split("+") if own else [prev] if prev else []
        for a in after[name]:
            if a not in names[:names.index(name)]:
                raise SheetError("%s: %s comes after an unknown step %s" % (q["where"], name, a))
        prev = name
    if all(len(a) < 2 and (not a or a[0] == names[i - 1]) for i, a in enumerate(after.values())):
        rows = max(1, math.ceil(len(names) / PATH_COLS))           # a single road: it turns back at the end of the line
        cols = math.ceil(len(names) / rows)
        return {n: (i % cols if i // cols % 2 == 0 else cols - 1 - i % cols, i // cols) for i, n in enumerate(names)}, after, cols, rows
    depth, lane = {}, {}
    for n in names:
        depth[n] = 1 + max((depth[a] for a in after[n]), default=-1)
    for d in range(max(depth.values()) + 1):
        here = [n for n in names if depth[n] == d]
        if len(here) == 1:
            old = {lane[a] for a in after[here[0]]}
            lane[here[0]] = old.pop() if len(old) == 1 else 0
        else:
            for i, n in enumerate(here):
                old = [lane[a] for a in after[n]]
                alone = [m for m in here if after[m] == after[n]] == [n]
                lane[n] = old[0] if len(old) == 1 and alone else i - (len(here) - 1) / 2
    low = min(lane.values())
    return {n: (depth[n], lane[n] - low) for n in names}, after, max(depth.values()) + 1, max(lane.values()) - low + 1


def path_width(sec):
    return path_grid(sec)[2] * PATH_STEP + 1.0


def build_path(sec, x0, y0, images, quests, width):
    """The way to follow, in large, at the top of the page: one step after another, with its branches."""
    grid, after, cols, rows = path_grid(sec)
    height = 1.5 + rows * PATH_STEP + 0.1
    head(sec, x0, y0, images, width, height)
    if not any(re.match(r"\d", q["title"][0]) for q in sec["quests"]):
        for i, q in enumerate(sec["quests"], 1):
            q["title"] = tuple("%d. %s" % (i, t) for t in q["title"])
    stem = sec["quests"][0]["key"].rsplit(".", 1)[0] + "."
    for i, q in enumerate(sec["quests"]):
        name = q["key"].rsplit(".", 1)[1]
        col, row = grid[name]
        out = {"key": q["key"], "x": round(x0 + width / 2 + (col - (cols - 1) / 2) * PATH_STEP, 3), "y": round(y0 + 1.5 + (row + 0.5) * PATH_STEP, 3),
               "color": sec["color"], "icon": q["icon"], "title": q["title"], "tasks": q["tasks"], "rewards": q["rewards"], "desc": (q["fr"], q["en"]),
               "deco": q["icon"], "schemas": q.get("schemas"), "opt": q["opt"], "size": 1.25, "deps": [stem + a for a in after[name]]}
        if i == 0:
            out.update(shape="hexagon", size=1.55)
        if "big" in q["opt"]:
            out.update(shape="rsquare", size=1.45)
        if "gear" in q["opt"]:
            out.update(shape="gear", size=1.7)
        if "opt" in q["opt"]:
            out["optional"] = True
        quests.append(out)
    return height


def head(sec, x0, y0, images, width, height):
    """The frame of a section: its color, its big object, its name and the "?" that says why it is advised."""
    color = sec["color"]
    cx, cy = x0 + width / 2, y0 + height / 2
    fr, en = sec["name"]
    name = fr if fr == en else LABELS.get(sec["full"]) or (sec["key"] == "parcours" and TITLES.get(sec["full"].split(".")[0]))
    if not name:
        MISSING.add(sec["full"])
    images.append({"tex": ("frame", round(width, 2), round(height, 2), color, name or ""), "x": cx, "y": cy, "w": width, "h": height, "order": -5})
    if sec["deco"]:
        images.append({"icon": sec["deco"], "x": x0 + 0.95, "y": y0 + 0.72, "w": 1.25, "h": 1.25, "order": 2, "hover": [sec["name"]]})
    # every frame has its "?": what it is for, and how to read it
    kind = "grid" if "grid" in sec["opt"] else "tree" if any(q.get("auto") or q.get("adv") for q in sec["quests"]) else "path" if "chain" in sec["opt"] else "free"
    lines = [HOW_TITLE] + ([(sec["why"][0], sec["why"][1])] if sec["why"][0] else []) + [HOW[kind]]
    images.append({"tex": ("hint", color), "x": x0 + width - 0.65, "y": y0 + 0.7, "w": 0.75, "h": 0.75, "order": 2, "hover": lines})


def build_tree(sec, x0, y0, images, quests, width):
    """A section of objects: the branches follow the recipes."""
    keys = [q["key"] for q in sec["quests"]]
    inside = width - 0.7
    parents = {} if "grid" in sec["opt"] else {k: p for k, p in ((k, tree.DATA["parents"].get(k)) for k in keys) if p in keys}
    pos, w, h = tree.grid(keys, inside) if "grid" in sec["opt"] else tree.layout(keys, parents, inside)
    height = 1.45 + h + 0.2
    head(sec, x0, y0, images, width, height)
    has_children = set(parents.values())
    for i, q in enumerate(sec["quests"]):
        x, y = pos[q["key"]]
        out = {"key": q["key"], "x": round(x0 + (width - w) / 2 + x, 3), "y": round(y0 + 1.45 + y, 3), "color": sec["color"], "icon": q["icon"], "title": q["title"],
               "tasks": q["tasks"], "rewards": q["rewards"], "desc": (q["fr"], q["en"]), "deco": q["icon"], "size": 1.0 if q["key"] in has_children else 0.86}
        for k in ("auto", "adv", "shared", "schemas"):
            if q.get(k):
                out[k] = q[k]
        if i == 0 and "grid" not in sec["opt"]:
            out.update(shape="hexagon", size=1.2)
        if "big" in q["opt"]:
            out.update(shape="rsquare", size=1.15)
        if "gear" in q["opt"]:
            out.update(shape="gear", size=1.2)
        if q["key"] in parents:
            out["deps"] = [parents[q["key"]]]
        quests.append(out)
    return height


TITLES = {}


def layout(ch):
    """The page of a chapter: its sections in columns, its first quest above, its goal below."""
    paths = [s for s in ch["sections"] if is_path(s)]
    secs = [s for s in ch["sections"] if not is_path(s)]
    biggest = max((len(s["quests"]) for s in secs), default=0)
    width = PANEL_W if biggest <= 18 else 11.3 if biggest <= 60 else 14.0
    units, by_mod = [], {}                  # the frames of one mod stay together, one above the other
    for s in secs:
        mod = s["deco"].split(":")[0]
        if mod in by_mod and mod != "minecraft":
            by_mod[mod].append(s)
        else:
            units.append([s])
            by_mod[mod] = units[-1]
    if len(units) < 3 or max(len(u) for u in units) > 4:
        units = [[s] for s in secs]
    road, road_quests, start = [], [], 0.0
    wide = max([path_width(s) for s in paths] + [PANEL_W])
    for s in paths:                         # what to follow comes first, across the page
        start += build_path(s, -wide / 2, start, road, road_quests, wide) + GAP
    best = None
    sizes = [width] + ([18.0, 23.0] if biggest > 40 else [])
    for ncol, width in [(n, w) for w in sizes for n in range(1, min(len(units), 7) + 1)]:        # the page closest to the shape of a screen
        images, quests = list(road), list(road_quests)
        total = ncol * width + (ncol - 1) * GAP
        tops = [start] * ncol
        for unit in units:
            i = min(range(ncol), key=lambda k: (round(tops[k], 2), k))
            for s in unit:
                tops[i] += build_section(s, -total / 2 + i * (width + GAP), tops[i], images, quests, width) + GAP
        score = abs(math.log(max(total, wide if paths else 0) / (max(tops) + 3) / 1.6))
        if best is None or score < best[0]:
            best = (score, images, quests, tops)
    if best is None:
        best = (0, road, road_quests, [start])
    _, images, quests, tops = best
    accent = ch["accent"]
    intro = {"key": ch["key"] + ".intro", "x": 0, "y": -2.0, "shape": "diamond", "size": 2.2, "bold": True, "color": accent, "icon": ch["icon"],
            "title": ch["title"], "subtitle": ch["subtitle"], "desc": (ch["fr"], ch["en"]), "tasks": [{"type": "checkmark", "title": ("C'est parti", "Let's go")}],
            "rewards": [{"type": "xp", "xp": 10}], "banner": ch["wall"]}
    images.append({"tex": ("halo", accent), "x": 0, "y": -2.0, "w": 4.0, "h": 4.0, "order": -3})
    for k in (-1, 1):
        images.append({"tex": ("line", 5.0, accent), "x": k * 4.4, "y": -2.0, "w": 5.0, "h": 0.28, "order": -4})
    if ch.get("goal"):
        goal = dict(ch["goal"])
        goal.update(x=0, y=max(tops) + 1.1)
        images.append({"tex": ("halo", goal["color"]), "x": 0, "y": goal["y"], "w": 5.0, "h": 5.0, "order": -3})
        for k in (-1, 1):
            images.append({"tex": ("line", 5.0, goal["color"]), "x": k * 4.8, "y": goal["y"], "w": 5.0, "h": 0.28, "order": -4})
        goal["deps"] = [q["key"] for q in quests]
        goal["hide_lines"] = True
        quests.append(goal)
    return {"key": ch["key"], "group": ch["group"], "order": ch.get("order", 0), "icon": ch["icon"], "accent": accent, "hl": ch["hl"], "wall": ch["wall"],
            "hide_lines": False, "title": ch["title"], "subtitle": ch["subtitle"], "quests": [intro] + quests, "images": images}


def load(goals=None):
    out = []
    everything = read_all()
    TITLES.update({c["key"]: c["title"][0] for c in everything if c["title"][0] == c["title"][1]})
    for ch in everything:
        if goals and ch["key"] in goals:
            ch["goal"] = goals[ch["key"]]
        ch["order"] = 10 + len(out)
        out.append(layout(ch))
    for name in sorted(MISSING):
        print("no neutral label for", name)
    return out


REPLACED = []


def read_book():
    """book.txt: the chapters in their order, one mod each, and the frames each one takes from the older sheets."""
    registry, chapters, group, ch = {}, [], None, None
    del REPLACED[:]
    path = os.path.join(HERE, "book.txt")
    for no, raw in enumerate(open(path, encoding="utf-8"), 1):
        line, where = raw.rstrip("\n"), "book.txt:%d" % no
        if not line.strip() or line.startswith("#"):
            continue
        if line.startswith("@@ "):
            group = line[3:].strip()
        elif line.startswith("==="):
            k, icon, wall, color, hl, tf, te, sf, se = split(line[3:], 9, where)
            if k in registry:
                raise SheetError(where + ": chapter written twice")
            ch = {"key": k, "group": group, "icon": icon, "wall": wall, "accent": COLORS[color], "hl": hl or "§e", "title": (tf, te or tf), "subtitle": (sf, se),
                  "sections": [], "fr": [], "en": [], "where": where, "takes": []}
            registry[k] = ch
            chapters.append(ch)
        elif line.startswith("-- "):
            REPLACED.extend(line[3:].split())
        elif line.startswith("<< "):
            ch["takes"] += [t for t in re.findall(r"(?:[^\s=]|=\"[^\"]*\")+", line[3:])]
        elif line[0] in "><":
            ch["fr" if line[0] == ">" else "en"].append(style(line[1:].strip()) if line[1:].strip() != "~" else "")
        else:
            raise SheetError(where + ": what is this line? " + line)
    for c in chapters:
        if not c["fr"] or len(c["fr"]) != len(c["en"]):
            raise SheetError("%s: %d French lines, %d English lines" % (c["where"], len(c["fr"]), len(c["en"])))
    return registry, chapters


def move(chapters):
    """"<< chapter.section" brings a whole frame, "chapter.section@mod,mod" only the quests about these mods, ="Name" renames it."""
    every = {s["full"]: s for ch in chapters for s in ch["sections"]}
    taken = {}
    plans = []
    for token in REPLACED:
        full, _, mods = token.partition("@")
        if full not in every:
            raise SheetError("book.txt: no such frame: " + full)
        taken.setdefault(full, []).append((None, full, [m for m in mods.split(",") if m], ""))
    for ch in chapters:
        for token in ch.get("takes", []):
            token, _, name = token.partition("=")
            full, _, mods = token.partition("@")
            if full not in every:
                raise SheetError("%s: no such frame: %s" % (ch["where"], full))
            plans.append((ch, full, [m for m in mods.split(",") if m], name.strip('"')))
            taken.setdefault(full, []).append(plans[-1])

    def about(q):
        t = q["tasks"][0]
        return (q.get("auto") or q.get("adv") or t.get("item") or t.get("advancement") or q["icon"]).split(":")[0]

    new = {ch["key"]: [s for s in ch["sections"] if s["full"] not in taken] for ch in chapters}
    for ch, full, mods, name in plans:
        s = dict(every[full])
        if mods:
            s["quests"] = [q for q in s["quests"] if about(q) in mods]
            if not s["quests"]:
                raise SheetError("%s: nothing about %s in %s" % (ch["where"], mods, full))
            if s["deco"].split(":")[0] not in mods:
                s["deco"] = s["quests"][0]["icon"]
        if name:
            s["name"], s["full"] = (name, name), full + "=" + name
        new[ch["key"]].append(s)
    for full, ps in taken.items():
        got = {q["key"] for p in ps for q in every[full]["quests"] if not p[2] or about(q) in p[2]}
        lost = [q["key"] for q in every[full]["quests"] if q["key"] not in got]
        if lost:
            raise SheetError("quests left behind in %s: %s" % (full, " ".join(lost[:8])))
    for ch in chapters:
        ch["sections"] = new[ch["key"]]
    empty = [c["key"] for c in chapters if not c["sections"] and "takes" in c]
    if empty:
        raise SheetError("chapters without any frame: " + " ".join(empty))
    chapters[:] = [c for c in chapters if c["sections"]]
    old = [s["full"] for c in chapters if "takes" not in c and c["group"] not in ("chemin", "comprendre") for s in c["sections"]]
    if old:
        raise SheetError("frames that no chapter of book.txt takes: " + " ".join(old))


def read_all():
    """Every chapter of every file, in the order of the files ("+==" adds to a chapter of an earlier file)."""
    registry, chapters = read_book()
    for path in sorted(glob.glob(os.path.join(HERE, "sheets", "*.txt"))):
        chapters += read(path, registry)
    move(chapters)
    for ch in chapters:
        seen = {}
        for sec in ch["sections"]:          # an object already asked for elsewhere in the chapter is not asked twice
            for q in sec["quests"]:
                for t in q["tasks"]:
                    if t["type"] == "item" and not q.get("auto") and len(q["tasks"]) == 1:
                        seen.setdefault(t["item"], q["key"])
                    elif t["type"] == "advancement" and not q.get("adv"):
                        seen.setdefault(t["advancement"], q["key"])
        for sec in ch["sections"]:
            kept = []
            for q in sec["quests"]:
                if any(k["key"] == q["key"] for k in kept) or q.get("auto") and seen.setdefault(q["auto"], q["key"]) != q["key"] \
                        or q.get("adv") and seen.setdefault(q["adv"], q["key"]) != q["key"]:
                    continue
                kept.append(q)
            sec["quests"] = kept
        ch["sections"] = [s for s in ch["sections"] if s["quests"]]
    return chapters
