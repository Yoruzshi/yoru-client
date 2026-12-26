#!/usr/bin/env python3
"""Paints Hoshi's own skies as OptiFine-style cube packs (3x2 starfield.png, the layout InstantSky draws).

usage: make_skies.py OUT_DIR [name ...]
Every sky is a function of the view direction, so the six faces meet without seams. The face table is the same one
InstantSky uses to place the faces (down, north, south, up, east, west + orientation bits).
"""
import io, json, sys, zipfile
import numpy as np
from PIL import Image

N = 640
FACE = [(0, 0, 6), (2, 0, 0), (1, 1, 6), (1, 0, 1), (0, 1, 5), (2, 1, 3)]

def dirs(face):
    col, row, o = FACE[face]
    t = (np.arange(N) + 0.5) / N
    u, v = np.meshgrid(t, t)
    if o & 4: v = 1 - v
    if o & 2: u = 1 - u
    if o & 1: u, v = v, u
    xl, zl = u * 200 - 100, v * 200 - 100
    c = np.full_like(xl, 100.0)
    x, y, z = [(xl, -c, zl), (xl, -zl, -c), (xl, zl, c), (xl, c, -zl), (c, xl, zl), (-c, -xl, zl)][face]
    n = np.sqrt(x * x + y * y + z * z)
    return np.stack([x / n, y / n, z / n], -1)

def h3(ix, iy, iz, seed):
    h = (ix * 73856093) ^ (iy * 19349663) ^ (iz * 83492791) ^ (seed * 2654435761)
    h = (h ^ (h >> 13)) * 1274126177
    h = (h ^ (h >> 16)) & 0xFFFFFFFF
    return h / 4294967296.0

def vnoise(p, seed=0):
    i = np.floor(p).astype(np.int64); f = p - i; f = f * f * (3 - 2 * f)
    out = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (f[..., 0] if dx else 1 - f[..., 0]) * (f[..., 1] if dy else 1 - f[..., 1]) * (f[..., 2] if dz else 1 - f[..., 2])
                out = out + w * h3(i[..., 0] + dx, i[..., 1] + dy, i[..., 2] + dz, seed)
    return out

def fbm(p, oct=5, seed=0):
    a, s, tot = 0.5, 1.0, 0
    for k in range(oct):
        tot = tot + a * vnoise(p * s, seed + k); a *= 0.5; s *= 2.03
    return tot / (1 - 0.5 ** oct)

def grad(e, stops):
    xs = [s[0] for s in stops]
    return np.stack([np.interp(e, xs, [s[1][c] for s in stops]) for c in range(3)], -1)

def stars(d, density=0.93, K=70, seed=3, size=0.22):
    p = d * K; i = np.floor(p).astype(np.int64); f = p - i
    r = h3(i[..., 0], i[..., 1], i[..., 2], seed)
    cx = h3(i[..., 0], i[..., 1], i[..., 2], seed + 7); cy = h3(i[..., 0], i[..., 1], i[..., 2], seed + 11); cz = h3(i[..., 0], i[..., 1], i[..., 2], seed + 13)
    dist = np.sqrt((f[..., 0] - (0.2 + 0.6 * cx)) ** 2 + (f[..., 1] - (0.2 + 0.6 * cy)) ** 2 + (f[..., 2] - (0.2 + 0.6 * cz)) ** 2)
    b = np.clip(1 - dist / size, 0, 1) ** 2 * (r > density) * (0.35 + 0.65 * ((r - density) / (1 - density)))
    tint = np.stack([0.85 + 0.15 * cx, 0.88 + 0.1 * cy, 1.0 - 0.15 * cz], -1)
    return b[..., None] * tint

def sm(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)

def disc(d, axis, r, glow, gs=0.15):
    axis = np.array(axis, float); axis /= np.linalg.norm(axis)
    ang = np.arccos(np.clip(d @ axis, -1, 1))
    return sm(r + 0.004, r - 0.004, ang), np.exp(-ang / gs) * glow

def over(base, col, a): return base * (1 - a[..., None]) + np.array(col) * a[..., None]

