#!/usr/bin/env python3
"""Paints Hoshi's own skies as OptiFine-style cube packs (3x2 starfield.png, the layout InstantSky draws).

usage: make_skies.py OUT_DIR [name ...]
Every sky is a function of the view direction, so the six faces meet without seams. The face table is the same one
InstantSky uses to place the faces (down, north, south, up, east, west + orientation bits).
"""
import io, json, os, sys, zipfile
import numpy as np
from PIL import Image

N = int(os.environ.get('HOSHI_N', 640))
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

# ---------------------------------------------------------------- space, planets, landscapes
def basis(axis):
    a = np.array(axis, float); a /= np.linalg.norm(a)
    up = np.array([0, 1, 0.]) if abs(a[1]) < .95 else np.array([1, 0, 0.])
    u = np.cross(up, a); u /= np.linalg.norm(u); v = np.cross(a, u)
    return a, u, v

def dirv(x): return x / np.linalg.norm(x)

def deep_space(d, seed=1, tint=(.5, .25, .6), amount=1.0):
    """Dark space with a faint milky band, dust and stars."""
    axis = dirv(np.array([.4, .9, .2]))
    band = np.exp(-((d @ axis) / .3) ** 2)
    n1 = fbm(d * 2.4 + seed, 6, seed); n2 = fbm(d * 3.7 + 11 + seed, 5, seed + 1)
    dust = sm(.5, .72, fbm(d * 6 + 30, 5, seed + 2))
    c = np.tile(np.array([.008, .008, .02]), d.shape[:-1] + (1,))
    c = c + (np.array(tint) * n1[..., None] + np.array([.1, .2, .5]) * n2[..., None]) * (band * (1 - .6 * dust) + .05)[..., None] * .7 * amount
    return c + stars(d, .92, 85, seed + 3) * (.6 + band)[..., None] + stars(d, .988, 40, seed + 9, .3) * 1.5

def sphere(d, axis, R):
    """Exact view of a sphere of angular radius R centred on `axis`: (hit mask, unit normal, angle from the axis)."""
    a, u, v = basis(axis)
    D = 1 / np.sin(R)
    cth = d @ a; th = np.arccos(np.clip(cth, -1, 1))
    disc_ = 1 - D * D * (1 - cth * cth)
    hit = (disc_ > 0) & (cth > 0)
    t = D * cth - np.sqrt(np.maximum(disc_, 0))
    n = t[..., None] * d - D * a
    n = n / np.maximum(np.linalg.norm(n, axis=-1, keepdims=True), 1e-6)
    return hit, n, th

def planet_surface(n, kind, light, frame):
    """Colour of a planet surface from its unit normal (frame = u, v, a of the planet)."""
    u, v, a = frame
    p = np.stack([n @ u, n @ v, n @ a], -1)
    lat = p[..., 1]
    diff = np.clip(n @ light, 0, 1); wrap = np.clip((n @ light) * .8 + .2, 0, 1)
    if kind == "saturn":
        warp = fbm(p * np.array([1.2, 6, 1.2]) + 4, 4, 5)
        b = .5 + .5 * np.sin(lat * 26 + warp * 5)
        col = grad(b * .7 + fbm(p * 3, 3, 2) * .3, [(0, (.52, .38, .24)), (.45, (.82, .68, .46)), (.8, (.92, .83, .62)), (1, (.97, .92, .76))])
        return col * (.05 + .95 * wrap)[..., None]
    land = fbm(p * 2.2 + 5, 6, 3); coast = sm(.5, .52, land)
    clouds = sm(.5, .75, fbm(p * np.array([3, 5, 3]) + 17, 5, 8))
    if kind == "earth":
        ocean = grad(land / .5, [(0, (.01, .06, .22)), (.8, (.03, .22, .5)), (1, (.1, .4, .62))])
        landc = grad(fbm(p * 4, 4, 4), [(0, (.12, .3, .1)), (.5, (.3, .42, .16)), (1, (.55, .5, .3))])
        polar = sm(.78, .92, np.abs(lat))
        surf = ocean * (1 - coast[..., None]) + landc * coast[..., None]
        surf = surf * (1 - polar[..., None]) + np.array([.92, .95, 1]) * polar[..., None]
        cl_col = np.array([1, 1, 1.])
    else:  # alien: violet seas, teal continents
        ocean = grad(land / .5, [(0, (.1, .03, .2)), (.8, (.3, .1, .45)), (1, (.5, .25, .6))])
        landc = grad(fbm(p * 4, 4, 4), [(0, (.05, .3, .3)), (.5, (.12, .5, .45)), (1, (.7, .85, .6))])
        surf = ocean * (1 - coast[..., None]) + landc * coast[..., None]
        polar = sm(.8, .95, np.abs(lat)); surf = surf * (1 - polar[..., None]) + np.array([.85, .95, 1]) * polar[..., None]
        cl_col = np.array([.95, .8, 1.])
    day = surf * (1 - .8 * clouds[..., None]) + cl_col * (clouds * .85)[..., None]
    dayc = day * (.03 + 1.05 * diff)[..., None]
    night = (1 - sm(0, .25, n @ light))
    if kind == "earth":
        dayc = dayc + (sm(.62, .8, fbm(p * 14, 3, 12)) * coast * (1 - clouds * .7) * night)[..., None] * np.array([1, .78, .4]) * .9
    return dayc

