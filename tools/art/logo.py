"""BEHEMOON logo in blocky cracked stone, one version per tier (more decayed and sinister as tiers rise),
plus the "???" title of the hidden tier. Output: 2x textures, drawn at half size in game.

usage: python3 logo.py <output dir>
"""
import math
import random
import sys
import os

from PIL import Image, ImageFilter

BLOCK = 8  # texels per glyph cell (textures are drawn at half size)

GLYPHS = {
    "B": ["111110", "110011", "110011", "111110", "110011", "110011", "111110"],
    "E": ["111111", "110000", "110000", "111110", "110000", "110000", "111111"],
    "H": ["110011", "110011", "110011", "111111", "110011", "110011", "110011"],
    "M": ["1100011", "1110111", "1111111", "1101011", "1100011", "1100011", "1100011"],
    "O": ["011110", "110011", "110011", "110011", "110011", "110011", "011110"],
    "N": ["1100011", "1110011", "1111011", "1101111", "1100111", "1100011", "1100011"],
    "?": ["011110", "110011", "000011", "001110", "001100", "000000", "001100"],
    "*": ["0111110", "1111111", "1111111", "1111111", "1111111", "1111111", "0111110"],  # the moon "O"
}

# tier: stone base (r,g,b), glow, cracks, chip ratio, debris, moss, ring
STYLES = [
    dict(stone=(196, 190, 172), glow=(127, 211, 107), cracks=0, chips=0.0, debris=0, moss=True, ring=False, glow_strength=0.35, dark=0.0),
    dict(stone=(178, 166, 140), glow=(232, 181, 74), cracks=2, chips=0.03, debris=2, moss=False, ring=False, glow_strength=0.45, dark=0.05),
    dict(stone=(150, 146, 160), glow=(192, 154, 240), cracks=5, chips=0.06, debris=4, moss=False, ring=False, glow_strength=0.6, dark=0.12),
    dict(stone=(112, 116, 134), glow=(255, 74, 74), cracks=9, chips=0.10, debris=7, moss=False, ring=True, glow_strength=0.75, dark=0.22),
    dict(stone=(112, 96, 110), glow=(232, 48, 106), cracks=14, chips=0.15, debris=11, moss=False, ring=True, glow_strength=0.9, dark=0.32),
    dict(stone=(140, 132, 152), glow=(178, 76, 255), cracks=16, chips=0.17, debris=14, moss=False, ring=True, glow_strength=1.0, dark=0.18),
]


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, f):
    return tuple(clamp(x * f) for x in c)


def mix(a, b, t):
    return tuple(clamp(a[i] * (1 - t) + b[i] * t) for i in range(3))


def build_mask(text):
    cells = []  # (gx, gy) in cell units
    x = 0
    letters = []
    for ch in text:
        g = GLYPHS[ch]
        w = len(g[0])
        letters.append((ch, x, w))
        for gy, row in enumerate(g):
            for gx, v in enumerate(row):
                if v == "1":
                    cells.append((x + gx, gy))
        x += w + 1
    return cells, x - 1, letters