def cloud_field(d, scale=2.2, seed=1, stretch=1.0):
    e = d[..., 1]; k = 1 / (np.abs(e) * stretch + 0.22)
    p = np.stack([d[..., 0] * k * scale, d[..., 2] * k * scale, np.full_like(e, seed * 7.3)], -1)
    return fbm(p, 5, seed)

# ---------------------------------------------------------------- skies
def cozy_dusk(d):
    e = d[..., 1]
    c = grad(e, [(-1, (.10, .06, .16)), (0, (.96, .70, .38)), (.08, (.88, .45, .54)), (.3, (.48, .25, .53)), (.65, (.18, .11, .35)), (1, (.07, .05, .18))])
    c = c + stars(d, .955) * sm(.12, .5, e)[..., None]
    m, g = disc(d, (-.5, .35, -.8), .05, .18)
    c = c + np.array([1, .8, .6]) * g[..., None] * .35
    cl = cloud_field(d, 2.0, 2) ; a = sm(.52, .72, cl) * sm(0, .12, e) * (1 - sm(.55, .9, e))
    lit = np.array([1, .62, .66]) * (1 - sm(0, .5, e))[..., None] + np.array([.5, .3, .6]) * sm(0, .5, e)[..., None]
    c = over(c, lit, a * .8)
    return over(c, (1, .94, .82), m)

def aurora(d):
    e = d[..., 1]; az = np.arctan2(d[..., 0], d[..., 2])
    c = grad(e, [(-1, (.01, .02, .04)), (0, (.05, .13, .18)), (.4, (.03, .06, .14)), (1, (.01, .02, .07))])
    c = c + stars(d, .93, 80, 5) * sm(0, .3, e)[..., None]
    p = np.stack([np.cos(az) * 1.3, np.sin(az) * 1.3, e * 2.2], -1)
    wob = fbm(p * 1.1, 4, 3)
    center = .42 + .2 * (wob - .5) + .05 * np.sin(az * 3)
    band = np.exp(-((e - center) / .13) ** 2) * (.35 + .65 * fbm(np.stack([az * 3, e * 8, np.zeros_like(e)], -1), 4, 9)) * sm(.05, .2, e)
    col = grad(np.clip((e - .2) * 2, 0, 1), [(0, (.2, 1, .55)), (.6, (.25, .85, .8)), (1, (.7, .35, .95))])
    return c + col * band[..., None] * 1.1

def nebula(d):
    e = d[..., 1]
    c = np.tile(np.array([.012, .012, .03]), e.shape + (1,))
    axis = np.array([.3, 1, .25]); axis /= np.linalg.norm(axis)
    band = np.exp(-((d @ axis) / .28) ** 2)
    n1 = fbm(d * 2.2 + 3, 6, 1); n2 = fbm(d * 3.1 + 9, 6, 2); n3 = fbm(d * 1.4 + 20, 5, 3)
    dust = sm(.5, .7, fbm(d * 5 + 40, 5, 4))
    col = np.array([.55, .12, .5])[None, None] * n1[..., None] * 1.3 + np.array([.12, .25, .7]) * n2[..., None] * 1.2 + np.array([.1, .6, .6]) * (n3 ** 2)[..., None] * .8
    c = c + col * (band * (1 - .65 * dust) + .12)[..., None]
    c = c + stars(d, .90, 90, 4) * (.6 + band)[..., None] + stars(d, .985, 40, 8, .3) * 1.5
    return c

def candy(d):
    e = d[..., 1]
    c = grad(e, [(-1, (.95, .75, .85)), (0, (1, .86, .82)), (.25, (.78, .84, 1)), (1, (.42, .58, .95))])
    m, g = disc(d, (.4, .5, -.7), .06, .5, .3)
    c = c + np.array([1, .95, .8]) * g[..., None] * .5
    cl = cloud_field(d, 1.5, 5, .8); a = sm(.46, .7, cl) * sm(-.05, .1, e)
    shade = np.clip(.75 + .4 * (cl - .5), 0, 1)[..., None]
    c = over(c, np.array([1, .96, .98]) * shade + np.array([.15, .02, .06]) * (1 - shade), a * .92)
    return over(c, (1, .98, .9), m)