def atmosphere(axis, R, th, light_dir, col, width=.06, strength=1.0):
    """Glow hugging the planet's limb, outside it."""
    a = basis(axis)[0]
    out = np.exp(-np.clip(th - R, 0, None) / width) * (th >= R)
    lit = np.clip((dirv(light_dir) @ -a) * .5 + .75, .15, 1.2)
    return np.array(col) * out[..., None] * strength * lit

def saturn(d):
    axis = dirv(np.array([.35, .22, -1])); R = .3
    light = dirv(np.array([-.7, .5, -.3]))
    a, u, v = basis(axis); fr = (u, v, a)
    c = deep_space(d, 4, (.35, .2, .55), .8)
    w = d @ a; X = (d @ u) / np.maximum(w, 1e-3) / np.tan(R); Y = (d @ v) / np.maximum(w, 1e-3) / np.tan(R)
    g = -.45; Xr = X * np.cos(g) - Y * np.sin(g); Yr = X * np.sin(g) + Y * np.cos(g)
    rho = np.sqrt(Xr ** 2 + (Yr / .28) ** 2)
    ring = sm(1.28, 1.34, rho) * (1 - sm(2.35, 2.42, rho)) * (w > 0) * (1 - .92 * sm(1.93, 1.95, rho) * (1 - sm(2.0, 2.02, rho)))
    rb = .55 + .45 * np.sin(rho * 62 + fbm(np.stack([rho * 20] * 3, -1), 3, 7) * 4)
    ring_col = grad(np.clip((rho - 1.3) / 1.1, 0, 1), [(0, (.62, .52, .4)), (.5, (.9, .8, .62)), (1, (.72, .62, .5))]) * rb[..., None] * 1.15
    hit, n, th = sphere(d, axis, R)
    behind = Yr >= 0
    c = over(c, ring_col, ring * .95 * (behind & ~hit))
    c = np.where(hit[..., None], planet_surface(n, "saturn", light, fr), c)
    c = c + atmosphere(axis, R, th, light, (.95, .8, .5), .012, .25)
    c = over(c, ring_col, ring * .95 * (~behind))
    for ax_, r_, col_ in [((.78, .02, -1), .028, (.8, .78, .75)), ((.02, .52, -1), .018, (.65, .6, .55))]:
        h2, n2, _ = sphere(d, ax_, r_)
        c = np.where(h2[..., None], np.array(col_) * (np.clip(n2 @ light, 0, 1) * .95 + .05)[..., None], c)
    return c

def blue_planet(d):
    axis = dirv(np.array([-.15, -.88, -.45])); R = .92
    light = dirv(np.array([.7, -.15, .55]))
    a, u, v = basis(axis); fr = (u, v, a)
    c = deep_space(d, 6, (.3, .35, .8), .7)
    hit, n, th = sphere(d, axis, R)
    surf = planet_surface(n, "earth", light, fr)
    rim = (1 - np.clip(-(n * d).sum(-1), 0, 1)) ** 3.2
    surf = surf + np.array([.25, .5, 1]) * (rim * np.clip(n @ light * .7 + .5, 0, 1))[..., None] * .9
    c = np.where(hit[..., None], surf, c)
    c = c + atmosphere(axis, R, th, light, (.35, .6, 1), .035, 1.1)
    S = dirv(np.array([.75, .02, .62])); m, g = disc(d, S, .02, 1, .25)
    c = c + np.array([1, .92, .75]) * (np.exp(-np.arccos(np.clip(d @ S, -1, 1)) / .06) * .9 + g * .4)[..., None] * (~hit)[..., None]
    return over(c, (1, .98, .92), m * (~hit))