def render(text, style, seed, moon_index=None):
    rnd = random.Random(seed)
    if moon_index is not None:
        text = text[:moon_index] + "*" + text[moon_index + 1:]
    cells, width_cells, letters = build_mask(text)
    cellset = set(cells)

    # decay: chip some edge cells away
    edge = [c for c in cells if any((c[0] + dx, c[1] + dy) not in cellset for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    chipped = set()
    for c in edge:
        if rnd.random() < style["chips"]:
            chipped.add(c)

    margin = 14
    depth = 5
    W = width_cells * BLOCK + margin * 2 + depth
    H = 7 * BLOCK + margin * 2 + depth
    ox, oy = margin, margin

    mask = Image.new("L", (W, H), 0)
    mp = mask.load()
    stone_px = {}
    for (cx, cy) in cells:
        for py in range(BLOCK):
            for px in range(BLOCK):
                x = ox + cx * BLOCK + px
                y = oy + cy * BLOCK + py
                # chipped cells lose a corner triangle
                if (cx, cy) in chipped and (px + py) < rnd.randint(4, 8):
                    continue
                mp[x, y] = 255
                stone_px[(x, y)] = (cx, cy, px, py)

    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    p = img.load()

    # glow (behind)
    glow = mask.filter(ImageFilter.GaussianBlur(6))
    gp = glow.load()
    g_col = style["glow"]
    for y in range(H):
        for x in range(W):
            a = gp[x, y] / 255.0 * style["glow_strength"]
            # quantize for a pixel look
            if a > 0.05:
                q = round(a * 4) / 4.0
                p[x, y] = g_col + (clamp(q * 210),)

    # extrusion (depth)
    base = shade(style["stone"], 1.0 - style["dark"])
    side = shade(base, 0.42)
    for d in range(depth, 0, -1):
        for (x, y) in stone_px:
            xx, yy = x + d, y + d
            if 0 <= xx < W and 0 <= yy < H:
                p[xx, yy] = shade(side, 0.85 + 0.03 * (depth - d)) + (255,)

    # stone face
    for (x, y), (cx, cy, px, py) in stone_px.items():
        n = rnd.random()
        c = shade(base, 0.86 + n * 0.2)
        # block grid bevel: light top/left, dark bottom/right of each cell
        if py == 0 and cy % 2 == 0:
            c = shade(c, 0.86)  # mortar line every two cells
        if px == 0 and (cy // 2 + cx) % 3 == 0:
            c = shade(c, 0.88)
        if rnd.random() < 0.04:
            c = shade(c, 0.72)  # speckles
        # letter outer edges
        if (x, y - 1) not in stone_px:
            c = shade(c, 1.22)
        if (x - 1, y) not in stone_px:
            c = shade(c, 1.1)
        if (x, y + 1) not in stone_px or (x + 1, y) not in stone_px:
            c = shade(c, 0.7)
        p[x, y] = c + (255,)

    # outline
    out = img.copy()
    op = out.load()
    for y in range(H):
        for x in range(W):
            if mp[x, y] == 0 and p[x, y][3] < 200:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    xx, yy = x + dx, y + dy
                    if 0 <= xx < W and 0 <= yy < H and mp[xx, yy]:
                        op[x, y] = shade(base, 0.25) + (255,)
                        break
    img = out
    p = img.load()

    # moss on top edges (beginner)
    if style["moss"]:
        for (x, y) in list(stone_px):
            if (x, y - 1) not in stone_px and rnd.random() < 0.55:
                for k in range(rnd.randint(1, 3)):
                    yy = y + k
                    if (x, yy) in stone_px:
                        p[x, yy] = rnd.choice([(86, 160, 62), (106, 182, 74), (70, 136, 52)]) + (255,)
                if rnd.random() < 0.25 and y - 1 >= 0:
                    p[x, y - 1] = (120, 196, 84, 255)

    # cracks: random walks inside the letters (dark, with a glowing core on darker tiers)
    pts = list(stone_px)
    glowing = style["glow_strength"] >= 0.55
    for _ in range(style["cracks"]):
        x, y = rnd.choice(pts)
        dx = rnd.choice([-1, 1])
        length = rnd.randint(8, 22)
        path = []
        for _ in range(length):
            if (x, y) not in stone_px:
                break
            path.append((x, y))
            y += 1 if rnd.random() < 0.65 else 0
            x += dx if rnd.random() < 0.6 else 0
            if rnd.random() < 0.15:
                dx = -dx
        for (x, y) in path:
            for ddx, ddy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (x + ddx, y + ddy)
                if q in stone_px and q not in path:
                    c = p[q[0], q[1]][:3]
                    p[q[0], q[1]] = (mix(c, style["glow"], 0.45) if glowing else shade(c, 0.75)) + (255,)
        for (x, y) in path:
            p[x, y] = (mix(style["glow"], (255, 255, 255), 0.3) if glowing else shade(base, 0.35)) + (255,)

    # moon "O": glowing crescent inside
    if moon_index is not None:
        ch, lx, lw = letters[moon_index]
        cx = ox + (lx + lw / 2.0) * BLOCK
        cy = oy + 3.5 * BLOCK
        r = 3.5 * BLOCK - 1
        for y in range(H):
            for x in range(W):
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                d2 = math.hypot(x + 0.5 - (cx + r * 0.45), y + 0.5 - (cy - r * 0.15))
                if d < r - 2 and d2 > r * 0.78:
                    t = max(0.0, min(1.0, (d2 - r * 0.78) / (r * 0.5)))
                    p[x, y] = mix(style["glow"], (255, 255, 255), 0.35 * (1 - t)) + (255,)

    # orbit ring (sinister tiers), behind/in front alternating
    if style["ring"]:
        cxr, cyr = W / 2.0, H / 2.0 + 1
        a, b = W / 2.0 - 2, H / 2.0 - 4
        for i in range(1400):
            t = i / 1400.0 * 2 * math.pi
            x = int(cxr + a * math.cos(t))
            y = int(cyr + b * math.sin(t))
            if 0 <= x < W and 0 <= y < H:
                for yy in (y, y + 1):
                    if yy < H and (x, yy) not in stone_px and p[x, yy][3] < 200:
                        p[x, yy] = mix(style["glow"], (255, 255, 255), 0.25) + (200 if yy == y else 120,)

    # floating debris
    for _ in range(style["debris"]):
        size = rnd.randint(2, 4)
        x = rnd.randint(2, W - size - 3)
        y = rnd.choice([rnd.randint(1, margin - size), rnd.randint(H - margin, H - size - 1)])
        for yy in range(y, y + size):
            for xx in range(x, x + size):
                light = (xx == x or yy == y)
                p[xx, yy] = shade(base, 1.0 if light else 0.6) + (255,)
        p[x + size - 1, y + size - 1] = shade(style["glow"], 0.9) + (255,)

    return img


def main():
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    for tier, style in enumerate(STYLES):
        img = render("BEHEMOON", style, seed=1000 + tier, moon_index=6)
        img.save(os.path.join(out, "logo_%d.png" % tier))
    calm = dict(STYLES[5], chips=0.05, cracks=8, debris=8)
    unknown = render("???", calm, seed=4242)
    unknown.save(os.path.join(out, "unknown.png"))
    print("logos:", img.size, "unknown:", unknown.size)


if __name__ == "__main__":
    main()
