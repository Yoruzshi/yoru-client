#!/usr/bin/env python3
"""Paints Hoshi's original character skins (64x64, classic layout) into src/main/resources/assets/yoru/textures/skins/.
Everything is drawn here from scratch - no third-party art. Run: python3 tools/make_char_skins.py"""
from PIL import Image
import os, random

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/yoru/textures/skins")
os.makedirs(OUT, exist_ok=True)

def hexc(h, a=255):
    h = h.lstrip("#"); return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)
def shade(c, k): return (max(0, min(255, int(c[0] * k))), max(0, min(255, int(c[1] * k))), max(0, min(255, int(c[2] * k))), c[3])

class Skin:
    def __init__(s): s.im = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); s.px = s.im.load()
    def put(s, x, y, c):
        if 0 <= x < 64 and 0 <= y < 64: s.px[x, y] = c
    def rect(s, x, y, w, h, c):
        for j in range(h):
            for i in range(w): s.put(x + i, y + j, c)
    def faces(s, ox, oy, w, h, d):
        """Face rectangles of a box laid out like Minecraft skins: top, bottom, right, front, left, back."""
        return {"top": (ox + d, oy, w, d), "bottom": (ox + d + w, oy, w, d), "right": (ox, oy + d, d, h),
                "front": (ox + d, oy + d, w, h), "left": (ox + d + w, oy + d, d, h), "back": (ox + 2 * d + w, oy + d, w, h)}
    def box(s, ox, oy, w, h, d, c, noise=0.0, seed=1):
        r = random.Random(seed)
        k = {"top": 1.12, "bottom": 0.72, "right": 0.88, "front": 1.0, "left": 0.9, "back": 0.82}
        for n, (x, y, fw, fh) in s.faces(ox, oy, w, h, d).items():
            for j in range(fh):
                for i in range(fw):
                    v = k[n] * (1 + (r.random() - 0.5) * noise)
                    s.put(x + i, y + j, shade(c, v))
    def f(s, part, face, x, y, c, w=1, h=1):
        """Paint on a face of a part at local x,y."""
        ox, oy, pw, ph, pd = PARTS[part]
        fx, fy, fw, fh = s.faces(ox, oy, pw, ph, pd)[face]
        s.rect(fx + x, fy + y, w, h, c)
    def save(s, name): s.im.save(os.path.join(OUT, name + ".png"))

