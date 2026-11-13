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
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import content  # noqa: E402
import art  # noqa: E402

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


class Raw:
    def __init__(self, text):
        self.text = text


def item(id_, count=1):
    return {"Count": Raw("%db" % count), "id": id_}


def icon(value):
    """"tex:name" = one of our textures (FTB Quests custom icon), anything else = an item id."""
    if value.startswith("tex:"):
        return {"Count": Raw("1b"), "id": "ftbquests:custom_icon",
                "tag": {"Icon": "behemoon:textures/quests/%s.png" % value[4:]}}
    return value


def colored(key, color, bold=False):
    """JSON text: translated key in an exact hex color (FTB Quests reads raw JSON titles)."""
    j = {"translate": key, "color": color}
    if bold:
        j["bold"] = True
    return json.dumps(j, ensure_ascii=False)


class Textures:
    def __init__(self):
        self.images = {}

    def add(self, name, img):
        self.images[name] = img
        return "behemoon:textures/quests/%s.png" % name

    def make(self, spec):
        """spec: ("frame", w, h, rgb) | ("halo", rgb) | ("divider", w, rgb) | a name already added."""
        if isinstance(spec, str):
            if spec not in self.images:
                raise SystemExit("unknown texture " + spec)
            return "behemoon:textures/quests/%s.png" % spec
        kind = spec[0]
        if kind == "frame":
            _, w, h, rgb = spec
            name = "frame_%s_%s_%02x%02x%02x" % (str(w).replace(".", "_"), str(h).replace(".", "_"), *rgb)
            if name not in self.images:
                self.images[name] = art.frame(w, h, rgb)
        elif kind == "halo":
            name = "halo_%02x%02x%02x" % spec[1]
            if name not in self.images:
                self.images[name] = art.halo(spec[1])
        elif kind == "arrow":
            _, w, h, rgb = spec
            name = "arrow_%s_%s_%02x%02x%02x" % (str(w).replace(".", "_"), str(h).replace(".", "_"), *rgb)
            if name not in self.images:
                self.images[name] = art.arrow(w, h, rgb)
        elif kind == "line":
            _, w, rgb = spec
            name = "line_%s_%02x%02x%02x" % (str(w).replace(".", "_"), *rgb)
            if name not in self.images:
                self.images[name] = art.divider(w, rgb, diamond=False)
        elif kind == "divider":
            _, w, rgb = spec
            name = "divider_%s_%02x%02x%02x" % (str(w).replace(".", "_"), *rgb)
            if name not in self.images:
                self.images[name] = art.divider(w, rgb)
        else:
            raise SystemExit("unknown texture kind " + kind)
        return "behemoon:textures/quests/%s.png" % name

    def save(self, folder):
        os.makedirs(folder, exist_ok=True)
        for name, img in self.images.items():
            path = os.path.join(folder, name + ".png")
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


# ---------------------------------------------------------------- build

def build_task(t, qkey, i, texts):
    tid = hex_id(qkey, "task", str(i))
    task = {"id": tid}
    kind = t["type"]
    task["type"] = kind
    if kind == "item":
        task["item"] = item(t["item"])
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
        task["title"] = texts.put("behemoon.quest.%s.task%d" % (qkey, i), t["title"][0], t["title"][1])
    return task


