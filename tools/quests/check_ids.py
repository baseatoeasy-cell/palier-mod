#!/usr/bin/env python3
"""Writer's tool: every id of the sheets against a dictionary of known ids (corpus.json, made from the mods' public
language files and the pack's own config). In the game, /paliers quetes does the real check."""
import difflib
import json
import re
import sys
import os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sheet

known = json.load(open(sys.argv[1]))
ids, soft = set(known["ids"]), set(known["soft"])
adv = set(known["advancements"])
bad = {}
for f in sorted(os.listdir(os.path.join(sheet.HERE, "sheets"))):
    for ch in sheet.read(os.path.join(sheet.HERE, "sheets", f)):
        used = [(ch["key"], ch["icon"], "item")]
        for s in ch["sections"]:
            used.append((ch["key"] + "/" + s["key"], s["deco"], "item"))
            for q in s["quests"]:
                used.append((q["key"], q["icon"], "item"))
                for t in q["tasks"]:
                    if t["type"] == "item":
                        used.append((q["key"], t["item"], "item"))
                    elif t["type"] == "kill":
                        used.append((q["key"], t["entity"], "entity"))
                    elif t["type"] == "advancement":
                        used.append((q["key"], t["advancement"], "adv"))
                for r in q["rewards"]:
                    if r["type"] == "item":
                        used.append((q["key"], r["item"], "item"))
        for key, i, kind in used:
            if not i or i.startswith("tex:") or i.startswith("paliers:"):
                continue
            ok = i in adv if kind == "adv" else i in ids
            if not ok:
                level = "?" if i in soft else "!"
                bad.setdefault((level, kind, i), []).append(key)
pool = sorted(ids)
for (level, kind, i), keys in sorted(bad.items()):
    ns = i.split(":")[0]
    near = difflib.get_close_matches(i, [x for x in (adv if kind == "adv" else pool) if x.startswith(ns + ":")], 4, 0.6)
    print(level, kind, i, "<-", ",".join(keys[:2]), "|", " ".join(n.split(":")[1] for n in near))
print(len(bad), "to look at")
