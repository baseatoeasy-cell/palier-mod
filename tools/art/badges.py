"""Tier badges (font glyphs) : 6 icons 16x16 -> assets/paliers/textures/font/badges.png"""
import sys, math
from PIL import Image, ImageDraw

S = 16
OUT = sys.argv[1] if len(sys.argv) > 1 else "badges.png"

def hexc(h):
    return tuple(int(h[i:i+2], 16) for i in (1, 3, 5))

def mask_img():
    return Image.new("L", (S, S), 0)

def sprout():
    m = mask_img(); d = ImageDraw.Draw(m)
    d.line([(8, 14), (8, 7)], fill=255, width=2)          # stem
    d.ellipse([1, 3, 8, 9], fill=255)                     # left leaf
    d.ellipse([8, 1, 15, 7], fill=255)                    # right leaf
    d.rectangle([4, 13, 12, 14], fill=255)                # soil
    return m

def star():
    m = mask_img(); d = ImageDraw.Draw(m)
    c = 7.5
    pts = []
    for i in range(8):
        a = -math.pi / 2 + i * math.pi / 4
        r = 7.6 if i % 2 == 0 else 2.6
        pts.append((c + r * math.cos(a), c + r * math.sin(a)))
    d.polygon(pts, fill=255)
    return m

def shield():
    m = mask_img(); d = ImageDraw.Draw(m)
    d.polygon([(2, 1), (13, 1), (13, 8), (7.5, 14.5), (2, 8)], fill=255)
    return m

def crown():
    m = mask_img(); d = ImageDraw.Draw(m)
    d.polygon([(1, 4), (4.5, 8), (7.5, 2), (10.5, 8), (14, 4), (13, 12), (2, 12)], fill=255)
    d.rectangle([2, 12, 13, 14], fill=255)
    return m

def moon():
    m = mask_img(); d = ImageDraw.Draw(m)
    d.ellipse([1, 1, 14, 14], fill=255)
    d.ellipse([5, -1, 17, 11], fill=0)
    d.point([(12, 11), (13, 12), (12, 13), (11, 12), (12, 12)], fill=255)  # small star
    return m

def mystery():
    m = mask_img()
    q = ["0011111100",
         "0111111110",
         "1110000111",
         "1110000111",
         "0000000111",
         "0000001110",
         "0000011100",
         "0000111000",
         "0000111000",
         "0000000000",
         "0000111000",
         "0000111000"]
    for y, row in enumerate(q):
        for x, ch in enumerate(row):
            if ch == "1":
                m.putpixel((3 + x, 2 + y), 255)
    return m

ICONS = [
    (sprout(), "#7FD36B"), (star(), "#E8B54A"), (shield(), "#B98AF0"),
    (crown(), "#FF5A5A"), (moon(), "#E0306A"), (mystery(), "#A0A0A0"),
]

def render(mask, color):
    base = hexc(color)
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    px = mask.load()
    for y in range(S):
        for x in range(S):
            if px[x, y] > 127:
                # light from the top-left
                k = 1.25 - 0.5 * (x + y) / (2 * S - 2)
                edge = any(not (0 <= x + dx < S and 0 <= y + dy < S) or px[x + dx, y + dy] <= 127
                           for dx, dy in ((-1, 0), (0, -1)))
                if edge:
                    k += 0.25
                c = tuple(max(0, min(255, int(v * k))) for v in base)
                img.putpixel((x, y), c + (255,))
    # dark outline
    out = img.copy()
    for y in range(S):
        for x in range(S):
            if px[x, y] > 127:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if 0 <= x + dx < S and 0 <= y + dy < S and px[x + dx, y + dy] > 127:
                    out.putpixel((x, y), (22, 12, 28, 255))
                    break
    return out

sheet = Image.new("RGBA", (S * len(ICONS), S), (0, 0, 0, 0))
for i, (m, c) in enumerate(ICONS):
    sheet.paste(render(m, c), (i * S, 0))
sheet.save(OUT)
sheet.resize((S * len(ICONS) * 8, S * 8), Image.NEAREST).save(OUT.replace(".png", "_preview.png"))