def golden(d):
    e = d[..., 1]
    c = grad(e, [(-1, (.35, .2, .15)), (0, (1, .8, .42)), (.1, (1, .6, .3)), (.4, (.6, .5, .7)), (1, (.2, .26, .52))])
    m, g = disc(d, (.2, .07, -1), .035, 1, .35)
    c = c + np.array([1, .75, .4]) * g[..., None] * .8
    cl = cloud_field(d, 1.8, 6, 1.2); a = sm(.5, .72, cl) * sm(0, .08, e) * (1 - sm(.6, .95, e))
    c = over(c, np.array([1, .72, .45]) * (1 - sm(0, .5, e))[..., None] + np.array([.6, .5, .7]) * sm(0, .5, e)[..., None], a * .85)
    return over(c, (1, .97, .85), m)

def blue_hour(d):
    e = d[..., 1]
    c = grad(e, [(-1, (.03, .05, .12)), (0, (.35, .62, .85)), (.12, (.18, .32, .62)), (.5, (.07, .1, .28)), (1, (.03, .04, .14))])
    c = c + stars(d, .965, 60, 6) * sm(.2, .6, e)[..., None] * .8
    cl = cloud_field(d, 1.2, 7, 2.2); a = sm(.55, .8, cl) * sm(0, .1, e) * (1 - sm(.7, .98, e))
    c = over(c, (.55, .7, .95), a * .55)
    return c

def starfall(d):
    e = d[..., 1]
    c = grad(e, [(-1, (.01, .01, .03)), (0, (.12, .06, .22)), (.5, (.05, .04, .15)), (1, (.02, .02, .08))])
    c = c + stars(d, .90, 85, 2) * 1.1 + stars(d, .985, 45, 9, .3) * 1.6
    rng = np.random.default_rng(11)
    for _ in range(9):
        a = rng.normal(size=3); a /= np.linalg.norm(a)
        if a[1] < .1: a[1] = abs(a[1]) + .3; a /= np.linalg.norm(a)
        b = rng.normal(size=3); b -= a * (a @ b); b /= np.linalg.norm(b)
        nrm = np.cross(a, b); t = np.arctan2(d @ b, d @ a)
        dist = np.abs(d @ nrm); length = .22 + .2 * rng.random()
        s = np.clip(1 - t / length, 0, 1) * (t > 0) * (t < length)
        c = c + np.array([.9, .85, 1]) * (np.exp(-(dist / .0035) ** 2) * s ** 1.7)[..., None] * 1.6
    return c

SKIES = {"Cozy Dusk": cozy_dusk, "Aurora Night": aurora, "Nebula": nebula, "Candy Clouds": candy,
         "Golden Hour": golden, "Blue Hour": blue_hour, "Starfall": starfall}

def render(fn):
    img = np.zeros((N * 2, N * 3, 3))
    for f in range(6):
        col, row, _ = FACE[f]
        img[row * N:(row + 1) * N, col * N:(col + 1) * N] = fn(dirs(f))
    img = np.clip(img, 0, 1) ** (1 / 1.05)
    return Image.fromarray((img * 255 + .5).astype(np.uint8))

PROPS = "startFadeIn=18:30\nendFadeIn=18:45\nendFadeOut=18:30\nmethod=replace\nblend=alpha\nrotate=true\naxis=0.0 -0.2 0.0\nsource=./starfield.png\n"

if __name__ == "__main__":
    out = sys.argv[1]; names = sys.argv[2:] or list(SKIES)
    for n in names:
        buf = io.BytesIO(); render(SKIES[n]).save(buf, "PNG", optimize=True)
        with zipfile.ZipFile(f"{out}/{n}.zip", "w", zipfile.ZIP_DEFLATED) as z:
            z.writestr("pack.mcmeta", json.dumps({"pack": {"description": f"Hoshi sky - {n}", "pack_format": 64, "min_format": [30, 0], "max_format": [999, 0]}}))
            z.writestr("assets/minecraft/optifine/sky/world0/sky6.properties", PROPS)
            z.writestr("assets/minecraft/optifine/sky/world0/starfield.png", buf.getvalue())
        print(n, len(buf.getvalue()) // 1024, "KB")
