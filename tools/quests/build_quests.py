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

OUT = os.path.join(ROOT, "dist", "quests")
QUESTS = os.path.join(OUT, "config", "ftbquests", "quests")
LANG = os.path.join(OUT, "kubejs", "assets", "behemoon", "lang")
ADV = os.path.join(ROOT, "src", "main", "resources", "data", "paliers", "advancements", "conditions")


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


def main():
    texts = Texts()
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    os.makedirs(os.path.join(QUESTS, "chapters"))
    os.makedirs(os.path.join(QUESTS, "reward_tables"))
    os.makedirs(LANG)

    # data.snbt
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
        "icon": "ftbquests:book",
        "lock_message": "",
        "loot_crate_no_drop": {"boss": 0, "monster": 0, "passive": 0},
        "pause_game": False,
        "progression_mode": "flexible",
        "title": texts.put("behemoon.quests.title", *content.BOOK_TITLE),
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
        table = {
            "id": tid,
            "title": texts.put("behemoon.loot.%s" % t["key"], *t["title"]),
            "icon": t["icon"],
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
        groups.append({"id": gid, "title": texts.put("behemoon.group.%s" % g["key"], *g["title"])})
    write(os.path.join(QUESTS, "chapter_groups.snbt"), {"chapter_groups": groups})

    # chapters
    quest_ids = {}
    for ch in content.CHAPTERS:
        for q in ch["quests"]:
            quest_ids[q["key"]] = hex_id("quest", q["key"])
    count = 0
    for ch in content.CHAPTERS:
        ckey = ch["key"]
        chapter = {
            "default_hide_dependency_lines": False,
            "default_quest_shape": "",
            "filename": ckey,
            "group": group_ids[ch["group"]],
            "icon": ch["icon"],
            "id": hex_id("chapter", ckey),
            "order_index": ch["order"],
            "progression_mode": "flexible",
            "quest_links": [],
            "title": texts.put("behemoon.chapter.%s.title" % ckey, *ch["title"]),
            "subtitle": [texts.put("behemoon.chapter.%s.subtitle" % ckey, *ch["subtitle"])],
        }
        quests = []
        for q in ch["quests"]:
            qkey = q["key"]
            quest = {
                "id": quest_ids[qkey],
                "x": float(q["x"]),
                "y": float(q["y"]),
                "title": texts.put("behemoon.quest.%s.title" % qkey, *q["title"]),
                "tasks": [build_task(t, qkey, i, texts) for i, t in enumerate(q["tasks"])],
                "rewards": [build_reward(r, qkey, i, tables) for i, r in enumerate(q.get("rewards", []))],
            }
            if "subtitle" in q:
                quest["subtitle"] = texts.put("behemoon.quest.%s.subtitle" % qkey, *q["subtitle"])
            if "desc" in q:
                quest["description"] = texts.lines("behemoon.quest.%s.desc" % qkey, q["desc"][0], q["desc"][1])
            if "icon" in q:
                quest["icon"] = q["icon"]
            if "shape" in q:
                quest["shape"] = q["shape"]
            if "size" in q:
                quest["size"] = float(q["size"])
            if q.get("deps"):
                quest["dependencies"] = [quest_ids[d] for d in q["deps"]]
            if q.get("optional"):
                quest["optional"] = True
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

    # condition advancements (hidden, no display)
    conditions = condition_ids()
    if os.path.isdir(ADV):
        shutil.rmtree(ADV)
    os.makedirs(ADV)
    for cid in conditions:
        with open(os.path.join(ADV, cid + ".json"), "w", encoding="utf-8") as f:
            json.dump({"criteria": {"met": {"trigger": "minecraft:impossible"}}}, f, indent=2)
            f.write("\n")

    # check: every paliers:conditions/<id> used by a quest exists
    for ch in content.CHAPTERS:
        for q in ch["quests"]:
            for t in q["tasks"]:
                adv = t.get("advancement", "")
                if adv.startswith("paliers:conditions/") and adv.split("/", 1)[1] not in conditions:
                    raise SystemExit("unknown condition in %s: %s" % (q["key"], adv))

    print("%d chapters, %d quests, %d texts, %d condition advancements -> %s"
          % (len(content.CHAPTERS), count, len(texts.lang["fr"]), len(conditions), OUT))


def condition_ids():
    with open(os.path.join(ROOT, "src", "main", "resources", "paliers", "default_config.json"), encoding="utf-8") as f:
        cfg = json.load(f)
    return [c["id"] for p in cfg["paliers"] for c in p["conditions"]]


def write(path, value):
    with open(path, "w", encoding="utf-8") as f:
        f.write(snbt(value) + "\n")


if __name__ == "__main__":
    main()
