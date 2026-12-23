#!/usr/bin/env python3
"""schemas.txt -> assets/behemoon/schemas/*.json, read by Paliers (client/Schema.java)."""
import json
import os
import re

HERE = os.path.dirname(os.path.abspath(__file__))


def read():
    out, cur = {}, None
    for no, raw in enumerate(open(os.path.join(HERE, "schemas.txt"), encoding="utf-8"), 1):
        line = raw.rstrip("\n")
        if not line.strip() or line.startswith("#"):
            continue
        if line.startswith("@"):
            parts = line[1:].split()
            cur = {"type": parts[1], "key": {}, "lines": []}
            if len(parts) > 2:
                cur["w"], cur["h"] = int(parts[2]), int(parts[3])
            if parts[0] in out:
                raise SystemExit("schemas.txt:%d: drawing written twice" % no)
            out[parts[0]] = cur
        elif re.match(r"^\S = ", line):
            cur["key"][line[0]] = line[4:].strip()
        else:
            cur["lines"].append(line)
    done = {}
    for name, s in out.items():
        j = {"type": s["type"], "w": s.get("w", 220), "h": s.get("h", 110)}
        if s["type"] == "flow":
            j["rows"] = []
            for line in s["lines"]:
                row = []
                for cell in line.split(" | "):
                    cell = cell.strip()
                    row.append(cell[1:-1] if cell.startswith("[") else cell.split())
                j["rows"].append(row)
        else:
            j["key"] = s["key"]
            rows = [l.replace(".", " ") for l in s["lines"]]
            if s["type"] == "build":
                j["layers"], layer = [], []
                for r in rows + ["/"]:
                    if r == "/":
                        j["layers"].append(layer)
                        layer = []
                    else:
                        layer.append(r)
            else:
                j["rows"] = rows
        done[name] = j
    return done


def objects(j):
    if j["type"] == "flow":
        for row in j["rows"]:
            for cell in row:
                for i in [cell] if isinstance(cell, str) else cell:
                    yield i.split("*")[0]
    else:
        for v in j["key"].values():
            for i in v.split(">"):
                if i != "-":
                    yield i


if __name__ == "__main__":
    import sys
    known = {l.split(" = ")[0] for l in open(sys.argv[1], encoding="utf-8") if " = " in l}
    for name, j in read().items():
        bad = sorted({i for i in objects(j) if i not in known})
        if bad:
            print(name, bad)