def build_reward(r, qkey, i, tables):
    rid = hex_id(qkey, "reward", str(i))
    kind = r["type"]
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

    # chapters
    quest_ids = {}
    for ch in content.CHAPTERS:
        for q in ch["quests"]:
            if q["key"] in quest_ids:
                raise SystemExit("duplicate quest key " + q["key"])
            quest_ids[q["key"]] = hex_id("quest", q["key"])
    count = 0
    for ch in content.CHAPTERS:
        ckey = ch["key"]
        accent = ch["accent"]
        hl = ch.get("hl", "§e")
        texts.put("behemoon.chapter.%s.title" % ckey, *ch["title"])
        chapter = {
            "default_hide_dependency_lines": ch.get("hide_lines", False),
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
        for im in ch.get("images", []):
            entry = {
                "image": tex.make(im["tex"]),
                "x": float(im["x"]), "y": float(im["y"]),
                "width": float(im["w"]), "height": float(im["h"]),
                "rotation": 0.0,
            }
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
            texts.put("behemoon.quest.%s.title" % qkey, *q["title"])
            quest = {
                "id": quest_ids[qkey],
                "x": float(q["x"]),
                "y": float(q["y"]),
                "title": colored("behemoon.quest.%s.title" % qkey, art.hexc(color), q.get("bold", False)),
                "tasks": [build_task(t, qkey, i, texts) for i, t in enumerate(q["tasks"])],
                "rewards": [build_reward(r, qkey, i, tables) for i, r in enumerate(q.get("rewards", []))],
            }
            if "subtitle" in q:
                quest["subtitle"] = texts.put("behemoon.quest.%s.subtitle" % qkey, *q["subtitle"])
            desc = []
            for line in q.get("images_top", []):
                desc += ["{image:%s width:%d height:%d align:center}" % (tex.make(line[0]), line[1], line[2]), ""]
            if "shot" in q:
                desc += shot_line(q["shot"], color, tex)
            if "desc" in q:
                fr = [l.replace("§e", hl) for l in q["desc"][0]]
                en = [l.replace("§e", hl) for l in q["desc"][1]]
                desc += texts.lines("behemoon.quest.%s.desc" % qkey, fr, en)
            if desc:
                quest["description"] = desc
            if "icon" in q:
                quest["icon"] = icon(q["icon"])
            if "shape" in q:
                quest["shape"] = q["shape"]
            if "size" in q:
                quest["size"] = float(q["size"])
            if q.get("deps"):
                quest["dependencies"] = [quest_ids[d] for d in q["deps"]]
            if q.get("optional"):
                quest["optional"] = True
            if q.get("hide_lines"):
                quest["hide_dependency_lines"] = True
            quest["min_width"] = q.get("min_width", 300)
            quests.append(quest)
            count += 1
        chapter["quests"] = quests
        write(os.path.join(QUESTS, "chapters", ckey + ".snbt"), chapter)

    # lang files
    for name, lang in (("fr_fr", "fr"), ("fr_ca", "fr"), ("en_us", "en")):
        with open(os.path.join(LANG, name + ".json"), "w", encoding="utf-8") as f:
            json.dump(texts.lang[lang], f, ensure_ascii=False, indent=2, sort_keys=True)
            f.write("\n")

    # textures and theme
    tex.save(TEX)
    os.makedirs(os.path.dirname(THEME), exist_ok=True)
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "theme.txt"), encoding="utf-8") as f:
        theme = f.read()
    theme += "\n// one wallpaper per chapter\n"
    for ch in content.CHAPTERS:
        if "wall" in ch:
            theme += "[%s]\nbackground: %s\n\n" % (hex_id("chapter", ch["key"]), tex.make("wall/" + ch["wall"]))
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

    for ch in content.CHAPTERS:
        for q in ch["quests"]:
            for t in q["tasks"]:
                adv = t.get("advancement", "")
                if adv.startswith("paliers:conditions/") and adv.split("/", 1)[1] not in conditions:
                    raise SystemExit("unknown condition in %s: %s" % (q["key"], adv))

    print("%d chapters, %d quests, %d texts, %d textures, %d condition advancements -> %s"
          % (len(content.CHAPTERS), count, len(texts.lang["fr"]), len(tex.images), len(conditions), OUT))


def condition_ids():
    with open(os.path.join(ROOT, "src", "main", "resources", "paliers", "default_config.json"), encoding="utf-8") as f:
        cfg = json.load(f)
    return [c["id"] for p in cfg["paliers"] for c in p["conditions"]]


def write(path, value):
    with open(path, "w", encoding="utf-8") as f:
        f.write(snbt(value) + "\n")


if __name__ == "__main__":
    main()