# part: (u, v, w, h, d)
PARTS = {"head": (0, 0, 8, 8, 8), "hat": (32, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "jacket": (16, 32, 8, 12, 4),
         "rarm": (40, 16, 4, 12, 4), "rsleeve": (40, 32, 4, 12, 4), "larm": (32, 48, 4, 12, 4), "lsleeve": (48, 48, 4, 12, 4),
         "rleg": (0, 16, 4, 12, 4), "rpants": (0, 32, 4, 12, 4), "lleg": (16, 48, 4, 12, 4), "lpants": (0, 48, 4, 12, 4)}
BASE = ["head", "body", "rarm", "larm", "rleg", "lleg"]

def mirror(x, w=8): return w - 1 - x

def alien():
    s = Skin(); skin = hexc("#6fcf5a"); suit = hexc("#2c2a4d"); glow = hexc("#3ff0ff"); dark = hexc("#14132b")
    for p in BASE: s.box(*PARTS[p], skin, 0.10, hash(p) & 255)
    for p in ("body", "rarm", "larm", "rleg", "lleg"):
        ox, oy, w, h, d = PARTS[p]
        s.box(ox, oy, w, h, d, suit, 0.06, 7)
    # hands and neck stay green
    for p in ("rarm", "larm"):
        for face in ("front", "back", "left", "right"): s.f(p, face, 0, 9, skin, 4, 3)
    # head: huge slanted black eyes, tiny mouth, forehead spot
    for x, y in [(0, 3), (1, 3), (1, 4), (2, 4), (2, 5)]:
        s.f("head", "front", x, y, dark); s.f("head", "front", mirror(x), y, dark)
    s.f("head", "front", 1, 4, hexc("#5a5ad0")); s.f("head", "front", mirror(1), 4, hexc("#5a5ad0"))
    s.f("head", "front", 3, 7, hexc("#2f7a2a"), 2, 1)
    s.f("head", "front", 3, 1, hexc("#a8ec8a"), 2, 1)
    # glowing antennae spots on the outer head layer
    s.rect(*(PARTS["hat"][0] + 8 + 1, PARTS["hat"][1] + 3), 2, 2, hexc("#ffe86a"))
    s.rect(*(PARTS["hat"][0] + 8 + 5, PARTS["hat"][1] + 3), 2, 2, hexc("#ffe86a"))
    # suit lines
    for part in ("body",):
        s.f(part, "front", 3, 0, glow, 2, 12); s.f(part, "front", 1, 4, glow, 6, 1); s.f(part, "front", 3, 6, hexc("#ffffff"), 2, 2)
        s.f(part, "back", 3, 0, glow, 2, 12)
    for p in ("rarm", "larm"): s.f(p, "front", 1, 2, glow, 2, 1); s.f(p, "front", 1, 6, glow, 2, 1)
    for p in ("rleg", "lleg"): s.f(p, "front", 1, 4, glow, 2, 1); s.f(p, "front", 0, 10, dark, 4, 2); s.f(p, "left", 0, 10, dark, 4, 2); s.f(p, "right", 0, 10, dark, 4, 2); s.f(p, "back", 0, 10, dark, 4, 2)
    return s

def anime_girl():
    s = Skin(); peach = hexc("#ffdcc6"); hair = hexc("#f58ab4"); hair_d = hexc("#d9608f"); hair_l = hexc("#ffc2db"); navy = hexc("#27346b")
    white = hexc("#f7f7fb"); red = hexc("#e2384f"); sock = hexc("#23232f"); shoe = hexc("#6b4026")
    for p in BASE: s.box(*PARTS[p], peach, 0.03, hash(p) & 255)
    # hair: base head hair on top/sides/back, outer layer gives it volume
    for face in ("top", "back", "left", "right"): s.f("head", face, 0, 0, hair, 8, 8)
    s.f("head", "front", 0, 0, hair, 8, 2)
    for x in (0, 1, 3, 4, 6, 7): s.f("head", "front", x, 2, hair, 1, 1)
    s.f("head", "front", 0, 3, hair, 1, 3); s.f("head", "front", 7, 3, hair, 1, 3)
    for x, y in [(2, 2), (5, 2)]: s.f("head", "front", x, y, hair_d)
    ox, oy, w, h, d = PARTS["hat"]
    for face, fx in s.faces(ox, oy, w, h, d).items():
        if face == "front": continue
        fx0, fy0, fw, fh = fx
        for j in range(fh):
            for i in range(fw):
                if face in ("top", "back") or j < 7 - (i % 3 == 0) : s.put(fx0 + i, fy0 + j, shade(hair, 0.92 + 0.12 * ((i + j) % 3 == 0)))
    for i in range(8):
        if i in (0, 2, 5, 7): s.f("hat", "front", i, 0, hair_l); s.f("hat", "front", i, 1, hair)
    for i in (0, 7): s.f("hat", "front", i, 2, hair, 1, 4)
    # face: big eyes
    for ex in (1, 5):
        s.f("head", "front", ex, 3, hexc("#2b1b3a"), 2, 1)
        s.f("head", "front", ex, 4, hexc("#5b4bff"), 2, 1); s.f("head", "front", ex, 5, hexc("#3a2fb0"), 2, 1)
        s.f("head", "front", ex, 4, hexc("#ffffff"), 1, 1)
    s.f("head", "front", 3, 7, hexc("#d9606e"), 2, 1)
    s.f("head", "front", 1, 6, hexc("#ffb0bd"), 1, 1); s.f("head", "front", 6, 6, hexc("#ffb0bd"), 1, 1)
    # school uniform
    s.box(*PARTS["body"], white, 0.02, 3)
    s.f("body", "front", 0, 8, navy, 8, 4); s.f("body", "back", 0, 8, navy, 8, 4); s.f("body", "left", 0, 8, navy, 4, 4); s.f("body", "right", 0, 8, navy, 4, 4)
    for x in (1, 3, 5): s.f("body", "front", x, 9, shade(navy, 1.35), 1, 3)
    for x, y, c in [(0, 0, navy), (1, 1, navy), (2, 2, navy), (7, 0, navy), (6, 1, navy), (5, 2, navy), (3, 0, navy), (4, 0, navy)]: s.f("body", "front", x, y, c)
    s.f("body", "front", 3, 2, red, 2, 2); s.f("body", "front", 2, 2, shade(red, 0.85)); s.f("body", "front", 5, 2, shade(red, 0.85)); s.f("body", "front", 3, 4, red, 2, 2)
    s.f("body", "back", 0, 0, navy, 8, 3)
    for p in ("rarm", "larm"):
        for face in ("front", "back", "left", "right"):
            s.f(p, face, 0, 0, white, 4, 5); s.f(p, face, 0, 5, navy, 4, 1)
    for p in ("rleg", "lleg"):
        for face in ("front", "back", "left", "right"):
            s.f(p, face, 0, 0, navy, 4, 3); s.f(p, face, 0, 3, peach, 4, 1); s.f(p, face, 0, 4, sock, 4, 6); s.f(p, face, 0, 10, shoe, 4, 2)
    return s

def brick_buddy():
    s = Skin(); tan = hexc("#f0c08e"); red = hexc("#c93b3b"); white = hexc("#f4f0e6"); pants = hexc("#38404d"); shoe = hexc("#16181d"); hair = hexc("#5a3a22")
    for p in BASE: s.box(*PARTS[p], tan, 0.04, hash(p) & 255)
    for face in ("top", "back", "left", "right"): s.f("head", face, 0, 0, hair, 8, 3 if face != "top" and face != "back" else 8)
    s.f("head", "front", 0, 0, hair, 8, 2)
    s.f("head", "front", 2, 4, hexc("#1d1d1d"), 1, 2); s.f("head", "front", 5, 4, hexc("#1d1d1d"), 1, 2)
    for x, y in [(2, 6), (3, 7), (4, 7), (5, 6)]: s.f("head", "front", x, y, hexc("#7a3a2a"))
    s.box(*PARTS["body"], red, 0.04, 5)
    for face in ("front", "back"): s.f("body", face, 0, 4, white, 8, 2)
    s.f("body", "left", 0, 4, white, 4, 2); s.f("body", "right", 0, 4, white, 4, 2)
    for p in ("rarm", "larm"):
        for face in ("front", "back", "left", "right"): s.f(p, face, 0, 0, red, 4, 8)
    for p in ("rleg", "lleg"):
        for face in ("front", "back", "left", "right"): s.f(p, face, 0, 0, pants, 4, 10); s.f(p, face, 0, 10, shoe, 4, 2)
    # square studs on top of the head, like a building brick
    ox, oy, w, h, d = PARTS["hat"]
    for x, y in [(2, 2), (5, 2), (2, 5), (5, 5)]: s.rect(ox + 8 + x - 1, oy + y - 1 + 0, 2, 2, hexc("#e8b23a"))
    return s

def cobra():
    s = Skin(); olive = hexc("#41602d"); dark = hexc("#2b4520"); cream = hexc("#e9dbab"); gold = hexc("#f2d130")
    for p in BASE: s.box(*PARTS[p], olive, 0.10, hash(p) & 255)
    # scale pattern over every base face
    for p in BASE:
        ox, oy, w, h, d = PARTS[p]
        for n, (fx, fy, fw, fh) in s.faces(ox, oy, w, h, d).items():
            for j in range(fh):
                for i in range(fw):
                    if (i + j) % 4 == 0 and (i // 2 + j // 2) % 2 == 0: s.put(fx + i, fy + j, shade(s.px[fx + i, fy + j], 0.7))
                    elif (i - j) % 4 == 0 and (i // 2 + j // 2) % 2 == 1: s.put(fx + i, fy + j, shade(s.px[fx + i, fy + j], 1.15))
    # head: cream chin and lip, slit eyes, fangs, brow
    s.f("head", "front", 0, 6, cream, 8, 2); s.f("head", "front", 1, 6, hexc("#b9a975"), 6, 1)
    s.f("head", "front", 2, 7, hexc("#ffffff")); s.f("head", "front", 5, 7, hexc("#ffffff"))
    for ex in (1, 5):
        s.f("head", "front", ex, 3, gold, 2, 2); s.f("head", "front", ex + (1 if ex == 1 else 0), 3, hexc("#101010"), 1, 2)
        s.f("head", "front", ex, 2, dark, 2, 1)
    s.f("head", "front", 3, 0, dark, 2, 3)
    s.f("head", "top", 3, 0, dark, 2, 8)
    # belly stripes on chest, arms and legs
    for j in range(0, 12, 2): s.f("body", "front", 2, j, cream, 4, 1); s.f("body", "front", 2, j + 1, shade(cream, 0.85), 4, 1)
    s.f("body", "front", 0, 0, olive, 2, 12); s.f("body", "front", 6, 0, olive, 2, 12)
    for p in ("rarm", "larm"):
        for j in range(8, 12): s.f(p, "front", 0, j, cream if j % 2 == 0 else shade(cream, 0.85), 4, 1)
    for p in ("rleg", "lleg"): s.f(p, "front", 1, 0, shade(cream, 0.9), 2, 12)
    # hood eyespot on the back (the cobra's "glasses" mark)
    for x, y in [(1, 1), (2, 1), (3, 1), (1, 2), (3, 2), (1, 3), (2, 3), (3, 3), (4, 1), (5, 1), (6, 1), (4, 2), (6, 2), (4, 3), (5, 3), (6, 3), (3, 4), (4, 4)]:
        s.f("body", "back", x, y, cream)
    # outer layer: flared hood flaps around the head
    ox, oy, w, h, d = PARTS["hat"]
    fcs = s.faces(ox, oy, w, h, d)
    for face in ("left", "right", "back"):
        fx, fy, fw, fh = fcs[face]
        for j in range(2, fh):
            for i in range(fw): s.put(fx + i, fy + j, shade(dark, 1.0 + 0.2 * ((i + j) % 3 == 0)))
        for i in range(1, fw - 1, 2): s.put(fx + i, fy + 4, cream)
    return s

if __name__ == "__main__":
    random.seed(7)
    for n, fn in (("alien", alien), ("anime_girl", anime_girl), ("brick_buddy", brick_buddy), ("cobra", cobra)):
        fn().save(n); print(n)
