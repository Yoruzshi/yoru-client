#!/usr/bin/env python3
"""Hoshi 4D skin parts: extra textured cuboids on top of the flat skin. Writes, per character, a 64x64 texture
(assets/yoru/textures/skins/<name>_4d.png) and a model file (assets/yoru/models4d/<name>.json). All art is drawn here.
Attach: 0 head, 1 body, 2 right arm, 3 left arm, 4 right leg, 5 left leg. Pixel units, y points down, -z is the front."""
from PIL import Image
import json, os, random

ROOT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/yoru")
TEX = os.path.join(ROOT, "textures/skins"); MOD = os.path.join(ROOT, "models4d")
os.makedirs(TEX, exist_ok=True); os.makedirs(MOD, exist_ok=True)
H, B, RA, LA, RL, LL = range(6)

def hexc(h): h = h.lstrip("#"); return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)
def shade(c, k): return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)

class Sheet:
    def __init__(s): s.im = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); s.px = s.im.load(); s.x = 0; s.y = 0; s.row = 0; s.items = []
    def alloc(s, w, h, d):
        W, Hh = 2 * d + 2 * w, d + h
        if s.x + W > 64: s.x = 0; s.y += s.row; s.row = 0
        assert s.y + Hh <= 64, "sheet full"
        u, v = s.x, s.y; s.x += W; s.row = max(s.row, Hh); return u, v
    def faces(s, u, v, w, h, d):
        return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
                "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
    def paint(s, u, v, w, h, d, color, style="solid", accent=None, seed=0):
        r = random.Random(seed); k = {"top": 1.15, "bottom": 0.7, "right": 0.88, "front": 1.0, "left": 0.9, "back": 0.82}
        for n, (fx, fy, fw, fh) in s.faces(u, v, w, h, d).items():
            for j in range(fh):
                for i in range(fw):
                    c = shade(color, k[n])
                    if style == "hair": c = shade(c, 1.12 if i % 2 == 0 else 0.9)
                    elif style == "scales": c = shade(c, 0.72 if (i + j) % 4 == 0 else (1.12 if (i - j) % 4 == 0 else 1.0))
                    elif style == "pleats": c = shade(c, 1.18 if i % 2 == 0 else 0.86)
                    elif style == "glow":
                        cx, cy = (fw - 1) / 2, (fh - 1) / 2
                        c = shade(color, 1.25 - 0.35 * (abs(i - cx) / max(1, fw) + abs(j - cy) / max(1, fh)) * 2)
                    elif style == "stripe" and accent and j % 3 == 0: c = shade(accent, k[n])
                    c = shade(c, 1 + (r.random() - 0.5) * 0.06)
                    s.px[fx + i, fy + j] = c

def build(name, spec):
    sh = Sheet(); cubes = []
    for (att, (w, h, d), (x, y, z), rot, color, style, accent) in spec:
        u, v = sh.alloc(w, h, d); sh.paint(u, v, w, h, d, hexc(color), style, hexc(accent) if accent else None, hash((name, x, y, z)) & 255)
        cubes.append({"p": att, "u": u, "v": v, "w": w, "h": h, "d": d, "x": x, "y": y, "z": z, "rx": rot[0], "ry": rot[1], "rz": rot[2]})
    sh.im.save(os.path.join(TEX, name + "_4d.png"))
    json.dump({"texture": name + "_4d", "cuboids": cubes}, open(os.path.join(MOD, name + ".json"), "w"))

