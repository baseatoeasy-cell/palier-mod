#!/usr/bin/env python3
"""
Behemoon quests generator.

Writes, from the quest data in chapters_*.py:
  dist/quests/config/ftbquests/quests/...        FTB Quests 2001.4.x files (data, groups, chapters, reward tables)
  dist/quests/kubejs/assets/behemoon/lang/*.json  texts (fr_fr, fr_ca, en_us), every text is a {key}
  src/main/resources/data/paliers/advancements/conditions/*.json
                                                  one hidden advancement per tier condition (granted by Paliers)

IDs are derived from the quest keys (stable): regenerating never breaks the players' progress
as long as a key is not renamed.

Usage: python3 tools/quests/build_quests.py   (from the repository root)
"""
import hashlib
import json
import os
import re
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import content  # noqa: E402
import art  # noqa: E402
import loot  # noqa: E402
import tree  # noqa: E402
import schemas  # noqa: E402
import sheet  # noqa: E402
import walls  # noqa: E402

OUT = os.path.join(ROOT, "dist", "quests")
QUESTS = os.path.join(OUT, "config", "ftbquests", "quests")
LANG = os.path.join(OUT, "kubejs", "assets", "behemoon", "lang")
ADV = os.path.join(ROOT, "src", "main", "resources", "data", "paliers", "advancements", "conditions")
TEX = os.path.join(OUT, "kubejs", "assets", "behemoon", "textures", "quests")
THEME = os.path.join(OUT, "kubejs", "assets", "ftbquests", "ftb_quests_theme.txt")
# the resource pack wins over mod resources (KubeJS assets may not), so the theme is written there too
THEME_PACK = os.path.join(ROOT, "resourcepack", "assets", "ftbquests", "ftb_quests_theme.txt")
SHOTS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "shots")


# ---------------------------------------------------------------- ids

def hex_id(*parts):
    """16 hex digits, first one below 8 (fits in a signed long, needed for reward table ids)."""
    h = hashlib.sha1(("behemoon:" + "/".join(parts)).encode()).hexdigest().upper()[:16]
    return "%X" % (int(h[0], 16) & 7) + h[1:]


def long_id(hex_string):
    return int(hex_string, 16)


# ---------------------------------------------------------------- SNBT writer

def snbt(value, indent=0):
    tab = "\t"
    if isinstance(value, Raw):
        return value.text
    if isinstance(value, bool):
        return "true" if value else "false"
    if isinstance(value, int):
        return str(value)
    if isinstance(value, float):
        return repr(value) + "d"
    if isinstance(value, str):
        return json.dumps(value, ensure_ascii=False)
    if isinstance(value, list):
        if not value:
            return "[ ]"
        if all(isinstance(v, str) for v in value) and len(value) == 1:
            return "[" + snbt(value[0]) + "]"
        inner = "\n".join(tab * (indent + 1) + snbt(v, indent + 1) for v in value)
        return "[\n" + inner + "\n" + tab * indent + "]"
    if isinstance(value, dict):
        if not value:
            return "{ }"
        lines = []
        for k in sorted(value):
            lines.append(tab * (indent + 1) + k + ": " + snbt(value[k], indent + 1))
        return "{\n" + "\n".join(lines) + "\n" + tab * indent + "}"
    raise TypeError(type(value))


class Lines(list):
    """A list of strings, one per line."""


class Raw:
    def __init__(self, text):
        self.text = text


def item(id_, count=1):
    special = tree.DATA["items"].get(id_, {})
    if "tag" in special:
        return {"Count": Raw("%db" % count), "id": special["id"], "tag": special["tag"]}
    return {"Count": Raw("%db" % count), "id": id_}


def icon(value):
    """"tex:name" = one of our textures (FTB Quests custom icon), anything else = an item id."""
    if value.startswith("tex:"):
        return {"Count": Raw("1b"), "id": "ftbquests:custom_icon",
                "tag": {"Icon": "behemoon:textures/quests/%s.png" % value[4:]}}
    if "tag" in tree.DATA["items"].get(value, {}):
        return item(value)
    return value


def colored(key, color, bold=False):
    """JSON text: translated key in an exact hex color (FTB Quests reads raw JSON titles)."""
    j = {"translate": key, "color": color}
    if bold:
        j["bold"] = True
    return json.dumps(j, ensure_ascii=False)


