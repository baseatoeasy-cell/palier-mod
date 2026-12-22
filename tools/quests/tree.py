#!/usr/bin/env python3
"""
Trees of objects: a section of the sheets lists objects, the mods' own recipes say which one leads to which.
gamedata.json (written by gamedata.py on the author's computer) holds, for each object used: the key of its name,
its recipe in short, and its parent in the section. Here: the drawing of the tree and the texts made from it.
"""
import json
import math
import os

HERE = os.path.dirname(os.path.abspath(__file__))
_path = os.path.join(HERE, "gamedata.json")
DATA = json.load(open(_path, encoding="utf-8")) if os.path.exists(_path) else {"items": {}, "adv": {}, "parents": {}, "methods": {}}

SX, SY = 1.32, 1.36      # distance between two objects of a tree

# how an object is made: recipe type -> French, English
METHODS = {
    "craft": ("Établi", "Crafting table"), "smelt": ("Four", "Furnace"), "smith": ("Table de forgeron", "Smithing table"),
    "stonecut": ("Tailleur de pierre", "Stonecutter"), "camp": ("Feu de camp", "Campfire"), "brew": ("Alambic", "Brewing stand"),
    "smoke": ("Fumoir", "Smoker"), "blast": ("Haut fourneau", "Blast furnace"),
}


def method(kind):
    if kind in METHODS:
        fr, en = METHODS[kind]
        return ("m." + kind, fr, en)
    return None


class Box:
    __slots__ = ("w", "h", "items", "root")

    def __init__(self, w, h, items, root=None):
        self.w, self.h, self.items, self.root = w, h, items, root


def leaf_block(leaves, cols):
    n = len(leaves)
    c = n if n <= 3 else min(cols, max(3, math.ceil(math.sqrt(n * 2.0))))
    rows = math.ceil(n / c)
    stagger = 0.5 if rows > 1 else 0
    w = (c + stagger) * SX
    items = []
    for i, k in enumerate(leaves):
        r, col = divmod(i, c)
        in_row = min(c, n - r * c)
        x = (c - in_row) * SX / 2 + (col + 0.5) * SX + (stagger * SX if r % 2 else 0)
        items.append((k, x, (r + 0.5) * SY))
    return Box(w, rows * SY, items)


def pack(boxes, width):
    """Rows of boxes, each row centred; the flattest first, so that the branches going further down stay short."""
    boxes = sorted(boxes, key=lambda b: round(b.h, 2))
    rows, row, rw = [], [], 0
    for b in boxes:
        if row and rw + b.w > width + 1e-6:
            rows.append((row, rw))
            row, rw = [], 0
        row.append(b)
        rw += b.w
    if row:
        rows.append((row, rw))
    total = max(r[1] for r in rows)
    y, items = 0, []
    for bs, rw in rows:
        x = (total - rw) / 2
        for b in bs:
            items += [(k, x + bx, y + by) for k, bx, by in b.items]
            x += b.w
        y += max(b.h for b in bs)
    return Box(total, y, items)


def place(root, children, width, cols):
    """The box of one object and everything under it."""
    kids = children.get(root, [])
    if not kids:
        return Box(SX, SY, [(root, SX / 2, SY / 2)])
    leaves = [k for k in kids if not children.get(k)]
    inner = [k for k in kids if children.get(k)]
    if len(kids) == 1:
        below = place(kids[0], children, width, cols)
    else:
        boxes = []
        if leaves:
            boxes.append(leaf_block(leaves, cols))
        boxes += [place(k, children, width, cols) for k in inner]
        below = pack(boxes, width)
    w = max(SX, below.w)
    items = [(root, w / 2, SY / 2)]
    items += [(k, x + (w - below.w) / 2, y + SY) for k, x, y in below.items]
    return Box(w, below.h + SY, items)


def layout(keys, parents, width):
    """keys in reading order, parents {key: key} -> {key: (x, y)} relative to the top left corner, width, height"""
    cols = max(3, int(width / SX))
    children = {}
    roots = []
    for k in keys:
        p = parents.get(k)
        if p:
            children.setdefault(p, []).append(k)
        else:
            roots.append(k)
    boxes = [place(r, children, width, cols) for r in roots]
    whole = pack(boxes, width) if len(boxes) > 1 else boxes[0]
    return {k: (x, y) for k, x, y in whole.items}, whole.w, whole.h


def grid(keys, width):
    cols = max(3, int(width / SX))
    pos = {}
    n = len(keys)
    for i, k in enumerate(keys):
        r, c = divmod(i, cols)
        in_row = min(cols, n - r * cols)
        pos[k] = ((cols - in_row) * SX / 2 + (c + 0.5) * SX, (r + 0.5) * SY)
    return pos, cols * SX, math.ceil(n / cols) * SY