def alien_world(d):
    axis = dirv(np.array([.45, -.35, -.8])); R = .6
    light = dirv(np.array([-.55, .4, .45]))
    a, u, v = basis(axis); fr = (u, v, a)
    c = deep_space(d, 12, (.2, .5, .5), 1.2)
    hit, n, th = sphere(d, axis, R)
    surf = planet_surface(n, "alien", light, fr)
    rim = (1 - np.clip(-(n * d).sum(-1), 0, 1)) ** 3
    surf = surf + np.array([.5, .2, .9]) * (rim * np.clip(n @ light * .7 + .5, 0, 1))[..., None] * .8
    c = np.where(hit[..., None], surf, c)
    c = c + atmosphere(axis, R, th, light, (.65, .35, 1), .04, 1.0)
    for ax_, r_, col_ in [((-.5, .42, -.75), .07, (.85, .8, .9)), ((-.05, .62, -.78), .035, (.9, .65, .55))]:
        h2, n2, _ = sphere(d, ax_, r_)
        sh = (np.clip(n2 @ light, 0, 1) * .95 + .04) * (.7 + .5 * fbm(n2 * 6, 4, 3))
        c = np.where(h2[..., None], np.array(col_) * sh[..., None], c)
    return c

def black_hole(d):
    axis = np.array([.3, .16, -1.]); a, u, v = basis(axis)
    x, y, w = d @ u, d @ v, d @ a
    rr = np.sqrt(x * x + y * y); th = np.arctan2(rr, w); phi = np.arctan2(y, x)
    thE = .3; ths = th - thE ** 2 / np.maximum(th, 1e-3)   # gravitational lens: stars near the hole are pushed outward
    ds = np.cos(ths)[..., None] * a + np.sin(ths)[..., None] * (np.cos(phi)[..., None] * u + np.sin(phi)[..., None] * v)
    c = deep_space(ds, 8, (.5, .2, .5), 1.0)
    ax_ = x / np.maximum(w, 1e-3) / 1.8; ay_ = y / np.maximum(w, 1e-3) / 1.8
    rot = .12; Xr = ax_ * np.cos(rot) - ay_ * np.sin(rot); Yr = ax_ * np.sin(rot) + ay_ * np.cos(rot)
    rho = np.sqrt(Xr ** 2 + (Yr / .16) ** 2)
    disc_a = sm(.1, .125, rho) * (1 - sm(.4, .48, rho)) * (w > 0)
    turb = .6 + .4 * fbm(np.stack([rho * 30, np.arctan2(Yr / .16, Xr) * 3, np.zeros_like(rho)], -1), 4, 2)
    heat = np.clip(1 - (rho - .1) / .36, 0, 1)
    dc = grad(heat ** .8, [(0, (.5, .1, .02)), (.35, (1, .45, .08)), (.7, (1, .8, .45)), (1, (1, .97, .88))])
    boost = (1 + .75 * np.clip(Xr / .3, -1, 1)) * turb * (.4 + 1.6 * heat)   # the side turning towards us is brighter
    c = c * sm(.13, .15, th)[..., None]
    back = Yr > 0
    c = c + dc * (disc_a * boost * (back & (th > .14)))[..., None] * 1.2
    arc = np.exp(-((th - .185) / .035) ** 2) * (.45 + .55 * np.clip(.5 - .5 * np.cos(phi - np.pi / 2), 0, 1) ** .6)
    ring = np.exp(-((th - .146) / .011) ** 2)
    c = c + np.array([1, .72, .35]) * (arc * (1 + .6 * np.cos(phi)) * .55)[..., None] + np.array([1, .95, .85]) * (ring * (.5 + .5 * (1 + np.cos(phi)) / 2))[..., None] * .8
    c = c + dc * (disc_a * boost * (~back))[..., None] * 1.35
    return c + np.array([1, .45, .12]) * (np.exp(-th / .4) * .06 * (w > 0))[..., None]