def named(frame, label, w, halo):
    """The light behind the object and the name of the frame, drawn on the frame itself (one picture less to send)."""
    scale = frame.size[0] / w
    out = frame.copy()
    side = round(2.2 * scale)
    light = halo.convert("RGBA").resize((side, side), 1)
    light.putalpha(light.getchannel("A").point(lambda a: a * 150 // 255))
    x, y = round((0.95 - 1.1) * scale), round((0.75 - 1.1) * scale)
    light = light.crop((-x, -y, side, side))
    out.alpha_composite(light.crop((0, 0, min(light.size[0], out.size[0]), min(light.size[1], out.size[1]))), (0, 0))
    if label:
        room_w, tall = (w - 2.9) * scale, 0.62 * scale
        k = min(tall / label.size[1], room_w / label.size[0])
        label = label.resize((max(1, round(label.size[0] * k)), max(1, round(label.size[1] * k))), 0 if k >= 1 else 1)
        out.alpha_composite(label, (round(1.75 * scale), round(0.75 * scale - label.size[1] / 2)))
    return out


class Textures:
    def __init__(self):
        self.images = {}
        self.short = {}

    def add(self, name, img):
        self.images[name] = img
        return "behemoon:textures/quests/%s.png" % name

    def make(self, spec):
        """spec: ("frame", w, h, rgb) | ("halo", rgb) | ("divider", w, rgb) | a name already added."""
        if isinstance(spec, str):
            if spec not in self.images:
                raise SystemExit("unknown texture " + spec)
            return "behemoon:textures/quests/%s.png" % spec
        # the name of each picture travels with the book: as short as possible
        n = int(hashlib.sha1(repr(spec).encode()).hexdigest(), 16)
        name = "~" + "".join("0123456789abcdefghijklmnopqrstuvwxyz"[n // 36 ** k % 36] for k in range(5))
        if self.short.setdefault(name, spec) != spec:
            raise SystemExit("two pictures share the name " + name)
        if name not in self.images:
            kind = spec[0]
            if kind == "frame":
                self.images[name] = art.frame(*spec[1:4])
                if len(spec) > 4:
                    self.images[name] = named(self.images[name], art.label(spec[4], spec[3]) if spec[4] else None, spec[1], art.halo(spec[3]))
            elif kind == "halo":
                self.images[name] = art.halo(spec[1])
            elif kind == "arrow":
                self.images[name] = art.arrow(*spec[1:])
            elif kind == "line":
                self.images[name] = art.divider(spec[1], spec[2], diamond=False)
            elif kind == "divider":
                self.images[name] = art.divider(spec[1], spec[2])
            elif kind == "label":
                self.images[name] = art.label(spec[1], spec[2])
            elif kind == "hint":
                self.images[name] = art.hint(spec[1])
            else:
                raise SystemExit("unknown texture kind " + kind)
        return "behemoon:q/%s.png" % name[1:]

    def size(self, ref):
        return self.images["~" + ref[len("behemoon:q/"):-4] if ref.startswith("behemoon:q/") else ref[len("behemoon:textures/quests/"):-4]].size

    def save(self, folder):
        os.makedirs(folder, exist_ok=True)
        for name, img in self.images.items():
            path = os.path.join(folder, "..", "..", "q", name[1:] + ".png") if name[0] == "~" else os.path.join(folder, name + ".png")
            os.makedirs(os.path.dirname(path), exist_ok=True)
            img.save(path)


# ---------------------------------------------------------------- texts

class Texts:
    def __init__(self):
        self.lang = {"fr": {}, "en": {}}

    def put(self, key, fr, en):
        if key in self.lang["fr"]:
            raise SystemExit("duplicate key " + key)
        # translated strings are format strings: a single % must be written %%
        self.lang["fr"][key] = fr.replace("%", "%%")
        self.lang["en"][key] = en.replace("%", "%%")
        return "{" + key + "}"

    def once(self, key, fr, en):
        """The same line used by many quests."""
        return "{" + key + "}" if key in self.lang["fr"] else self.put(key, fr, en)

    def lines(self, key, fr, en):
        """Description lines: one key per line, "" stays an empty line (not translated)."""
        if len(fr) != len(en):
            raise SystemExit("%s: %d French lines, %d English lines" % (key, len(fr), len(en)))
        out = []
        n = 0
        for a, b in zip(fr, en):
            if a == "" and b == "":
                out.append("")
                continue
            if a == b == "{@pagebreak}":
                out.append(a)
                continue
            n += 1
            out.append(self.put("%s.%d" % (key, n), a, b))
        return out


    def expand(self, text, lang):
        """Our own keys replaced by their text; the game's keys stay."""
        table = self.lang[lang]
        while True:
            new = re.sub(r"\{(behemoon\.[^}]+)\}", lambda m: table[m[1]] if m[1] in table else m[0], text)
            if new == text:
                return text
            text = new

    def short(self, kind, name, text):
        """The whole quest book is sent to each player in one message of 1 MiB at most: a quest only carries
        very short keys, and everything else stays in the language files."""
        n, tail = long_id(hex_id("text", kind, name)), ""
        for _ in range(6):
            n, digit = divmod(n, 36)
            tail += "0123456789abcdefghijklmnopqrstuvwxyz"[digit]
        key = "b" + kind + tail
        fr, en = self.expand(text, "fr"), self.expand(text, "en")
        if key in self.lang["fr"] and self.lang["fr"][key] != fr:
            raise SystemExit("two texts share the key " + key)
        self.lang["fr"][key], self.lang["en"][key] = fr, en
        return "{" + key + "}"

    def page(self, name, lines):
        """A description: the pictures alone on their line, the text between them in one piece."""
        out, block = [], []

        def flush():
            while block and not block[-1]:
                block.pop()
            if block:
                out.append(self.short("d", "%s.%d" % (name, len(out)), "\n§r".join(block)))
            block.clear()

        for line in lines:
            if line.startswith("{image:"):
                flush()
                out.append(self.short("i", line, line))
            elif line == "{@pagebreak}":
                flush()
                out.append(line)
            elif line or block:
                block.append(line)
        flush()
        return out

    def prune(self, used):
        """The keys that only served to write other texts are not written."""
        for table in self.lang.values():
            for k in [k for k in table if k.startswith("behemoon.") and k not in used]:
                del table[k]


def colored_text(text, color):
    """The same as colored(), for a text that goes through a language file."""
    return "§" + color + text


DRAWINGS = schemas.read()
SEEN = set()


def recipe_of(q):
    """The object whose recipe is drawn above the text: the one the quest asks for, when it asks for a single kind."""
    items = [t["item"] for t in q["tasks"] if t["type"] == "item"]
    if len(q["tasks"]) != 1 or len(items) != 1 or "tag" in tree.DATA["items"].get(items[0], {}) or items[0].startswith(("comb:", "model:")):
        return None
    return items[0] if "norecipe" not in q.get("opt", ()) else None


SMALL = 0.86      # size of the objects at the end of a branch: the usual one
PICTURES = []
NET = []          # bytes of each chapter and table on the network, counted as FTB Quests writes them


def text_size(value):
    return len(value.encode()) + (1 if len(value) < 128 else 2)


def item_size(value):
    return 5 + (len(json.dumps(value["tag"])) if isinstance(value, dict) and "tag" in value else 0)


def net_object(o):
    return 9 + (text_size(o["title"]) if "title" in o else 0) + (item_size(o["icon"]) if "icon" in o else 0)


def net_reward(r):
    return net_object(r) + 6 + (8 if "table_id" in r else 0) + (item_size(r["item"]) + 3 if "item" in r else 0) + (3 if "xp" in r else 0)


def net_chapter(c):
    size = net_object(c) + text_size(c["filename"]) + 60 + sum(text_size(t) for t in c.get("subtitle", []))
    for im in c.get("images", []):
        PICTURES.append(text_size(im["image"]) + 63)
        size += 40 + text_size(im["image"]) + 12 + 1 + sum(text_size(t) for t in im.get("hover", [])) + text_size(im.get("click", "")) + 10
    for q in c["quests"]:
        size += net_object(q) + 34 + text_size(q.get("shape", "")) + 1 + sum(text_size(t) for t in q.get("description", [])) + 8 * len(q.get("dependencies", [])) \
            + (8 if "size" in q else 0) + (text_size(q["subtitle"]) if "subtitle" in q else 0)
        for t in q["tasks"]:
            size += net_object(t) + 5 + (item_size(t["item"]) if "item" in t else 0) + (text_size(t["advancement"]) + 1 if "advancement" in t else 0) \
                + text_size(t.get("entity", "")) + text_size(t.get("dimension", "")) + 4
        size += sum(net_reward(r) for r in q["rewards"])
    return size


def net_table(t):
    return net_object(t) + 80 + sum(net_reward(r) + 8 for r in t["rewards"])


# ---------------------------------------------------------------- build

def build_task(t, qkey, i, texts):
    tid = hex_id(qkey, "task", str(i))
    task = {"id": tid}
    kind = t["type"]
    task["type"] = kind
    if kind == "item":
        task["item"] = item(t["item"])
        if "tag" in task["item"]:
            task["match_nbt"] = True
            task["weak_nbt_match"] = True
        if t.get("count", 1) > 1:
            task["count"] = Raw("%dL" % t["count"])
    elif kind == "advancement":
        task["advancement"] = t["advancement"]
        task["criterion"] = ""
    elif kind == "kill":
        task["entity"] = t["entity"]
        task["value"] = Raw("%dL" % t.get("value", 1))
    elif kind == "dimension":
        task["dimension"] = t["dimension"]
    elif kind == "checkmark":
        pass
    else:
        raise SystemExit("unknown task type " + kind)
    if "title" in t:
        task["title"] = texts.short("t", t["title"][0] + "/" + t["title"][1], texts.put("behemoon.quest.%s.task%d" % (qkey, i), t["title"][0], t["title"][1]))
    return task


def build_reward(r, qkey, i, tables, chapter):
    rid = hex_id(qkey, "reward", str(i))
    kind = r["type"]
    if kind == "find":        # small and medium ones are given at once, large ones open the draw
        kind = "loot" if r["size"] == "l" else "random"
        r = {"table": "find_%s_%s" % (loot.theme(chapter), r["size"])}
    reward = {"id": rid, "type": kind}
    if kind == "xp":
        reward["xp"] = r["xp"]
    elif kind == "item":
        reward["item"] = item(r["item"])
        if r.get("count", 1) > 1:
            reward["count"] = r["count"]
    elif kind in ("loot", "random"):
        reward["table_id"] = Raw("%dL" % long_id(tables[r["table"]]))
    else:
        raise SystemExit("unknown reward type " + kind)
    return reward


def with_find(rewards):
    """Every quest gives something at random: quests with only experience get a find of the matching size."""
    if any(r["type"] in ("find", "loot", "random") for r in rewards):
        return rewards
    points = sum(r.get("xp", 0) for r in rewards if r["type"] == "xp")
    if points <= 10 and rewards:
        return rewards
    return [{"type": "find", "size": "s" if points <= 50 else "m" if points <= 125 else "l"}] + rewards


def names_of(texts):
    """The lines shared by every object of the trees."""
    texts.once("behemoon.q.made", "§7Fabrication :§r", "§7Made with:§r")
    texts.once("behemoon.q.jei", "§8Clique sur l'objet, à gauche : JEI montre sa recette, et à quoi il sert.", "§8Click the object, on the left: JEI shows its recipe and what it is for.")
    texts.once("behemoon.q.adv", "§8Un progrès du mod : il se valide tout seul quand tu le réussis.", "§8One of the mod's advancements: it completes by itself once you succeed.")
    texts.once("behemoon.q.breed", "§7Deux abeilles à réunir :", "§7Two bees to breed:")
    texts.once("behemoon.q.convert", "§7Donne à cette abeille :", "§7Give this bee:")
    texts.once("behemoon.q.nest", "§7Elle vient d'un nid posé dehors :", "§7It comes from a nest placed outside:")
    texts.once("behemoon.q.flower", "§7Sa fleur, à poser près de la ruche :", "§7Its flower, to place near the hive:")
    texts.once("behemoon.q.drops", "§7Le fabricateur peut en tirer :", "§7The fabricator can turn it into:")
    for kind in tree.METHODS:
        k, fr, en = tree.method(kind)
        texts.once("behemoon.q." + k, fr, en)


def object_lines(q, texts, hl):
    """Explanation, recipe in one line, reminder that a click opens JEI."""
    data = tree.DATA["items"].get(q["auto"], {})
    desc = []
    if q["desc"][0]:
        key = "behemoon.quest.%s.desc" % (q.get("shared") or q["key"])
        desc += [texts.once(key, q["desc"][0][0].replace("§e", hl), q["desc"][1][0].replace("§e", hl)), ""]
    if data.get("r"):
        how, parts = data["r"]
        how = "{%s}" % how[1:] if how.startswith("@") else "{behemoon.q.m.%s}" % how
        desc += ["{behemoon.q.made} %s%s" % (hl, how), "§7" + ", ".join("{%s}%s" % (k, " ×%d" % n if n > 1 else "") for k, n in parts), ""]
    if data.get("x"):
        desc += data["x"] + [""]
    return desc + ["{behemoon.q.jei}"]


def adv_text(value):
    return "{%s}" % value[2:] if value.startswith("k:") else value.replace("{", "(").replace("}", ")").replace("&", "+")


def base_textures():
    tex = Textures()
    tex.add("background", art.background())
    tex.add("icon", art.menu_icon())
    tex.add("banner_welcome", art.welcome_banner())
    for name, img in art.tier_icons().items():
        tex.add(name, img)
    tex.add("eclipse", art.eclipse())
    tex.add("panel", art.panel_tile())
    tex.add("sun_ring", art.sun_ring_icon())
    tex.add("q_seleniens", art.mystery_icon((79, 224, 198), (220, 255, 245), (20, 70, 64)))
    tex.add("q_legion", art.mystery_icon((255, 90, 79), (255, 200, 120), (60, 10, 14)))
    import menu3
    tex.add("logo", menu3.tri_logo())
    for name in ("welcome", "tiers", "moon", "first_steps", "default"):
        tex.add("wall/" + name, getattr(art, "wall_" + name)())
    for name in walls.SCENES:
        tex.add("wall/" + name, walls.make(name))
        tex.add("banner/" + name, walls.banner(name))
    tex.add("crescent", art.crescent())
    for t in ("seleniens", "croissant", "legion"):
        tex.add("land_" + t, art.fade_edges(art.territory(t)))
    return tex


def shot_line(name, accent, tex):
    """A screenshot line for a description, if tools/quests/shots/<name>.png exists (else nothing)."""
    for ext in (".png", ".jpg", ".jpeg"):
        path = os.path.join(SHOTS, name + ext)
        if os.path.exists(path):
            img = art.framed_shot(path, accent)
            ref = tex.add("shots/" + name, img)
            height = round(224 * img.size[1] / img.size[0])
            return ["{image:%s width:224 height:%d align:center}" % (ref, height), ""]
    return []


def main():
    texts = Texts()
    tex = base_textures()
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    os.makedirs(os.path.join(QUESTS, "chapters"))
    os.makedirs(os.path.join(QUESTS, "reward_tables"))
    os.makedirs(LANG)

    # book title: tri-color, like the logo
    texts.put("behemoon.quests.title", *content.BOOK_TITLE)
    title = json.dumps(["", {"text": "Behe", "color": art.hexc(art.TURQUOISE), "bold": True},
                        {"text": "mo", "color": art.hexc(art.VIOLET), "bold": True},
                        {"text": "on", "color": art.hexc(art.SCARLET), "bold": True}])
    walls_of = {}
    data = {
        "default_autoclaim_rewards": "disabled",
        "default_consume_items": False,
        "default_quest_disable_jei": False,
        "default_quest_shape": "circle",
        "default_reward_team": False,
        "detection_delay": 20,
        "disable_gui": False,
        "drop_loot_crates": False,
        "emergency_items_cooldown": 300,
        "grid_scale": 0.5,
        "icon": icon("tex:icon"),
        "lock_message": "",
        "loot_crate_no_drop": {"boss": 0, "monster": 0, "passive": 0},
        "pause_game": False,
        "progression_mode": "flexible",
        "title": title,
        "version": 13,
    }
    write(os.path.join(QUESTS, "data.snbt"), data)

    chapters = content.all_chapters(sheet)
    chapter_ids = {ch["key"]: hex_id("chapter", ch["key"]) for ch in chapters}

    # reward tables
    tables = {}
    for t_index, t in enumerate(content.TABLES):
        tid = hex_id("table", t["key"])
        tables[t["key"]] = tid
        rewards = []
        for j, r in enumerate(t["rewards"]):
            entry = {"id": hex_id("table", t["key"], str(j)), "type": "item", "item": item(r["item"])}
            if r.get("count", 1) > 1:
                entry["count"] = r["count"]
            if r.get("weight", 1) != 1:
                entry["weight"] = float(r["weight"])
            rewards.append(entry)
        key = "behemoon.loot.%s" % t["key"]
        texts.put(key, *t["title"])
        table = {
            "id": tid,
            "title": colored(key, art.hexc(t["text_color"]), True),
            "icon": icon(t["icon"]),
            "loot_size": t.get("loot_size", 1),
            "order_index": t_index,
            "rewards": rewards,
            "loot_crate": {
                "string_id": "behemoon_" + t["key"],
                "color": t["color"],
                "glow": True,
                "drops": {"boss": 0, "monster": 0, "passive": 0},
            },
        }
        write(os.path.join(QUESTS, "reward_tables", t["key"] + ".snbt"), table)

    for n, (tkey, ticon, fr, en, rewards) in enumerate(loot.tables()):
        tables[tkey] = hex_id("table", tkey)
        key = "behemoon.loot.%s" % tkey
        texts.put(key, fr, en)
        entries = []
        for item_id, amount, weight in rewards:
            entry = {"id": hex_id("table", tkey, item_id), "type": "item", "item": item(item_id), "weight": float(weight)}
            if amount > 1:
                entry["count"] = amount
            entries.append(entry)
        NET.append(80 + sum(35 for _ in entries))
        write(os.path.join(QUESTS, "reward_tables", tkey + ".snbt"), {
            "id": tables[tkey], "title": colored(key, {"s": "#CFE3D2", "m": "#8FD3FF", "l": "#FFC94A"}[tkey[-1]]), "icon": ticon, "loot_size": 1,
            "order_index": len(content.TABLES) + n, "rewards": entries})
    names_of(texts)

    # groups
    groups = []
    group_ids = {}
    for g in content.GROUPS:
        gid = hex_id("group", g["key"])
        group_ids[g["key"]] = gid
        key = "behemoon.group.%s" % g["key"]
        texts.put(key, *g["title"])
        groups.append({"id": gid, "title": colored(key, art.hexc(g["color"]), True)})
    write(os.path.join(QUESTS, "chapter_groups.snbt"), {"chapter_groups": groups})

    # one wallpaper per chapter: the same landscape seen in another light when several mods share it
    first = {}
    for ch in chapters:
        if "wall" in ch:
            name = "wall/" + ch["wall"]
            if first.setdefault(name, ch["accent"]) != ch["accent"]:
                name = "%s_%02x%02x%02x" % (name, *ch["accent"])
                if name not in tex.images:
                    tex.add(name, art.tinted(tex.images["wall/" + ch["wall"]], ch["accent"]))
            walls_of[ch["key"]] = tex.make(name)

    # chapters
    quest_ids = {}
    for ch in chapters:
        for q in ch["quests"]:
            if q["key"] in quest_ids:
                raise SystemExit("duplicate quest key " + q["key"])
            quest_ids[q["key"]] = hex_id("quest", q["key"])
    count = 0
    for ch in chapters:
        ckey = ch["key"]
        accent = ch["accent"]
        hl = ch.get("hl", "§e")
        texts.put("behemoon.chapter.%s.title" % ckey, *ch["title"])
        chapter = {
            "default_hide_dependency_lines": ch.get("hide_lines", False),
            "default_min_width": 300,
            "default_quest_size": SMALL,
            "default_quest_shape": "",
            "filename": ckey,
            "group": group_ids[ch["group"]],
            "icon": icon(ch["icon"]),
            "id": hex_id("chapter", ckey),
            "order_index": ch["order"],
            "progression_mode": "flexible",
            "quest_links": [],
            "title": colored("behemoon.chapter.%s.title" % ckey, art.hexc(accent)),
            "subtitle": [texts.put("behemoon.chapter.%s.subtitle" % ckey, *ch["subtitle"])],
        }
        images = []
        for n_im, im in enumerate(ch.get("images", [])):
            if "title" in im:
                key = texts.short("t", "%s.%s" % im["title"], texts.once("behemoon.frame.%s" % hex_id("frame", *im["title"]), *im["title"]))[1:-1]
                ref = "paliers:title/%s/%02x%02x%02x.png" % ((key,) + tuple(c + (255 - c) * 35 // 100 for c in im["color"]))
            else:
                ref = "item:" + im["icon"] if "icon" in im and not im["icon"].startswith("tex:") else tex.make(im["icon"][4:] if "icon" in im else im["tex"])
            if "w" not in im:       # the width follows the drawing
                tw, th = tex.size(ref)
                im["w"] = min(round(im["h"] * tw / th, 3), 5.0)
                im["h"] = round(im["w"] * th / tw, 3)
            if im.get("left"):
                im["x"] = im["x"] + im["w"] / 2
            entry = {
                "image": ref,
                "x": float(im["x"]), "y": float(im["y"]),
                "width": float(im["w"]), "height": float(im["h"]),
                "rotation": 0.0,
            }
            if im.get("hover"):
                entry["hover"] = Lines([texts.short("h", "%s.%d.%d" % (ckey, n_im, k), texts.put("behemoon.hover.%s.%d.%d" % (ckey, n_im, k), *t))[1:-1]
                                        for k, t in enumerate(im["hover"])])
            if im.get("click"):
                entry["click"] = "#" + chapter_ids[im["click"]]
            if im.get("quest"):     # FTB Quests only shows the text of a picture that can be clicked
                entry["click"] = "#" + quest_ids[im["quest"]]
            if im.get("alpha", 255) != 255:
                entry["alpha"] = im["alpha"]
            if im.get("order"):
                entry["order"] = im["order"]
            images.append(entry)
        if images:
            chapter["images"] = images
        quests = []
        for q in ch["quests"]:
            qkey = q["key"]
            color = q.get("color", accent)
            quest = {
                "id": quest_ids[qkey],
                "x": float(q["x"]),
                "y": float(q["y"]),
                "tasks": [build_task(t, qkey, i, texts) for i, t in enumerate(q["tasks"])],
                "rewards": [build_reward(r, qkey, i, tables, qkey.split(".")[0]) for i, r in enumerate(with_find(q.get("rewards", [])))],
            }
            if q["title"]:
                texts.put("behemoon.quest.%s.title" % qkey, *q["title"])
                quest["title"] = texts.short("q", qkey, colored_text(("§l" if q.get("bold") else "") + "{behemoon.quest.%s.title}" % qkey, art.hexc(color)))
            elif q.get("auto"):
                name = tree.DATA["items"].get(q["auto"], {}).get("n")
                if name:
                    quest["title"] = texts.short("q", qkey, colored_text("{%s}" % name, art.hexc(color)))
            elif q.get("adv"):
                d = tree.DATA["adv"][q["adv"]]
                if d.get("title", "").startswith("k:"):
                    quest["title"] = texts.short("q", qkey, colored_text("{%s}" % d["title"][2:], art.hexc(color)))
                elif d.get("title"):
                    quest["title"] = colored_text(d["title"], art.hexc(color))
            if "subtitle" in q:
                quest["subtitle"] = texts.short("s", qkey, texts.put("behemoon.quest.%s.subtitle" % qkey, *q["subtitle"]))
            desc = []
            for line in q.get("images_top", []):
                desc += ["{image:%s width:%d height:%d align:center}" % (tex.make(line[0]), line[1], line[2]), ""]
            if "shot" in q:
                desc += shot_line(q["shot"], color, tex)
            if q.get("banner"):
                desc += ["{image:%s width:240 height:84 align:center}" % tex.make("banner/" + q["banner"]), ""]
            elif q.get("schemas") or recipe_of(q):
                for name in q.get("schemas") or ():
                    if name not in DRAWINGS:
                        raise SystemExit("%s: unknown drawing %s" % (qkey, name))
                    d = DRAWINGS[name]
                    desc += ["{image:paliers:schema/%s.png width:%d height:%d align:center}" % (name, d["w"], d["h"]), ""]
                    SEEN.add(name)
                if recipe_of(q):
                    desc += ["{image:paliers:recipe/%s.png width:150 height:62 align:center}" % recipe_of(q).replace(":", "/", 1), ""]
            elif q.get("deco") and not q["deco"].startswith(("tex:", "comb:", "model:")):
                desc += ["{image:item:%s width:40 height:40 align:center}" % q["deco"], ""]
            tier = next((t["advancement"].split("/")[1].split("_")[0] for t in q["tasks"]
                         if t.get("advancement", "").startswith("paliers:conditions/")), None)
            if tier and "deco" in q:
                desc += [texts.once("behemoon.condition." + tier, *content.CONDITION_OF[tier]), ""]
            if q.get("auto"):
                desc += object_lines(q, texts, hl)
            elif q.get("adv"):
                d = tree.DATA["adv"][q["adv"]]
                if d.get("description"):
                    desc += [adv_text(d["description"]), ""]
                desc += ["{behemoon.q.adv}"]
            elif "desc" in q:
                fr = [l.replace("§e", hl) for l in q["desc"][0]]
                en = [l.replace("§e", hl) for l in q["desc"][1]]
                desc += texts.lines("behemoon.quest.%s.desc" % qkey, fr, en)
            if desc:
                quest["description"] = Lines(texts.page(qkey, desc))
            if "icon" in q and not q.get("auto"):
                quest["icon"] = icon(q["icon"])
            if "shape" in q:
                quest["shape"] = q["shape"]
            if q.get("size", 1.0) != SMALL:
                quest["size"] = float(q.get("size", 1.0))
            if q.get("deps"):
                quest["dependencies"] = [quest_ids[d] for d in q["deps"]]
            if q.get("optional"):
                quest["optional"] = True
            if q.get("hide_lines"):
                quest["hide_dependency_lines"] = True
            quests.append(quest)
            count += 1
        chapter["quests"] = quests
        NET.append(net_chapter(chapter))
        write(os.path.join(QUESTS, "chapters", ckey + ".snbt"), chapter)

    prune_and_measure(texts, chapters)

    # lang files
    for name, lang in (("fr_fr", "fr"), ("fr_ca", "fr"), ("en_us", "en")):
        with open(os.path.join(LANG, name + ".json"), "w", encoding="utf-8") as f:
            json.dump(texts.lang[lang], f, ensure_ascii=False, indent=2, sort_keys=True)
            f.write("\n")

    # the drawings, drawn in the game by Paliers with the real objects
    folder = os.path.join(OUT, "kubejs", "assets", "behemoon", "schemas")
    os.makedirs(folder)
    for name, d in DRAWINGS.items():
        with open(os.path.join(folder, name + ".json"), "w", encoding="utf-8") as f:
            json.dump(d, f, ensure_ascii=False, separators=(",", ":"))
    search_index(chapters, chapter_ids)
    print("%d drawings, not used: %s" % (len(DRAWINGS), " ".join(sorted(set(DRAWINGS) - SEEN)) or "none"))

    # textures and theme
    tex.save(TEX)
    os.makedirs(os.path.dirname(THEME), exist_ok=True)
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "theme.txt"), encoding="utf-8") as f:
        theme = f.read()
    theme += "\n// one wallpaper per chapter\n"
    for ch in chapters:
        if "wall" in ch:
            theme += "[%s]\nbackground: %s\n\n" % (hex_id("chapter", ch["key"]), walls_of[ch["key"]])
    for path in (THEME, THEME_PACK):
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            f.write(theme)

    # condition advancements (hidden, no display)
    conditions = condition_ids()
    if os.path.isdir(ADV):
        shutil.rmtree(ADV)
    os.makedirs(ADV)
    for cid in conditions:
        with open(os.path.join(ADV, cid + ".json"), "w", encoding="utf-8") as f:
            json.dump({"criteria": {"met": {"trigger": "minecraft:impossible"}}}, f, indent=2)
            f.write("\n")

    for ch in chapters:
        for q in ch["quests"]:
            for t in q["tasks"]:
                adv = t.get("advancement", "")
                if adv.startswith("paliers:conditions/") and adv.split("/", 1)[1] not in conditions:
                    raise SystemExit("unknown condition in %s: %s" % (q["key"], adv))

    print("%d chapters, %d quests, %d texts, %d textures, %d condition advancements -> %s"
          % (len(chapters), count, len(texts.lang["fr"]), len(tex.images), len(conditions), OUT))


def search_index(chapters, chapter_ids):
    """What the search bar of Paliers reads (client/QuestSearch): the chapters, their frames and the mods each one speaks of."""
    groups = {g["key"]: g["title"] for g in content.GROUPS}

    def mods(quests):
        found = {}
        for q in quests:
            names = {str(t.get(k)).partition(":")[0] for t in q["tasks"] for k in ("item", "entity", "advancement", "dimension") if ":" in str(t.get(k) or "")}
            for ns in names - {"minecraft", "paliers", "behemoon", "ftbquests"}:
                found[ns] = found.get(ns, 0) + 1
        return found

    out = []
    for ch in chapters:
        if ch["key"] == "sommaire":
            continue
        entry = {"id": chapter_ids[ch["key"]], "t": list(ch["title"]), "g": list(groups[ch["group"]]), "c": "%02x%02x%02x" % tuple(ch["accent"]), "f": []}
        if not ch["icon"].startswith("tex:"):
            entry["i"] = ch["icon"]
        entry["m"] = mods(ch["quests"])
        for im in ch.get("images", []):
            if "frame" in im:
                f = im["frame"]
                frame = {"t": list(f["name"]), "x": round(im["x"], 2), "y": round(im["y"], 2),
                         "m": mods([q for q in ch["quests"] if q["key"].startswith(f["key"] + ".")])}
                if f["icon"] and not f["icon"].startswith("tex:"):
                    frame["i"] = f["icon"]
                entry["f"].append(frame)
        out.append(entry)
    with open(os.path.join(OUT, "kubejs", "assets", "behemoon", "search.json"), "w", encoding="utf-8") as f:
        json.dump({"chapters": out}, f, ensure_ascii=False, separators=(",", ":"))


def prune_and_measure(texts, chapters):
    """Removes the unused keys, then checks that the book fits in the one message that carries it to the players."""
    used, size = set(), 2000 + sum(NET)
    for folder, _, files in os.walk(QUESTS):
        for name in files:
            with open(os.path.join(folder, name), encoding="utf-8") as f:
                used.update(re.findall(r"behemoon\.[\w.]+", f.read()))
    for table in texts.lang.values():
        for value in table.values():
            used.update(re.findall(r"behemoon\.[\w.]+", value))
    texts.prune(used)
    print("message to the players: %d KB of 8192 (%d of them for the biggest chapter)" % (size / 1024, max(NET) / 1024), "pictures", sum(PICTURES) // 1024)
    if size > 3 * 1024 * 1024:      # the game stops at 1 MB, Paliers lifts it to 8 (BigMessageMixin); beyond 3 the login would feel slow
        raise SystemExit("the quest book is too big to be sent")


def condition_ids():
    with open(os.path.join(ROOT, "src", "main", "resources", "paliers", "default_config.json"), encoding="utf-8") as f:
        cfg = json.load(f)
    return [c["id"] for p in cfg["paliers"] for c in p["conditions"]]


def write(path, value):
    with open(path, "w", encoding="utf-8") as f:
        f.write(snbt(value) + "\n")


if __name__ == "__main__":
    main()
