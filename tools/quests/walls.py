#!/usr/bin/env python3
"""
One wallpaper per chapter of the quest book: 480 x 270 pixel art, drawn by code (no picture taken from anywhere).
SCENES[name](c) paints on a Canvas; make(name) gives the finished, darkened image.
"""
import math
import random

import numpy as np
from PIL import Image, ImageDraw

W, H = 480, 270
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16.0 - 0.5
DITHER = np.tile(BAYER, (H // 4 + 1, W // 4 + 1))[:H, :W]
YY, XX = np.mgrid[0:H, 0:W].astype(float)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


class Canvas:
    def __init__(self, seed):
        self.r = random.Random(seed)
        self.img = Image.new("RGB", (W, H))
        self.d = ImageDraw.Draw(self.img)

    # ---- light
    def sky(self, *colors, bands=14):
        t = np.clip(YY / (H - 1) + DITHER * 0.07, 0, 1)
        t = np.round(t * bands) / bands * (len(colors) - 1)
        i = np.minimum(t.astype(int), len(colors) - 2)
        f = (t - i)[..., None]
        c = np.array(colors, float)
        self._set(c[i] * (1 - f) + c[i + 1] * f)

    def _set(self, arr):
        self.img.paste(Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8)))

    def glow(self, x, y, r, color, k=0.6, sy=1.0):
        d = np.hypot(XX - x, (YY - y) / sy) / r
        a = np.where(d < 1, (1 - np.minimum(d, 1)) ** 2 * k, 0)
        a = np.clip(np.round((a + DITHER * 0.10 * (a > 0.01)) * 10) / 10, 0, 1)
        self._set(np.asarray(self.img, float) + np.array(color, float) * a[..., None])

    def mist(self, y, h, color, k=0.35):
        a = np.exp(-((YY - y) / h) ** 2) * k
        a = np.clip(np.round((a + DITHER * 0.08) * 12) / 12, 0, 1)[..., None]
        self._set(np.asarray(self.img, float) * (1 - a) + np.array(color, float) * a)

    def stars(self, n, ymax=H, colors=((210, 200, 240), (150, 230, 215), (220, 170, 255))):
        for _ in range(n):
            x, y = self.r.randrange(W), self.r.randrange(int(ymax))
            c = self.r.choice(colors)
            self.d.point((x, y), c)
            if self.r.random() < 0.08:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    self.d.point((x + dx, y + dy), mix(c, (0, 0, 0), 0.5))

    def disc(self, x, y, r, color, rim=None):
        if rim:
            self.d.ellipse((x - r - 1, y - r - 1, x + r + 1, y + r + 1), fill=rim)
        self.d.ellipse((x - r, y - r, x + r, y + r), fill=color)

    def moon(self, x, y, r, color, rim, glow=None):
        self.glow(x, y, r * 3, glow or rim, 0.5)
        self.disc(x, y, r, color, rim)
        for _ in range(7):
            a, q = self.r.random() * math.tau, self.r.random() * r * 0.65
            self.disc(x + math.cos(a) * q, y + math.sin(a) * q, max(1, r * self.r.uniform(0.06, 0.16)), mix(color, (0, 0, 0), 0.2))

    # ---- land
    def ridge(self, base, amp, color, rough=0.5, light=None, seed=None, step=1):
        """Skyline made of a few octaves of noise; returns the heights."""
        r = random.Random(seed if seed is not None else self.r.random())
        hs = np.zeros(W)
        n, a = 3, 1.0
        while n < 200:
            p = np.array([r.uniform(-1, 1) for _ in range(n + 2)])
            hs += np.interp(np.linspace(0, n, W), np.arange(n + 2), p) * a
            n, a = n * 2, a * rough
        ys = np.round((base - hs * amp) / step) * step
        for x in range(W):
            self.d.line((x, ys[x], x, H), fill=color)
            if light:
                self.d.point((x, ys[x]), light)
                if x % 2:
                    self.d.point((x, ys[x] + 1), light)
        return ys

    def ground(self, y, color, light=None, tufts=0):
        self.d.rectangle((0, y, W, H), fill=color)
        if light:
            self.d.line((0, y, W, y), fill=light)
        for _ in range(tufts):
            x, k = self.r.randrange(W), self.r.randint(1, 4)
            self.d.line((x, y - k, x, y), fill=light or color)

    def speckle(self, y0, y1, colors, n):
        for _ in range(n):
            self.d.point((self.r.randrange(W), self.r.randrange(int(y0), int(y1))), self.r.choice(colors))

    # ---- plants
    def pine(self, x, base, h, color):
        for i in range(int(h)):
            half = (i % max(4, h // 5)) * 0.45 + i * 0.22
            self.d.line((x - half, base - h + i, x + half, base - h + i), fill=color)
        self.d.line((x, base - 2, x, base + 2), fill=mix(color, (0, 0, 0), 0.4))

    def tree(self, x, base, h, leaf, trunk):
        self.d.rectangle((x - h * 0.05, base - h * 0.55, x + h * 0.05, base), fill=trunk)
        for dx, dy, q in ((0, 0.75, 0.27), (-0.22, 0.6, 0.2), (0.22, 0.62, 0.21), (0.05, 0.9, 0.16)):
            self.disc(x + dx * h, base - dy * h, q * h, leaf)
        for dx, dy, q in ((-0.06, 0.82, 0.13), (-0.26, 0.66, 0.09)):
            self.disc(x + dx * h, base - dy * h, q * h, mix(leaf, (255, 255, 255), 0.13))

    def mushroom(self, x, base, h, cap, stem):
        self.d.rectangle((x - h * 0.07, base - h * 0.7, x + h * 0.07, base), fill=stem)
        self.d.pieslice((x - h * 0.4, base - h, x + h * 0.4, base - h * 0.3), 180, 360, fill=cap)
        for _ in range(4):
            self.disc(x + self.r.uniform(-0.28, 0.28) * h, base - h * self.r.uniform(0.7, 0.88), max(1, h * 0.035), mix(cap, (255, 255, 255), 0.5))

    def crystals(self, x, base, h, color, n=5, down=False):
        s = -1 if down else 1
        for i in range(n):
            q = h * self.r.uniform(0.4, 1)
            a = (i - (n - 1) / 2) * 0.28 + self.r.uniform(-0.05, 0.05)
            tx, ty = x + math.sin(a) * q, base - s * math.cos(a) * q
            w = max(2, q * 0.12)
            bx = x + (i - (n - 1) / 2) * w * 1.3
            mx, my = bx + (tx - bx) * 0.75, base + (ty - base) * 0.75
            self.d.polygon([(bx - w, base), (mx - w, my), (tx, ty), (mx, my), (bx, base)], fill=mix(color, (255, 255, 255), 0.25))
            self.d.polygon([(bx, base), (mx, my), (tx, ty), (mx + w, my), (bx + w, base)], fill=mix(color, (0, 0, 0), 0.25))
        self.glow(x, base - s * h * 0.4, h * 1.4, color, 0.35)

    # ---- buildings
    def house(self, x, base, w, h, wall, roof, lit=(255, 205, 110)):
        self.d.rectangle((x - w / 2, base - h, x + w / 2, base), fill=wall)
        self.d.polygon([(x - w * 0.62, base - h), (x, base - h - w * 0.5), (x + w * 0.62, base - h)], fill=roof)
        for k in (-0.25, 0.25):
            wx, wy = x + w * k, base - h * 0.62
            self.d.rectangle((wx - 2, wy - 2, wx + 2, wy + 2), fill=lit)
            self.glow(wx, wy, 16, lit, 0.25)
        self.d.rectangle((x - 3, base - h * 0.35, x + 3, base), fill=mix(wall, (0, 0, 0), 0.5))

    def tower(self, x, base, w, h, color, lit=None, roof=None):
        self.d.rectangle((x - w / 2, base - h, x + w / 2, base), fill=color)
        self.d.rectangle((x - w / 2, base - h, x - w / 2 + 1, base), fill=mix(color, (255, 255, 255), 0.15))
        if roof:
            self.d.polygon([(x - w * 0.7, base - h), (x, base - h - w * 1.3), (x + w * 0.7, base - h)], fill=roof)
        else:
            for i in range(int(w // 4)):
                if i % 2 == 0:
                    self.d.rectangle((x - w / 2 + i * 4, base - h - 4, x - w / 2 + i * 4 + 3, base - h), fill=color)
        if lit:
            for i in range(max(1, int(h // 26))):
                self.d.rectangle((x - 1, base - h + 10 + i * 24, x + 1, base - h + 15 + i * 24), fill=lit)

    def castle(self, x, base, s, color, lit=None, roof=None):
        for dx, w, h in ((-46, 16, 58), (46, 16, 62), (-22, 20, 84), (24, 20, 76), (0, 26, 104)):
            self.tower(x + dx * s, base, w * s, h * s, mix(color, (0, 0, 0), 0.12 if abs(dx) > 30 else 0), lit, roof)
        self.d.rectangle((x - 50 * s, base - 34 * s, x + 50 * s, base), fill=mix(color, (0, 0, 0), 0.2))

    def pillar(self, x, top, base, w, color):
        self.d.rectangle((x - w / 2, top, x + w / 2, base), fill=color)
        self.d.rectangle((x - w / 2, top, x - w / 2 + 1, base), fill=mix(color, (255, 255, 255), 0.25))
        for y in (top, base - 4):
            self.d.rectangle((x - w * 0.75, y, x + w * 0.75, y + 4), fill=mix(color, (255, 255, 255), 0.12))

    def portal(self, x, base, w, h, frame, inside):
        self.glow(x, base - h / 2, h, inside, 0.55)
        self.d.rectangle((x - w / 2 - 4, base - h - 4, x + w / 2 + 4, base), fill=frame)
        self.d.rectangle((x - w / 2, base - h, x + w / 2, base - 3), fill=mix(inside, (0, 0, 0), 0.25))
        for i in range(26):
            a = i * 0.55
            q = i * 0.6
            px, py = x + math.cos(a) * min(q, w / 2 - 2), base - h / 2 + math.sin(a) * min(q * 1.5, h / 2 - 5)
            self.d.point((px, py), mix(inside, (255, 255, 255), 0.6))
            self.d.point((px + 1, py), mix(inside, (255, 255, 255), 0.3))

    def island(self, x, top, w, h, stone, grass=None):
        for i in range(int(-w / 2), int(w / 2)):
            t = abs(i) / (w / 2)
            q = h * (1 - t ** 1.7) + self.r.randint(-2, 2)
            self.d.line((x + i, top, x + i, top + max(2, q)), fill=mix(stone, (0, 0, 0), 0.25 * t))
        if grass:
            self.d.rectangle((x - w / 2, top - 2, x + w / 2, top + 1), fill=grass)

    # ---- machines and magic
    def gear(self, x, y, r, color, teeth=10, turn=0.0):
        pts = []
        for i in range(teeth * 4):
            q = r if i % 4 in (0, 1) else r * 0.8
            a = turn + i * math.tau / (teeth * 4)
            pts.append((x + math.cos(a) * q, y + math.sin(a) * q))
        self.d.polygon(pts, fill=color)
        self.disc(x, y, r * 0.62, mix(color, (0, 0, 0), 0.35))
        for i in range(4):
            a = turn + i * math.tau / 8
            self.d.line((x - math.cos(a) * r * 0.65, y - math.sin(a) * r * 0.65, x + math.cos(a) * r * 0.65, y + math.sin(a) * r * 0.65),
                        fill=color, width=max(2, int(r * 0.12)))
        self.disc(x, y, r * 0.2, mix(color, (255, 255, 255), 0.25))

    def hexes(self, r, line, fill=None, p=0.0, y0=0, y1=H):
        dy = r * 1.5
        dx = r * math.sqrt(3)
        row = 0
        y = y0
        while y < y1 + r:
            x = (row % 2) * dx / 2
            while x < W + dx:
                pts = [(x + math.cos(math.pi / 6 + k * math.pi / 3) * r, y + math.sin(math.pi / 6 + k * math.pi / 3) * r) for k in range(6)]
                if fill and self.r.random() < p:
                    self.d.polygon(pts, fill=self.r.choice(fill))
                self.d.line(pts + [pts[0]], fill=line)
                x += dx
            y += dy
            row += 1

    def panels(self, y0, y1, size, color, lamp=None):
        for y in range(int(y0), int(y1), size):
            for x in range(0, W, size):
                c = mix(color, (0, 0, 0), self.r.uniform(0, 0.22))
                self.d.rectangle((x, y, x + size - 2, y + size - 2), fill=c)
                self.d.line((x, y, x + size - 2, y), fill=mix(c, (255, 255, 255), 0.12))
                for px, py in ((x + 2, y + 2), (x + size - 4, y + 2), (x + 2, y + size - 4), (x + size - 4, y + size - 4)):
                    self.d.point((px, py), mix(c, (0, 0, 0), 0.4))
                if lamp and self.r.random() < 0.07:
                    self.d.rectangle((x + size // 2 - 3, y + size // 2 - 2, x + size // 2 + 2, y + size // 2 + 1), fill=lamp)
                    self.glow(x + size // 2, y + size // 2, 22, lamp, 0.35)

    def circuit(self, color, n, y0=0, y1=H):
        for _ in range(n):
            x, y = self.r.randrange(0, W, 8), self.r.randrange(int(y0), int(y1), 8)
            for _ in range(self.r.randint(3, 8)):
                q = self.r.choice((16, 24, 40))
                nx, ny = (x + self.r.choice((-q, q)), y) if self.r.random() < 0.55 else (x, y + self.r.choice((-q, q)))
                ny = max(y0, min(y1, ny))
                self.d.line((x, y, nx, ny), fill=color, width=2)
                x, y = nx, ny
            self.d.rectangle((x - 2, y - 2, x + 2, y + 2), fill=mix(color, (255, 255, 255), 0.5))

    def rune_circle(self, x, y, r, color, points=6, flat=1.0):
        self.glow(x, y, r * 1.5, color, 0.35, flat)
        for q in (1.0, 0.92, 0.6):
            self.d.ellipse((x - r * q, y - r * q * flat, x + r * q, y + r * q * flat), outline=color)
        p = [(x + math.cos(-math.pi / 2 + i * math.tau / points) * r * 0.92, y + math.sin(-math.pi / 2 + i * math.tau / points) * r * 0.92 * flat)
             for i in range(points)]
        for i in range(points):
            self.d.line((*p[i], *p[(i + 2) % points]), fill=color)
        for i in range(points * 4):
            a = i * math.tau / (points * 4)
            self.d.point((x + math.cos(a) * r * 0.96, y + math.sin(a) * r * 0.96 * flat), (255, 255, 255))

    def shelves(self, y0, y1, colors, wood):
        self.d.rectangle((0, y0, W, y1), fill=mix(wood, (0, 0, 0), 0.45))
        for y in range(int(y0), int(y1), 34):
            x = 0
            while x < W:
                w, h = self.r.randint(4, 9), self.r.randint(18, 28)
                if self.r.random() < 0.9:
                    c = mix(self.r.choice(colors), (0, 0, 0), self.r.uniform(0.1, 0.45))
                    self.d.rectangle((x, y + 30 - h, x + w - 1, y + 29), fill=c)
                    self.d.line((x + 1, y + 34 - h, x + w - 2, y + 34 - h), fill=mix(c, (255, 230, 160), 0.5))
                x += w
            self.d.rectangle((0, y + 30, W, y + 33), fill=wood)

    def candle(self, x, base, h, color=(235, 225, 205), flame=(255, 190, 90)):
        self.d.rectangle((x - 2, base - h, x + 2, base), fill=color)
        self.d.rectangle((x - 1, base - h - 5, x, base - h - 1), fill=flame)
        self.glow(x, base - h - 3, 26, flame, 0.5)

    def flames(self, y, n, colors=((255, 190, 80), (255, 110, 50))):
        for _ in range(n):
            x, h = self.r.randrange(W), self.r.randint(6, 18)
            self.d.polygon([(x - h * 0.3, y), (x + self.r.randint(-2, 2), y - h), (x + h * 0.3, y)], fill=colors[1])
            self.d.polygon([(x - h * 0.15, y), (x, y - h * 0.6), (x + h * 0.15, y)], fill=colors[0])

    def embers(self, n, colors=((255, 150, 60), (255, 90, 50), (255, 210, 120)), y0=0):
        self.speckle(y0, H, colors, n)

    def waves(self, y, color, light, rows=9):
        self.d.rectangle((0, y, W, H), fill=color)
        for i in range(rows):
            yy = y + 4 + i * (H - y) / rows
            for x in range(0, W, 3):
                if math.sin(x * 0.05 + i * 2.1) + math.sin(x * 0.13 + i) > 0.7:
                    self.d.line((x, yy, x + 3, yy), fill=mix(light, color, i / rows * 0.6))

    def ship(self, x, y, s, hull, sail, flag):
        self.d.polygon([(x - 46 * s, y - 14 * s), (x + 50 * s, y - 14 * s), (x + 36 * s, y + 8 * s), (x - 36 * s, y + 8 * s)], fill=hull)
        self.d.rectangle((x - 48 * s, y - 24 * s, x - 26 * s, y - 14 * s), fill=hull)
        self.d.line((x + 48 * s, y - 14 * s, x + 74 * s, y - 28 * s), fill=hull, width=max(1, int(2 * s)))
        for mx, h in ((-22, 70), (6, 86), (32, 66)):
            self.d.rectangle((x + mx * s - 1, y - (14 + h) * s, x + mx * s + 1, y - 14 * s), fill=hull)
            for k in range(3):
                yy = y - (22 + (k + 1) * h * 0.27) * s
                w = (13 - k * 2.4) * s
                self.d.polygon([(x + mx * s - w, yy), (x + mx * s + w, yy), (x + mx * s + w * 1.25, yy + h * 0.22 * s), (x + mx * s - w * 0.8, yy + h * 0.22 * s)], fill=sail)
        self.d.polygon([(x + 6 * s, y - 100 * s), (x + 24 * s, y - 95 * s), (x + 6 * s, y - 90 * s)], fill=flag)
        for i in range(6):
            self.d.point((x - 30 * s + i * 11 * s, y - 6 * s), (255, 210, 120))

    def dragon(self, x, y, s, color):
        """Silhouette in flight, wings up."""
        p = lambda pts: [(x + a * s, y + b * s) for a, b in pts]
        self.d.polygon(p([(-8, 0), (-60, -46), (-96, -30), (-78, -18), (-86, 0), (-62, -4), (-56, 14), (-36, 4), (-22, 16), (-6, 8)]), fill=color)
        self.d.polygon(p([(10, 0), (46, -56), (88, -52), (70, -34), (80, -20), (56, -18), (54, 2), (34, -4), (24, 12), (10, 8)]), fill=color)
        self.d.polygon(p([(-10, -4), (16, -6), (34, -20), (42, -34), (56, -36), (66, -28), (56, -24), (50, -24), (42, -8), (22, 10), (-6, 12), (-34, 26), (-60, 28), (-78, 40), (-62, 20), (-34, 14)]), fill=color)
        self.d.point((x + 54 * s, y - 31 * s), (255, 220, 120))

    def skull(self, x, y, s, bone, eye):
        self.d.ellipse((x - 26 * s, y - 28 * s, x + 26 * s, y + 16 * s), fill=bone)
        self.d.rectangle((x - 15 * s, y + 8 * s, x + 15 * s, y + 26 * s), fill=bone)
        for k in (-1, 1):
            self.d.ellipse((x + k * 11 * s - 7 * s, y - 8 * s, x + k * 11 * s + 7 * s, y + 7 * s), fill=(8, 4, 10))
            self.disc(x + k * 11 * s, y, 2 * s, eye)
            self.glow(x + k * 11 * s, y, 22 * s, eye, 0.6)
            self.d.polygon([(x + k * 20 * s, y - 20 * s), (x + k * 48 * s, y - 52 * s), (x + k * 44 * s, y - 22 * s), (x + k * 26 * s, y - 6 * s)], fill=mix(bone, (0, 0, 0), 0.25))
        self.d.polygon([(x, y + 6 * s), (x - 3 * s, y + 13 * s), (x + 3 * s, y + 13 * s)], fill=(8, 4, 10))
        for i in range(-3, 4):
            self.d.line((x + i * 4 * s, y + 16 * s, x + i * 4 * s, y + 26 * s), fill=mix(bone, (0, 0, 0), 0.6))

    def sword(self, x, y, h, blade, hilt, a=0.0):
        """Point down, standing at (x, y)."""
        c, s = math.cos(a), math.sin(a)
        p = lambda pts: [(x + u * c - v * s, y - u * s - v * c) for u, v in pts]
        self.d.polygon(p([(0, 0), (h * 0.04, h * 0.08), (h * 0.04, h * 0.72), (-h * 0.04, h * 0.72), (-h * 0.04, h * 0.08)]), fill=blade)
        self.d.polygon(p([(-h * 0.15, h * 0.72), (h * 0.15, h * 0.72), (h * 0.15, h * 0.77), (-h * 0.15, h * 0.77)]), fill=hilt)
        self.d.polygon(p([(-h * 0.02, h * 0.77), (h * 0.02, h * 0.77), (h * 0.02, h * 0.95), (-h * 0.02, h * 0.95)]), fill=mix(hilt, (0, 0, 0), 0.4))

    def crops(self, y0, color, tip, rows=5):
        for i in range(rows):
            y = y0 + i * (H - y0) / rows + 8
            gap = 7 + i * 2
            for x in range(i * 5 % gap, W, gap):
                h = 6 + i * 3
                self.d.line((x, y, x + self.r.randint(-1, 1), y - h), fill=color)
                self.d.rectangle((x - 1, y - h - 2, x + 1, y - h + 1), fill=self.r.choice(tip))
            self.d.line((0, y + 1, W, y + 1), fill=mix(color, (0, 0, 0), 0.6))

    def cave(self, color, top=46, bottom=212):
        """Roof and floor of a cave with stalactites."""
        r = self.r
        x = 0
        while x < W:
            w, h = r.randint(8, 26), r.randint(6, 44)
            self.d.polygon([(x - 4, 0), (x - 4, top * 0.6), (x + w / 2, top * 0.6 + h), (x + w + 4, top * 0.6), (x + w + 4, 0)], fill=mix(color, (0, 0, 0), r.uniform(0, 0.3)))
            x += w
        x = 0
        while x < W:
            w, h = r.randint(10, 30), r.randint(4, 30)
            self.d.polygon([(x - 5, H), (x - 5, bottom + 14), (x + w / 2, bottom + 14 - h), (x + w + 5, bottom + 14), (x + w + 5, H)], fill=mix(color, (0, 0, 0), r.uniform(0, 0.3)))
            x += w

    def torii(self, x, base, w, h, color):
        for k in (-1, 1):
            self.d.rectangle((x + k * w * 0.36 - 4, base - h, x + k * w * 0.36 + 4, base), fill=color)
        self.d.polygon([(x - w * 0.62, base - h - 12), (x + w * 0.62, base - h - 12), (x + w * 0.54, base - h - 2), (x - w * 0.54, base - h - 2)], fill=color)
        self.d.rectangle((x - w * 0.45, base - h + 12, x + w * 0.45, base - h + 18), fill=color)

    def grave(self, x, base, h, color):
        self.d.rectangle((x - h * 0.3, base - h * 0.7, x + h * 0.3, base), fill=color)
        self.d.ellipse((x - h * 0.3, base - h, x + h * 0.3, base - h * 0.4), fill=color)
        self.d.line((x, base - h * 0.75, x, base - h * 0.35), fill=mix(color, (0, 0, 0), 0.5))
        self.d.line((x - h * 0.12, base - h * 0.62, x + h * 0.12, base - h * 0.62), fill=mix(color, (0, 0, 0), 0.5))

    def lightning(self, x, y0, y1, color):
        y = y0
        while y < y1:
            nx, ny = x + self.r.randint(-12, 12), y + self.r.randint(8, 18)
            self.d.line((x, y, nx, ny), fill=color, width=2)
            if self.r.random() < 0.25:
                self.d.line((nx, ny, nx + self.r.choice((-1, 1)) * 18, ny + 14), fill=mix(color, (0, 0, 0), 0.4))
            x, y = nx, ny
        self.glow(x, (y0 + y1) / 2, 90, color, 0.35, 1.6)


SCENES = {}


def scene(f):
    SCENES[f.__name__] = f
    return f


# ------------------------------------------------------------------ the road to the moon

@scene
def expert(c):
    c.sky((24, 10, 44), (96, 30, 110), (190, 70, 150))
    c.stars(90, 110)
    c.disc(360, 150, 34, (255, 170, 215)); c.glow(360, 150, 110, (255, 120, 210), 0.5)
    c.ridge(178, 26, (72, 26, 92), light=(130, 60, 150), seed=4)
    c.castle(120, 200, 1.05, (44, 18, 62), (255, 190, 230))
    c.ridge(214, 10, (34, 14, 48), light=(90, 40, 110), seed=9)
    for x in (300, 330, 372, 410, 452): c.pine(x, 226, c.r.randint(24, 44), (24, 10, 36))
    c.ground(232, (18, 8, 28), (70, 30, 90), 60)


@scene
def maitre(c):
    c.sky((30, 16, 8), (120, 66, 18), (244, 176, 62))
    c.glow(240, 170, 190, (255, 200, 90), 0.6)
    c.disc(240, 168, 40, (255, 226, 150))
    c.ridge(186, 18, (96, 52, 22), light=(170, 100, 40), seed=12)
    for i, x in enumerate((40, 100, 160, 320, 380, 440)): c.pillar(x, 92 + (i % 3) * 14, 236, 16, (74, 42, 24))
    c.d.rectangle((0, 84, 180, 92), fill=(60, 34, 20)); c.d.rectangle((300, 84, W, 92), fill=(60, 34, 20))
    c.sword(240, 236, 120, (255, 240, 200), (150, 90, 30))
    c.ground(234, (38, 22, 14), (190, 120, 50), 20)
    c.embers(80, ((255, 220, 130), (255, 180, 80)))


@scene
def legende(c):
    c.sky((22, 4, 10), (92, 12, 22), (226, 70, 40))
    c.stars(50, 90, ((255, 170, 150), (255, 220, 190)))
    c.moon(96, 66, 24, (230, 80, 70), (255, 130, 100))
    c.dragon(296, 92, 1.25, (18, 4, 8))
    c.ridge(196, 30, (70, 14, 20), light=(150, 40, 30), seed=21, rough=0.6)
    c.ridge(226, 12, (32, 8, 12), light=(110, 30, 24), seed=22)
    c.flames(262, 60)
    c.glow(240, 268, 260, (255, 90, 40), 0.35, 0.4)
    c.embers(110)


@scene
def ascendant(c):
    c.sky((8, 4, 20), (34, 14, 66), (92, 44, 140))
    c.stars(260)
    c.moon(330, 72, 44, (150, 80, 205), (255, 90, 79), (170, 80, 220))
    for i in range(9):
        c.island(60 + i * 30, 238 - i * 15, 34 - i, 14, (64, 44, 96), (150, 110, 210))
    c.d.polygon([(322, 70), (338, 70), (374, 270), (286, 270)], fill=(120, 70, 180))
    c.glow(330, 180, 120, (190, 130, 255), 0.4, 1.5)
    c.ridge(256, 8, (18, 10, 34), light=(90, 60, 140), seed=31)


@scene
def behemoon(c):
    c.sky((6, 6, 18), (18, 20, 46), (40, 44, 80))
    c.stars(280, 170)
    c.disc(92, 62, 26, (70, 140, 200), (150, 220, 255)); c.disc(84, 56, 9, (90, 180, 120)); c.disc(102, 70, 6, (90, 180, 120)); c.glow(92, 62, 80, (90, 170, 255), 0.4)
    c.ridge(184, 16, (92, 96, 128), light=(170, 176, 210), seed=41)
    c.glow(80, 210, 150, (60, 220, 190), 0.35, 0.5); c.glow(400, 210, 150, (255, 80, 60), 0.4, 0.5)
    ys = c.ridge(214, 8, (60, 62, 88), light=(130, 134, 170), seed=42)
    for x in (30, 62, 104): c.crystals(x, int(ys[x]) + 4, 34, (79, 224, 198), 4)
    c.castle(410, 226, 0.7, (52, 14, 18), (255, 110, 70))
    for x in (200, 240, 290): c.crystals(x, int(ys[x]) + 4, 20, (181, 123, 255), 3)
    c.ground(246, (34, 34, 52), (110, 112, 150)); c.speckle(248, H, ((70, 72, 100), (50, 50, 74)), 300)


# ------------------------------------------------------------------ living

@scene
def cuisine(c):
    c.sky((60, 120, 170), (150, 200, 200), (255, 226, 160))
    c.disc(380, 70, 22, (255, 244, 190)); c.glow(380, 70, 120, (255, 220, 130), 0.5)
    c.ridge(170, 14, (96, 150, 96), light=(150, 200, 120), seed=51)
    c.house(110, 198, 56, 38, (164, 112, 70), (150, 50, 44)); c.house(182, 200, 34, 24, (190, 150, 100), (110, 70, 40))
    for x in (30, 250, 300, 430): c.tree(x, 202, 46, (70, 130, 60), (90, 60, 36))
    c.ground(200, (120, 84, 44), (150, 180, 80), 80)
    c.crops(204, (150, 170, 60), ((240, 200, 90), (230, 110, 60), (250, 220, 120)))


@scene
def maison(c):
    c.sky((18, 20, 48), (60, 50, 92), (190, 120, 100))
    c.stars(110, 120)
    c.moon(400, 52, 18, (240, 230, 200), (255, 250, 230), (200, 190, 160))
    c.ridge(186, 14, (40, 40, 70), light=(80, 76, 110), seed=61)
    for x, w, h in ((50, 58, 44), (128, 44, 60), (204, 66, 40), (286, 46, 54), (360, 60, 46), (436, 50, 62)):
        c.house(x, 226, w, h, c.r.choice(((120, 84, 62), (150, 120, 92), (96, 70, 60))), c.r.choice(((92, 40, 40), (60, 60, 88), (70, 48, 36))))
    c.ground(226, (50, 44, 48), (120, 104, 90))
    for x in range(20, W, 64):
        c.d.line((x, 214, x, 240), fill=(40, 34, 36)); c.d.rectangle((x - 2, 210, x + 2, 214), fill=(255, 210, 120)); c.glow(x, 212, 26, (255, 190, 90), 0.4)
    c.speckle(230, H, ((66, 58, 62), (80, 70, 70)), 260)


@scene
def faune(c):
    c.sky((70, 40, 60), (220, 110, 70), (255, 200, 110))
    c.disc(150, 142, 38, (255, 232, 160)); c.glow(150, 142, 150, (255, 190, 90), 0.5)
    c.ridge(180, 10, (150, 80, 50), light=(220, 130, 70), seed=71)
    for x, h in ((60, 64), (330, 86), (430, 58)):
        c.d.rectangle((x - 2, 206 - h, x + 2, 210), fill=(50, 28, 20))
        for k in (-1, 0, 1): c.d.ellipse((x + k * h * 0.32 - h * 0.36, 206 - h * 1.16 + abs(k) * 6, x + k * h * 0.32 + h * 0.36, 206 - h * 0.86 + abs(k) * 6), fill=(64, 58, 28))
    c.ground(206, (92, 56, 30), (190, 130, 60), 220)
    # a long neck and a dog on the horizon
    c.d.polygon([(216, 206), (220, 180), (232, 176), (258, 178), (270, 160), (282, 122), (296, 118), (298, 124), (288, 128), (280, 168), (276, 188), (276, 206), (268, 206), (266, 190), (236, 190), (232, 206), (226, 206), (226, 192), (222, 206)], fill=(46, 26, 22))
    c.d.polygon([(366, 208), (368, 192), (384, 190), (390, 182), (394, 178), (396, 182), (402, 186), (396, 190), (392, 196), (392, 208), (388, 208), (386, 198), (374, 198), (370, 208)], fill=(30, 18, 16))
    c.speckle(210, H, ((130, 84, 40), (70, 42, 24)), 400)


@scene
def village(c):
    c.sky((90, 150, 190), (180, 210, 200), (250, 226, 170))
    c.ridge(160, 24, (110, 140, 130), light=(160, 190, 160), seed=81)
    c.castle(360, 200, 1.1, (120, 116, 122), (70, 60, 60), (150, 50, 50))
    c.ridge(204, 6, (90, 130, 70), light=(150, 190, 100), seed=82)
    for x, col in ((40, (190, 60, 60)), (104, (70, 110, 180)), (168, (220, 170, 70))):
        c.d.rectangle((x - 24, 206, x - 22, 238), fill=(90, 60, 40)); c.d.rectangle((x + 22, 206, x + 24, 238), fill=(90, 60, 40))
        for i in range(6): c.d.rectangle((x - 27 + i * 9, 196, x - 19 + i * 9, 208), fill=col if i % 2 else (240, 230, 210))
        c.d.rectangle((x - 22, 224, x + 22, 238), fill=(130, 88, 54))
        for i in range(8): c.disc(x - 18 + i * 5, 222, 2, c.r.choice(((230, 90, 60), (240, 200, 80), (120, 180, 80))))
    c.ground(238, (120, 100, 70), (180, 160, 110)); c.speckle(240, H, ((140, 118, 84), (100, 82, 58)), 300)
    for x in (230, 262, 294, 428, 456):
        c.d.line((x, 196, x, 240), fill=(70, 50, 36)); c.d.polygon([(x, 196), (x + 18, 201), (x, 208)], fill=(150, 40, 60))


@scene
def mers(c):
    c.sky((16, 30, 60), (40, 96, 130), (240, 170, 110))
    c.disc(110, 142, 26, (255, 220, 150)); c.glow(110, 142, 130, (255, 170, 90), 0.5)
    c.stars(40, 70)
    c.island(430, 150, 120, 10, (40, 60, 60)); c.ridge(1000, 1, (0, 0, 0))
    c.d.polygon([(372, 152), (404, 112), (430, 126), (452, 98), (478, 152)], fill=(34, 52, 60))
    c.waves(150, (18, 62, 88), (120, 190, 200), 13)
    c.ship(262, 178, 1.15, (46, 28, 22), (226, 214, 190), (20, 20, 24))
    c.ship(60, 160, 0.42, (30, 34, 50), (230, 236, 240), (60, 100, 190))
    c.speckle(152, H, ((150, 210, 214), (70, 130, 150)), 120)


# ------------------------------------------------------------------ exploring

@scene
def exploration(c):
    c.sky((50, 110, 180), (130, 190, 220), (236, 236, 210))
    c.ridge(150, 46, (150, 170, 200), light=(240, 246, 255), seed=91, rough=0.55)
    c.ridge(186, 24, (84, 122, 120), light=(130, 170, 140), seed=92)
    c.island(110, 78, 84, 32, (120, 100, 90), (110, 170, 80)); c.tree(96, 78, 30, (80, 150, 70), (90, 64, 40)); c.house(128, 77, 20, 14, (180, 140, 100), (150, 60, 50))
    c.island(214, 50, 46, 20, (120, 100, 90), (110, 170, 80))
    c.d.ellipse((300, 40, 372, 78), fill=(214, 96, 70)); c.d.ellipse((312, 40, 360, 78), fill=(240, 200, 120)); c.d.rectangle((324, 84, 348, 94), fill=(110, 72, 44)); c.d.line((326, 76, 326, 84), fill=(70, 50, 40)); c.d.line((346, 76, 346, 84), fill=(70, 50, 40))
    c.ground(224, (70, 110, 60), (130, 180, 90), 160)
    for _ in range(22): c.pine(c.r.randrange(W), 228 + c.r.randint(0, 20), c.r.randint(16, 34), (40, 84, 58))


@scene
def nether(c):
    c.sky((38, 6, 8), (110, 20, 14), (240, 96, 30))
    c.cave((52, 14, 18), 60, 214)
    c.castle(330, 214, 1.0, (40, 10, 16), (255, 150, 60))
    c.d.rectangle((0, 238, W, H), fill=(255, 120, 30)); c.speckle(238, H, ((255, 200, 80), (220, 70, 20)), 900)
    for x in (70, 180, 430): c.d.rectangle((x, 0, x + 9, 240), fill=(255, 130, 40)); c.d.rectangle((x + 3, 0, x + 5, 240), fill=(255, 210, 110)); c.glow(x + 4, 140, 60, (255, 110, 30), 0.3, 3)
    c.glow(240, 262, 280, (255, 120, 30), 0.5, 0.35)
    c.embers(160)


@scene
def dimensions(c):
    c.sky((14, 12, 34), (40, 36, 80), (90, 80, 130))
    c.stars(200, 180)
    for i, (x, col) in enumerate(((44, (240, 246, 255)), (122, (120, 220, 90)), (200, (90, 160, 120)), (280, (255, 190, 60)), (358, (110, 120, 255)), (436, (40, 200, 200)))):
        top = 206 - (i % 2) * 26
        c.island(x, top, 66, 26, (60, 54, 88), mix(col, (0, 0, 0), 0.35))
        c.portal(x, top, 24, 44, (48, 40, 66), col)
    c.mist(262, 26, (120, 110, 190), 0.5)


@scene
def cavernes(c):
    c.sky((8, 16, 22), (14, 40, 44), (20, 70, 66))
    for x, col in ((60, (255, 90, 80)), (170, (170, 230, 70)), (270, (90, 160, 255)), (370, (255, 150, 220)), (450, (180, 120, 255))): c.glow(x, 170, 110, col, 0.4)
    c.cave((22, 30, 36), 64, 206)
    for x, col, h in ((60, (255, 90, 80), 40), (170, (170, 230, 70), 34), (270, (90, 160, 255), 46), (450, (180, 120, 255), 36)): c.crystals(x, 226, h, col, 5)
    c.mushroom(370, 230, 58, (255, 150, 210), (240, 220, 230)); c.mushroom(402, 232, 34, (255, 170, 220), (240, 220, 230))
    for x in (110, 230, 330, 420): c.crystals(x, 34, 26, c.r.choice(((90, 160, 255), (120, 240, 200))), 3, True)
    c.speckle(60, 210, ((120, 240, 200), (200, 255, 160)), 60)


@scene
def end(c):
    c.sky((10, 6, 18), (30, 16, 46), (70, 44, 92))
    c.stars(220, H, ((220, 200, 240), (180, 140, 220)))
    for x, y, w in ((70, 190, 150), (240, 214, 200), (410, 180, 150), (320, 110, 54), (150, 96, 40)): c.island(x, y, w, w * 0.28, (196, 190, 130), (222, 216, 160))
    for x, h in ((40, 66), (96, 92), (390, 80), (440, 58)): c.tower(x, 186, 14, h, (24, 14, 34)); c.disc(x, 186 - h - 9, 4, (255, 170, 250)); c.glow(x, 186 - h - 9, 26, (230, 120, 255), 0.6)
    c.dragon(250, 82, 0.9, (8, 4, 14))
    for x in (200, 232, 268, 290):
        h = c.r.randint(18, 40); c.d.line((x, 214, x, 214 - h), fill=(110, 70, 120), width=2); c.disc(x, 214 - h, 3, (220, 180, 230))


# ------------------------------------------------------------------ fighting

@scene
def combat(c):
    c.sky((40, 8, 14), (130, 28, 30), (246, 150, 90))
    c.disc(240, 118, 58, (250, 90, 70)); c.glow(240, 118, 150, (255, 100, 70), 0.4)
    c.ridge(190, 20, (80, 24, 34), light=(150, 60, 60), seed=101)
    c.torii(240, 232, 150, 96, (30, 8, 12))
    for x, a in ((60, 0.12), (92, -0.08), (396, 0.1), (430, -0.14)): c.sword(x, 240, 70, (190, 190, 210), (120, 70, 40), a)
    c.ground(232, (34, 14, 18), (140, 60, 50), 60)
    for _ in range(70): x, y = c.r.randrange(W), c.r.randrange(230); c.d.rectangle((x, y, x + 1, y), fill=(255, 180, 190))


@scene
def equipement(c):
    c.sky((16, 12, 30), (40, 28, 62), (84, 52, 96))
    for y in range(0, 210, 18):
        for x in range(-(y // 18 % 2) * 16, W, 32): c.d.rectangle((x, y, x + 30, y + 16), fill=mix((52, 42, 74), (0, 0, 0), c.r.uniform(0, 0.35)))
    c.glow(240, 150, 210, (255, 190, 90), 0.4)
    for x in (40, 440): c.pillar(x, 30, 236, 22, (92, 76, 120)); c.candle(x, 30, 8)
    c.ground(224, (56, 40, 40), (120, 90, 70))
    for _ in range(420):
        x = c.r.gauss(240, 78); y = 250 - max(0, 44 - abs(x - 240) * 0.42) * c.r.random()
        c.d.ellipse((x - 3, y - 2, x + 3, y + 2), fill=c.r.choice(((255, 206, 90), (240, 170, 60), (255, 236, 150))))
    for x, col in ((190, (230, 60, 80)), (230, (80, 200, 255)), (262, (120, 230, 120)), (300, (190, 120, 255))): c.crystals(x, 224, 18, col, 3)
    for x, a in ((150, 0.2), (330, -0.2)): c.sword(x, 246, 84, (180, 220, 255), (200, 150, 60), a)


@scene
def boss(c):
    c.sky((10, 6, 16), (44, 14, 40), (120, 30, 50))
    c.skull(240, 118, 2.1, (70, 50, 74), (255, 80, 60))
    c.ridge(218, 14, (26, 12, 26), light=(90, 30, 50), seed=111)
    for x in (30, 80, 400, 452): c.pillar(x, 120 + c.r.randint(0, 50), 240, 18, (44, 28, 48))
    c.ground(238, (18, 10, 20), (90, 30, 50)); c.flames(266, 40, ((255, 130, 160), (200, 40, 80)))
    c.embers(100, ((255, 90, 80), (255, 150, 170)))


@scene
def lunes(c):
    c.sky((6, 4, 16), (24, 12, 44), (60, 26, 76))
    c.stars(300, 200)
    for x, y, r, col, rim in ((60, 120, 16, (230, 60, 60), (255, 120, 110)), (140, 76, 20, (90, 140, 255), (170, 210, 255)), (240, 58, 32, (150, 80, 205), (255, 90, 79)), (340, 76, 20, (240, 190, 90), (255, 230, 150)), (420, 120, 16, (230, 230, 240), (255, 255, 255))): c.moon(x, y, r, col, rim)
    c.ridge(206, 18, (30, 16, 44), light=(90, 50, 120), seed=121)
    c.tower(240, 222, 16, 60, (20, 12, 30), (255, 110, 200)); c.glow(240, 156, 60, (200, 90, 255), 0.5)
    for x in range(20, W, 34): c.pine(x + c.r.randint(-8, 8), 240, c.r.randint(18, 40), (14, 8, 22))
    c.ground(240, (12, 8, 20), (60, 34, 80), 60)


# ------------------------------------------------------------------ magic

@scene
def ars(c):
    c.sky((22, 12, 50), (70, 40, 120), (190, 110, 190))
    c.stars(130, 140)
    c.rune_circle(240, 96, 66, (210, 160, 255), 8)
    c.ridge(196, 12, (52, 34, 88), light=(120, 80, 170), seed=131)
    for x, col in ((40, (80, 120, 230)), (100, (150, 90, 220)), (380, (220, 90, 110)), (440, (90, 190, 120))): c.tree(x, 226, 74, col, (70, 50, 90))
    c.ground(226, (38, 26, 66), (150, 110, 210), 120)
    for x in (190, 240, 290): c.d.rectangle((x - 8, 206, x + 8, 226), fill=(96, 80, 130)); c.disc(x, 198, 5, (240, 180, 255)); c.glow(x, 198, 34, (220, 140, 255), 0.6)
    c.speckle(100, 230, ((255, 210, 255), (180, 220, 255)), 120)


@scene
def sorts(c):
    c.shelves(0, 204, ((150, 50, 60), (60, 90, 160), (70, 130, 90), (170, 130, 60), (110, 70, 150)), (92, 60, 44))
    c.glow(240, 130, 170, (110, 170, 255), 0.5)
    c.rune_circle(240, 122, 58, (150, 210, 255), 5)
    c.ground(204, (62, 40, 34), (130, 90, 60))
    c.d.rectangle((170, 206, 310, 216), fill=(110, 72, 48)); c.d.rectangle((180, 216, 188, 260), fill=(84, 54, 38)); c.d.rectangle((292, 216, 300, 260), fill=(84, 54, 38))
    c.d.polygon([(206, 206), (238, 200), (240, 206)], fill=(240, 230, 210)); c.d.polygon([(274, 206), (242, 200), (240, 206)], fill=(220, 210, 190))
    for x in (184, 296): c.candle(x, 206, 16)


@scene
def occulte(c):
    c.sky((10, 6, 14), (34, 14, 40), (64, 24, 60))
    for x in (30, 110, 370, 450): c.pillar(x, 0, 210, 24, (48, 34, 58))
    c.ground(200, (30, 20, 36), (80, 50, 90))
    c.rune_circle(240, 226, 110, (220, 90, 255), 5, 0.3)
    c.portal(240, 206, 54, 88, (30, 18, 38), (150, 60, 220))
    for x, y in ((132, 226), (186, 254), (294, 254), (348, 226), (240, 262)): c.candle(x, y, 14, flame=(200, 130, 255))
    c.speckle(40, 200, ((220, 140, 255), (120, 60, 170)), 80)


@scene
def nature(c):
    c.sky((14, 40, 40), (40, 100, 70), (190, 220, 130))
    c.glow(150, 90, 190, (230, 255, 150), 0.45)
    for x in range(-10, 270, 30): c.tree(x + c.r.randint(-6, 6), 228, c.r.randint(90, 150), c.r.choice(((40, 100, 60), (56, 124, 66))), (60, 44, 34))
    c.glow(420, 190, 170, (200, 20, 40), 0.55)
    for x in range(290, 500, 34): h = c.r.randint(70, 120); c.d.line((x, 230, x + 4, 230 - h), fill=(34, 12, 18), width=5); [c.d.line((x + 3, 230 - h * q, x + 3 + k * 24, 230 - h * q - 20), fill=(34, 12, 18), width=2) for q, k in ((0.5, 1), (0.65, -1), (0.85, 1))]
    c.ground(228, (30, 50, 34), (110, 170, 80), 60); c.d.rectangle((290, 228, W, H), fill=(40, 10, 16)); c.speckle(230, H, ((150, 20, 30), (90, 14, 22)), 160)
    c.speckle(60, 220, ((210, 255, 150), (255, 255, 210)), 90)


@scene
def necro(c):
    c.sky((8, 12, 16), (22, 38, 42), (60, 92, 76))
    c.moon(360, 60, 26, (190, 220, 180), (230, 255, 210), (120, 200, 130))
    c.castle(130, 206, 1.1, (18, 22, 30), (130, 255, 150), (12, 14, 22))
    c.ridge(214, 8, (22, 32, 32), light=(60, 90, 74), seed=141)
    for x in (230, 268, 310, 356, 398, 440): c.grave(x, 240, c.r.randint(18, 28), (72, 84, 84))
    c.ground(240, (16, 24, 24), (70, 100, 80), 90)
    c.mist(236, 18, (110, 190, 140), 0.45)


# ------------------------------------------------------------------ machines

@scene
def create(c):
    c.sky((62, 40, 24), (120, 78, 42), (196, 140, 76))
    c.panels(0, 200, 40, (92, 64, 42))
    c.glow(240, 120, 240, (255, 190, 100), 0.4)
    for x, y, r, t in ((70, 80, 58, 0), (160, 130, 40, 0.18), (238, 80, 48, 0.1), (330, 130, 60, 0.05), (426, 74, 46, 0.2), (30, 180, 34, 0.3), (430, 178, 40, 0)): c.gear(x, y, r, c.r.choice(((196, 146, 74), (164, 112, 64), (150, 150, 146))), 12, t)
    c.d.rectangle((0, 214, W, 236), fill=(54, 46, 44))
    for x in range(0, W, 12): c.d.rectangle((x, 214, x + 5, 218), fill=(90, 78, 72))
    for x in range(20, W, 70): c.d.rectangle((x, 196, x + 22, 214), fill=(150, 104, 60)); c.d.rectangle((x + 2, 198, x + 20, 212), fill=(184, 134, 80))
    c.ground(236, (60, 42, 30), (120, 84, 54))


@scene
def mekanism(c):
    c.sky((14, 26, 34), (30, 58, 68), (70, 120, 124))
    c.panels(0, 210, 32, (70, 86, 96), (90, 255, 190))
    for x, col in ((60, (90, 255, 170)), (180, (255, 90, 90)), (300, (90, 170, 255)), (420, (200, 110, 255))):
        c.d.rectangle((x - 26, 110, x + 26, 214), fill=(46, 56, 64)); c.d.rectangle((x - 18, 120, x + 18, 204), fill=mix(col, (0, 0, 0), 0.55)); c.d.rectangle((x - 18, 150, x + 18, 204), fill=col); c.glow(x, 176, 64, col, 0.4)
        c.d.rectangle((x - 5, 0, x + 5, 110), fill=(96, 110, 120)); c.d.rectangle((x - 1, 0, x + 1, 110), fill=col)
    c.ground(214, (36, 44, 52), (120, 140, 150))
    for x in range(0, W, 16): c.d.rectangle((x, 220, x + 7, 224), fill=(230, 190, 60))


@scene
def energie(c):
    c.sky((10, 14, 34), (20, 40, 80), (40, 90, 130))
    c.lightning(90, 0, 200, (190, 230, 255)); c.lightning(396, 0, 190, (190, 230, 255))
    c.ridge(206, 16, (22, 30, 56), light=(70, 110, 160), seed=151)
    for x, col, h in ((60, (230, 60, 60), 44), (140, (240, 170, 60), 54), (240, (90, 220, 255), 88), (340, (120, 240, 120), 54), (420, (190, 120, 255), 44)): c.crystals(x, 230, h, col, 5)
    c.ground(230, (16, 20, 38), (80, 130, 180)); c.circuit((40, 110, 160), 14, 236, 264)


@scene
def draconique(c):
    c.sky((12, 4, 6), (60, 16, 10), (170, 60, 16))
    c.glow(240, 112, 170, (255, 120, 30), 0.6)
    c.disc(240, 112, 34, (255, 170, 70), (255, 230, 160))
    for q in (58, 78, 98): c.d.arc((240 - q, 112 - q * 0.5, 240 + q, 112 + q * 0.5), 10 + q, 230 + q, fill=(255, 150, 60), width=3)
    for k in range(8): a = k * math.tau / 8; x, y = 240 + math.cos(a) * 130, 112 + math.sin(a) * 66; c.d.polygon([(x, y - 9), (x + 7, y), (x, y + 9), (x - 7, y)], fill=(120, 60, 160)); c.d.line((x, y, 240 + math.cos(a) * 40, 112 + math.sin(a) * 26), fill=(255, 110, 40))
    c.dragon(94, 74, 0.6, (14, 4, 8)); c.dragon(404, 60, 0.5, (14, 4, 8))
    c.ridge(222, 12, (30, 10, 14), light=(140, 50, 30), seed=161); c.embers(130)


@scene
def robots(c):
    c.sky((14, 18, 30), (32, 44, 66), (80, 96, 120))
    c.panels(0, 206, 48, (58, 68, 88), (255, 170, 60))
    c.glow(240, 140, 220, (120, 190, 255), 0.35)
    for x, body, eye in ((120, (196, 146, 74), (255, 230, 120)), (240, (150, 110, 210), (240, 170, 255)), (360, (110, 130, 140), (90, 255, 200))):
        c.d.rectangle((x - 20, 184, x - 8, 222), fill=mix(body, (0, 0, 0), 0.45)); c.d.rectangle((x + 8, 184, x + 20, 222), fill=mix(body, (0, 0, 0), 0.45))
        c.d.rectangle((x - 28, 126, x + 28, 186), fill=body); c.d.rectangle((x - 18, 136, x + 18, 166), fill=mix(body, (0, 0, 0), 0.35)); c.disc(x, 151, 7, eye)
        c.d.rectangle((x - 40, 130, x - 30, 176), fill=mix(body, (0, 0, 0), 0.25)); c.d.rectangle((x + 30, 130, x + 40, 176), fill=mix(body, (0, 0, 0), 0.25))
        c.d.rectangle((x - 20, 92, x + 20, 122), fill=mix(body, (255, 255, 255), 0.12))
        for k in (-9, 9): c.d.rectangle((x + k - 3, 102, x + k + 3, 108), fill=eye)
        c.glow(x, 106, 44, eye, 0.5)
    c.ground(222, (36, 42, 56), (120, 140, 170)); c.circuit((70, 90, 130), 10, 230, 262)


@scene
def logistique(c):
    c.sky((22, 26, 32), (44, 50, 60), (84, 90, 96))
    for y in (46, 92, 138, 184):
        for x in range(0, W, 40):
            q = mix((150, 104, 62), (0, 0, 0), c.r.uniform(0, 0.4)); c.d.rectangle((x + 3, y, x + 36, y + 32), fill=q); c.d.rectangle((x + 6, y + 3, x + 33, y + 29), fill=mix(q, (255, 255, 255), 0.08)); c.d.rectangle((x + 17, y + 12, x + 21, y + 18), fill=(200, 200, 190))
        c.d.rectangle((0, y + 33, W, y + 37), fill=(70, 76, 86))
    for x, col in ((60, (80, 180, 255)), (210, (255, 170, 60)), (330, (110, 230, 130)), (430, (230, 90, 110))): c.d.rectangle((x, 0, x + 7, H), fill=mix(col, (0, 0, 0), 0.35)); c.d.rectangle((x + 2, 0, x + 4, H), fill=col); c.glow(x + 3, 130, 50, col, 0.25, 3)
    c.ground(228, (40, 44, 52), (110, 116, 126))


@scene
def ae2(c):
    c.sky((16, 10, 36), (40, 26, 80), (80, 60, 140))
    c.circuit((120, 80, 200), 34); c.circuit((80, 170, 230), 14)
    for x in (70, 160, 320, 410):
        c.d.rectangle((x - 30, 70, x + 30, 200), fill=(196, 200, 214)); c.d.rectangle((x - 25, 75, x + 25, 195), fill=(40, 34, 60))
        for i in range(10): c.d.rectangle((x - 22 + (i % 2) * 23, 80 + i // 2 * 23, x - 2 + (i % 2) * 23, 96 + i // 2 * 23), fill=(70, 62, 96)); c.d.rectangle((x - 6 + (i % 2) * 23, 92 + i // 2 * 23, x - 4 + (i % 2) * 23, 94 + i // 2 * 23), fill=c.r.choice(((90, 255, 150), (90, 180, 255), (255, 160, 70))))
    c.crystals(240, 206, 76, (150, 190, 255), 7)
    c.ground(206, (30, 22, 54), (140, 110, 210)); c.speckle(210, H, ((130, 100, 220), (60, 46, 100)), 200)


@scene
def rs(c):
    c.sky((10, 18, 30), (18, 44, 70), (30, 84, 120))
    c.panels(0, 206, 24, (40, 56, 74), (90, 200, 255))
    for i in range(3):
        x = 110 + i * 130
        c.d.rectangle((x - 44, 88, x + 44, 156), fill=(150, 158, 168)); c.d.rectangle((x - 38, 94, x + 38, 150), fill=(14, 40, 62))
        for k in range(24): c.d.rectangle((x - 34 + k % 6 * 12, 98 + k // 6 * 13, x - 26 + k % 6 * 12, 106 + k // 6 * 13), fill=c.r.choice(((60, 130, 180), (90, 200, 255), (40, 90, 130), (200, 170, 90))))
        c.glow(x, 122, 70, (80, 190, 255), 0.4); c.d.rectangle((x - 6, 156, x + 6, 206), fill=(100, 110, 122))
    c.ground(206, (20, 32, 48), (90, 150, 190)); c.circuit((40, 120, 170), 12, 214, 262)


# ------------------------------------------------------------------ resources

@scene
def mystique(c):
    c.sky((20, 16, 48), (70, 50, 120), (220, 140, 160))
    c.stars(80, 110); c.moon(380, 58, 20, (240, 230, 255), (255, 255, 255), (190, 160, 255))
    c.ridge(166, 14, (56, 44, 96), light=(110, 90, 160), seed=171)
    c.ground(180, (62, 40, 44), (130, 100, 110))
    c.crops(182, (70, 150, 90), ((110, 230, 255), (255, 130, 90), (180, 255, 120), (255, 220, 100), (200, 130, 255)), 6)
    for x in (90, 240, 390): c.glow(x, 224, 90, (150, 220, 255), 0.3, 0.6)


@scene
def abeilles(c):
    c.sky((70, 36, 8), (170, 96, 20), (255, 196, 80))
    c.hexes(26, (110, 60, 14), ((255, 200, 80), (240, 160, 40), (255, 224, 130), (200, 120, 30)), 0.62)
    c.glow(240, 130, 220, (255, 210, 110), 0.35)
    for x, y in ((80, 70), (190, 180), (300, 60), (400, 150), (130, 210), (440, 60)):
        c.d.ellipse((x - 11, y - 7, x + 11, y + 7), fill=(255, 214, 80)); [c.d.rectangle((x + k, y - 6, x + k + 2, y + 6), fill=(50, 30, 20)) for k in (-5, 0, 5)]
        c.d.ellipse((x - 7, y - 15, x + 1, y - 5), fill=(230, 240, 255)); c.d.ellipse((x + 1, y - 15, x + 9, y - 5), fill=(210, 226, 250)); c.d.point((x + 8, y - 2), (20, 10, 10))


@scene
def donnees(c):
    c.sky((4, 14, 16), (8, 40, 40), (16, 80, 70))
    for x in range(0, W, 9):
        y = c.r.randrange(-60, 160)
        for i in range(c.r.randint(6, 26)): c.d.rectangle((x + 2, y + i * 7, x + 4, y + i * 7 + 3), fill=mix((90, 255, 200), (6, 30, 30), i / 26 + 0.25)) if c.r.random() < 0.7 else None
    for x, eye in ((110, (90, 255, 200)), (240, (255, 90, 90)), (370, (190, 120, 255))):
        c.d.rectangle((x - 40, 80, x + 40, 160), fill=(30, 44, 48)); c.d.rectangle((x - 34, 86, x + 34, 154), fill=(8, 24, 26)); c.skull(x, 116, 0.62, mix(eye, (10, 30, 30), 0.55), eye); c.d.rectangle((x - 12, 160, x + 12, 214), fill=(40, 56, 60))
    c.ground(214, (12, 28, 30), (70, 180, 160)); c.circuit((40, 150, 130), 12, 220, 264)


def make(name, seed=None):
    c = Canvas(seed if seed is not None else sum(map(ord, name)))
    SCENES[name](c)
    a = np.asarray(c.img, float)
    dx, dy = (XX - W / 2) / (W / 2), (YY - H / 2) / (H / 2)
    v = np.minimum(1, np.sqrt(dx * dx * 0.6 + dy * dy))
    lum = a.mean(axis=(0, 1)).mean()
    k = min(0.72, 54.0 / max(lum, 1))          # bright scenes are darkened more: the texts stay readable everywhere
    f = k * (1 - 0.45 * v ** 2.2) + DITHER * 0.03
    return Image.fromarray(np.clip(a * f[..., None], 0, 255).astype(np.uint8)).convert("RGBA")


def banner(name):
    """The same scene in full light, as a wide picture at the top of the chapter's first quest."""
    c = Canvas(sum(map(ord, name)))
    SCENES[name](c)
    return c.img.crop((0, 60, W, 228)).convert("RGBA")


if __name__ == "__main__":
    import sys
    names = list(SCENES)
    cols = 5
    rows = (len(names) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * 384, rows * 216))
    for i, n in enumerate(names):
        sheet.paste(make(n).convert("RGB").resize((384, 216), Image.NEAREST), (i % cols * 384, i // cols * 216))
    sheet.save(sys.argv[1] if len(sys.argv) > 1 else "/tmp/walls_all.png")
    print(len(names), "scenes")