def spiral_galaxy(d):
    axis = dirv(np.array([-.35, .5, -.8])); a, u, v = basis(axis)
    c = deep_space(d, 15, (.35, .2, .6), .6)
    w = d @ a; x = (d @ u) / np.maximum(w, 1e-3); y = (d @ v) / np.maximum(w, 1e-3)
    rot = .55; X = x * np.cos(rot) - y * np.sin(rot); Y = (x * np.sin(rot) + y * np.cos(rot)) / .5
    r = np.sqrt(X * X + Y * Y) / .95; phi = np.arctan2(Y, X)
    arms = .5 + .5 * np.cos(2 * (phi - 3.4 * np.log(r + .08)))
    clump = fbm(np.stack([X * 9, Y * 9, np.zeros_like(X)], -1), 5, 6)
    dens = np.exp(-r ** 2 * 2.4) * (.25 + .75 * arms ** 1.3) * (.55 + .9 * clump) * (w > 0)
    col = grad(np.clip(r, 0, 1.3) / 1.3, [(0, (1, .82, .55)), (.3, (.85, .75, .95)), (.7, (.5, .62, 1)), (1, (.3, .4, .9))])
    hii = sm(.62, .8, clump) * arms * np.exp(-r ** 2 * 1.6)
    dust = sm(.5, .72, fbm(np.stack([X * 14, Y * 14, np.full_like(X, 3)], -1), 5, 9)) * arms * np.exp(-r ** 2 * 2) * .55
    c = c + col * dens[..., None] * 1.5 * (1 - dust[..., None]) + np.array([1, .35, .55]) * hii[..., None] * .8 + np.array([1, .9, .65]) * np.exp(-r ** 2 * 60)[..., None] * 1.6
    return c + stars(d, .985, 70, 21) * np.exp(-r ** 2 * 1.2)[..., None] * 1.2

def eclipse(d):
    e = d[..., 1]
    c = grad(e, [(-1, (.005, .008, .02)), (-.1, (.03, .03, .06)), (0, (.9, .45, .2)), (.07, (.38, .2, .35)), (.3, (.07, .08, .25)), (1, (.01, .02, .08))])
    c = c + stars(d, .965, 80, 17) * sm(.1, .6, e)[..., None] * 1.2
    S = dirv(np.array([.3, .62, -.72])); a, u, v = basis(S)
    th = np.arccos(np.clip(d @ S, -1, 1)); phi = np.arctan2(d @ v, d @ u)
    streak = .45 + .9 * fbm(np.stack([np.cos(phi) * 2.6, np.sin(phi) * 2.6, np.zeros_like(phi)], -1), 4, 5)
    corona = np.exp(-np.clip(th - .05, 0, None) / (.035 * streak)) * (th > .045) + np.exp(-np.clip(th - .05, 0, None) / .12) * .22
    c = c + np.array([.95, .9, 1.]) * corona[..., None] * 1.1
    c = c + np.array([1, .6, .35]) * (np.exp(-np.clip(th - .05, 0, None) / .02) * (th > .05) * .4)[..., None]
    c = c + np.array([1, .97, .9]) * (np.exp(-((phi - .9) / .1) ** 2) * np.exp(-((th - .05) / .005) ** 2) * 3)[..., None]   # diamond ring
    c = c * (th > .05)[..., None]
    m, g = disc(d, (-.6, .35, .7), .006, .6, .06)
    return over(c + np.array([.9, .95, 1]) * g[..., None] * .3, (1, 1, 1), m)