Z0 = (0, 0, 0)
# head box spans x -4..4, y -8..0, z -4..4; body x -4..4, y 0..12, z -2..2; arms: right x -3..1, left x -1..3, y -2..10; legs y 0..12
build("alien", [
    (H, (1, 4, 1), (-2.5, -12.5, -0.5), (0, 0, -12), "#7ad665", "solid", None),
    (H, (1, 4, 1), (1.5, -12.5, -0.5), (0, 0, 12), "#7ad665", "solid", None),
    (H, (2, 2, 2), (-5.2, -15.2, -1), Z0, "#ffe86a", "glow", None),
    (H, (2, 2, 2), (3.2, -15.2, -1), Z0, "#ffe86a", "glow", None),
    (H, (3, 3, 1), (-4.2, -5.5, -4.6), (0, 0, 14), "#101024", "solid", None),   # big raised eyes, slanted
    (H, (3, 3, 1), (1.2, -5.5, -4.6), (0, 0, -14), "#101024", "solid", None),
    (B, (4, 1, 1), (-2, 4, -2.6), Z0, "#3ff0ff", "glow", None),                  # chest light bar
    (RA, (5, 3, 5), (-3.5, 9, -2.5), Z0, "#6fcf5a", "solid", None),                # big three-fingered hands
    (LA, (5, 3, 5), (-1.5, 9, -2.5), Z0, "#6fcf5a", "solid", None),
])
build("anime_girl", [
    (H, (3, 11, 3), (-7, -7, 0.5), (0, 0, 8), "#f58ab4", "hair", None),            # twin tails
    (H, (3, 11, 3), (4, -7, 0.5), (0, 0, -8), "#f58ab4", "hair", None),
    (H, (3, 3, 3), (-6.5, -9, -1), Z0, "#e2384f", "solid", None),                  # hair ribbons
    (H, (3, 3, 3), (3.5, -9, -1), Z0, "#e2384f", "solid", None),
    (H, (1, 3, 1), (-0.5, -11, -3), (-20, 0, 0), "#f58ab4", "hair", None),         # ahoge
    (H, (10, 1, 5), (-5, -9, -4.5), Z0, "#f58ab4", "hair", None),                  # fringe top
    (B, (10, 4, 6), (-5, 8, -3), Z0, "#27346b", "pleats", None),                   # skirt
    (B, (4, 2, 1), (-2, 1, -3), Z0, "#e2384f", "solid", None),                     # bow
    (B, (1, 3, 1), (-0.5, 3, -3), Z0, "#e2384f", "solid", None),
])
build("brick_buddy", [
    (H, (3, 2, 3), (-3.5, -10, -3.5), Z0, "#e8b23a", "solid", None),                # studs on top
    (H, (3, 2, 3), (0.5, -10, -3.5), Z0, "#e8b23a", "solid", None),
    (H, (3, 2, 3), (-3.5, -10, 0.5), Z0, "#e8b23a", "solid", None),
    (H, (3, 2, 3), (0.5, -10, 0.5), Z0, "#e8b23a", "solid", None),
    (RA, (5, 3, 5), (-3.5, 9, -2.5), Z0, "#f2c14e", "solid", None),                 # claw hands
    (LA, (5, 3, 5), (-1.5, 9, -2.5), Z0, "#f2c14e", "solid", None),
    (RA, (5, 4, 5), (-3.5, -2, -2.5), Z0, "#b52f2f", "solid", None),                 # square shoulder pads
    (LA, (5, 4, 5), (-1.5, -2, -2.5), Z0, "#b52f2f", "solid", None),
    (RL, (5, 3, 5), (-2.5, 9, -2.5), Z0, "#16181d", "solid", None),                  # chunky boots
    (LL, (5, 3, 5), (-2.5, 9, -2.5), Z0, "#16181d", "solid", None),
])
build("cobra", [
    (H, (1, 6, 4), (-6.5, -6, -2), (0, 0, 24), "#2b4520", "scales", None),            # hood flaps
    (H, (1, 6, 4), (5.5, -6, -2), (0, 0, -24), "#2b4520", "scales", None),
    (H, (10, 8, 1), (-5, -7, 4), Z0, "#34522a", "scales", None),                      # hood plate behind the head
    (H, (2, 1, 3), (-1, -2, -7), Z0, "#d83a3a", "solid", None),                       # tongue
    (B, (4, 3, 4), (-2, 8, 2), Z0, "#41602d", "scales", None),                        # tail
    (B, (3, 3, 4), (-1.5, 9, 6), Z0, "#3a5829", "scales", None),
    (B, (2, 2, 4), (-1, 10, 10), Z0, "#34522a", "scales", None),
    (B, (1, 1, 3), (-0.5, 10.5, 14), Z0, "#2b4520", "scales", None),
])
print("ok")