def landscape(sky_fn, palette, snow=False, layers=5, lake=True, haze=(.8, .6, .6), amp=1.0):
    """Mountain ridges in front of sky_fn; below the horizon a still lake mirrors everything."""
    def scene(d):
        e = d[..., 1]; az = np.arctan2(d[..., 0], d[..., 2])
        col = sky_fn(d)
        for k in range(layers):
            f = 1.3 + .8 * k
            p = np.stack([np.cos(az) * f * 1.1, np.sin(az) * f * 1.1, np.full_like(az, k * 5.7)], -1)
            r = fbm(p, 6, 20 + k); ridge = 1 - np.abs(2 * r - 1)
            h = (.02 + .012 * k) + (.34 - .045 * k) * amp * ridge ** (1.15 + .1 * k)
            mask = sm(h + .0015, h - .0015, e)
            t = k / max(1, layers - 1)
            base = np.array(palette[min(k, len(palette) - 1)])
            shade = base * (.8 + .5 * np.clip(e / np.maximum(h, 1e-3), 0, 1))[..., None]
            lit = np.clip(.5 + 4 * (fbm(p * 1.3 + 3, 4, 40 + k) - r), 0, 1)[..., None]
            lc = shade * (.85 + .25 * lit)
            if snow and k < layers - 1:
                cap = sm(h - .05 - .02 * k, h - .02 - .01 * k, e) * sm(.35, .6, ridge)
                lc = lc * (1 - cap[..., None]) + np.array([.95, .93, 1.0]) * (.65 + .5 * lit) * cap[..., None]
            lc = lc * (1 - .5 * (1 - t)) + np.array(haze) * .5 * (1 - t) * (1 - np.clip(e / np.maximum(h, 1e-3), 0, 1) ** 2)[..., None]
            col = over(col, lc, mask * (e > -.01))
        return col
    def fn(d):
        e = d[..., 1]
        dm = d.copy(); dm[..., 1] = np.abs(e) + (vnoise(np.stack([d[..., 0] * 90, d[..., 2] * 90, np.zeros_like(e)], -1), 3) - .5) * .004 * (e < 0)
        dm = dm / np.linalg.norm(dm, axis=-1, keepdims=True)
        c = scene(dm)
        if not lake: return c
        depth = sm(0, -.5, e)[..., None]
        water = c * .62 * (1 - depth) + np.array([.02, .03, .06]) * depth + np.array(haze) * .05
        return np.where((e < 0)[..., None], water, c)
    return fn

def dawn_sky(d):
    e = d[..., 1]
    c = grad(e, [(-1, (.9, .55, .45)), (0, (1, .72, .45)), (.1, (.98, .55, .5)), (.35, (.6, .45, .75)), (.7, (.28, .35, .7)), (1, (.15, .2, .5))])
    m, g = disc(d, (.15, .08, -1), .03, 1, .25)
    c = c + np.array([1, .8, .5]) * g[..., None] * .9
    cl = cloud_field(d, 1.9, 4, 1.3); a = sm(.5, .72, cl) * sm(0, .1, e) * (1 - sm(.55, .9, e))
    c = over(c, np.array([1, .66, .55]) * (1 - sm(0, .45, e))[..., None] + np.array([.75, .55, .8]) * sm(0, .45, e)[..., None], a * .85)
    return over(c, (1, .97, .85), m)

def night_sky(d):
    e = d[..., 1]
    c = grad(e, [(-1, (.02, .03, .07)), (0, (.12, .16, .3)), (.3, (.05, .07, .2)), (1, (.02, .03, .1))])
    axis = dirv(np.array([.4, .8, .3])); band = np.exp(-((d @ axis) / .22) ** 2)
    c = c + (np.array([.3, .35, .6]) * fbm(d * 3 + 5, 5, 2)[..., None]) * band[..., None] * .55
    c = c + stars(d, .94, 80, 3) * sm(.0, .3, e)[..., None] + stars(d, .99, 45, 6, .3) * 1.4 * sm(.0, .3, e)[..., None]
    m, g = disc(d, (-.45, .5, -.6), .06, .8, .25)
    c = c + np.array([.7, .8, 1]) * g[..., None] * .55
    return over(c, (.95, .96, 1), m)

SKIES.update({
    "Saturn": saturn, "Black Hole": black_hole, "Blue Planet": blue_planet, "Alien World": alien_world,
    "Spiral Galaxy": spiral_galaxy, "Total Eclipse": eclipse,
    "Alpine Dawn": landscape(dawn_sky, [(.35, .3, .5), (.3, .26, .45), (.24, .2, .38), (.17, .15, .3), (.09, .08, .17)], snow=True, haze=(.95, .62, .55), amp=1.5),
    "Moonlit Lake": landscape(night_sky, [(.14, .17, .3), (.1, .13, .25), (.07, .09, .19), (.045, .06, .13), (.02, .03, .07)], haze=(.3, .38, .6), amp=1.3),
    "Aurora Lake": landscape(aurora, [(.08, .12, .2), (.06, .09, .16), (.04, .06, .12), (.025, .04, .08), (.01, .02, .04)], haze=(.1, .35, .35), amp=1.2),
})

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
