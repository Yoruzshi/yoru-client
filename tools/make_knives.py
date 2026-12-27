#!/usr/bin/env python3
"""Merges community knife packs into one resource pack (vendor/resourcepacks/Hoshi_Knives.zip).

usage: make_knives.py OUT.zip KARAMBIT.zip COUNTERCRAFT.zip CSKNIVES.zip
Each pack keeps its models under its own folder (kv/, cc/, cs/) in the minecraft namespace; one diamond_sword.json
selects them by custom name, the way PvP Packs already discovers 3D swords. Pack authors are listed in CREDITS.txt.
"""
import json, math, re, sys, zipfile, os

def jload(zf, name):
    t = zf.read(name).decode("utf-8-sig")
    return json.loads(re.sub(r",(\s*[}\]])", r"\1", t))


def _rz(a):
    c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); return [[c, -s, 0], [s, c, 0], [0, 0, 1]]
def _ry(a):
    c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); return [[c, 0, s], [0, 1, 0], [-s, 0, c]]
def _mm(a, b): return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
def _mv(m, v): return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]

def hand_pose(m, base_rot, base_tr, base_scale, ry, rz):
    """Display transform for a model whose blade points up (+Y) so it sits in the hand like a vanilla sword sprite
    (blade diagonal, tip top-right). Minecraft applies translate, then rotate (Rz*Ry*Rx), then scale around (8,8,8);
    the translation also cancels the offset between the model's own centre and (8,8,8)."""
    els = m["elements"]
    lo = [min(e["from"][i] for e in els) for i in range(3)]
    hi = [max(e["to"][i] for e in els) for i in range(3)]
    ctr = [(lo[i] + hi[i]) / 2 for i in range(3)]
    ext = max(hi[i] - lo[i] for i in range(3))
    sc = base_scale * max(0.3, min(1.4, 16.0 / ext))
    # Minecraft's rotationXYZ is Rx*Ry*Rz: Rz tilts the sprite in its own plane first, then Ry turns it to the side.
    # A sprite blade is already 45 degrees to the right, so an upright (+Y) blade needs 45 degrees less roll.
    M = _mm(_ry(ry), _rz(rz - 45))
    off = _mv(M, [(ctr[i] - 8) * sc for i in range(3)])
    tr = [round(base_tr[i] - off[i], 3) for i in range(3)]
    return {"rotation": [0, ry, rz - 45],
            "translation": tr, "scale": [round(sc, 3)] * 3}

def _rx(a):
    c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); return [[1, 0, 0], [0, c, -s], [0, s, c]]

def keep_pose(m, key, base_tr, sc):
    """Keeps the author's own rotation for this hand (their karambits are modelled to be held that way, the generic upright
    pose flips them) but re-centres the model on the hand and sets one scale, since the author's pose has no translation."""
    d = m["display"][key]; rx, ry, rz = d["rotation"]
    els = m["elements"]
    ctr = [(min(e["from"][i] for e in els) + max(e["to"][i] for e in els)) / 2 for i in range(3)]
    M = _mm(_rx(rx), _mm(_ry(ry), _rz(rz)))
    off = _mv(M, [(ctr[i] - 8) * sc for i in range(3)])
    return {"rotation": [rx, ry, rz], "translation": [round(base_tr[i] - off[i], 3) for i in range(3)], "scale": [sc] * 3}

def fix_display_keep(m):
    for k, tr, sc in (("firstperson_righthand", [1.13, 3.2, 1.13], .24), ("firstperson_lefthand", [-1.13, 3.2, 1.13], .24),
                      ("thirdperson_righthand", [0, 4, 0.5], .34), ("thirdperson_lefthand", [0, 4, 0.5], .34)):
        if k in m.get("display", {}): m["display"][k] = keep_pose(m, k, tr, sc)

def fix_display(m):
    d = m.setdefault("display", {})
    d["firstperson_righthand"] = hand_pose(m, 0, [1.13, 3.2, 1.13], 0.58, -90, 25)
    d["firstperson_lefthand"] = hand_pose(m, 0, [1.13, 3.2, 1.13], 0.58, 90, -25)
    d["thirdperson_righthand"] = hand_pose(m, 0, [0, 4, 0.5], 0.85, -90, 55)
    d["thirdperson_lefthand"] = hand_pose(m, 0, [0, 4, 0.5], 0.85, 90, -55)

def clean(label):
    label = re.sub(r"\s*\|\s*Pattern #\d+", "", label)
    label = label.replace(" | ", " ").replace("|", " ")
    return re.sub(r"\s+", " ", label).strip()

out_path, kv_zip, cc_zip, cs_zip = sys.argv[1:5]
SKIP_CC = {"", "EsdEgg", "EsdEggAn", "cigarette", "instruments", "less"}  # not knives
cases, files, seen = [], {}, set()

def add_model(zf, prefix, ns, model_path, label):
    """model_path like 'item/skins/amethyst' inside namespace ns."""
    src = f"assets/{ns}/models/{model_path}.json"
    if src not in zf.namelist():
        print("  missing model", src); return
    m = jload(zf, src)
    base = os.path.basename(model_path)
    new_model = f"item/{prefix}/{base}"
    for k, v in list(m.get("textures", {}).items()):
        if v.startswith("#"): continue
        tns, _, tp = v.rpartition(":")
        tns = tns or "minecraft"
        tfile = f"assets/{tns}/textures/{tp}.png"
        if tfile not in zf.namelist():
            print("  missing texture", tfile); continue
        tbase = os.path.basename(tp)
        files[f"assets/minecraft/textures/item/{prefix}/{tbase}.png"] = zf.read(tfile)
        if tfile + ".mcmeta" in zf.namelist():
            files[f"assets/minecraft/textures/item/{prefix}/{tbase}.png.mcmeta"] = zf.read(tfile + ".mcmeta")
        m["textures"][k] = f"item/{prefix}/{tbase}"
    # Punchy's karambits ship their own hand poses; the generic upright pose flips them.
    if m.get("elements"): (fix_display_keep if prefix == "kv" else fix_display)(m)
    files[f"assets/minecraft/models/{new_model}.json"] = json.dumps(m).encode()
    label = clean(label)
    n = 2
    while label in seen: label = f"{clean(label)} {n}"; n += 1
    seen.add(label)
    cases.append({"when": label, "model": {"type": "minecraft:model", "model": "minecraft:" + new_model}})

def cases_of(zf, name):
    return jload(zf, name)["model"]["cases"]

def model_of(c):
    return c["model"]["model"].split(":")[-1]  # item/xxx

with zipfile.ZipFile(kv_zip) as z:
    for c in cases_of(z, "26-3/assets/minecraft/items/diamond_sword.json"):
        add_model(z, "kv", "minecraft", model_of(c), c["when"])
with zipfile.ZipFile(cc_zip) as z:
    for c in cases_of(z, "assets/minecraft/items/diamond_sword.json"):
        mp = model_of(c)
        if os.path.basename(mp) in SKIP_CC or c["when"] in SKIP_CC: continue
        add_model(z, "cc", "minecraft", mp, c["when"])
with zipfile.ZipFile(cs_zip) as z:
    for c in cases_of(z, "assets/minecraft/items/diamond_sword.json"):
        ns, _, mp = c["model"]["model"].rpartition(":")
        add_model(z, "cs", ns or "minecraft", mp, c["when"])

item = {"model": {"type": "minecraft:select", "property": "minecraft:component", "component": "minecraft:custom_name",
                  "cases": cases, "fallback": {"type": "minecraft:model", "model": "minecraft:item/diamond_sword"}}}
credits = ("Hoshi Knives - merged from community packs, all credit to their authors:\n"
           " - Karambit Vault x Punchy (by Seo)\n - CounterCraft Knife Pack (CS2 Knives Pack)\n - Minecraft CS Knives 1.2.2\n"
           "License terms of these packs were not included in the downloads; remove this pack if an author asks.\n")
with zipfile.ZipFile(out_path, "w", zipfile.ZIP_DEFLATED) as o:
    o.writestr("pack.mcmeta", json.dumps({"pack": {"description": "Hoshi Knives", "pack_format": 64,
               "min_format": [30, 0], "max_format": [999, 0]}}))
    o.writestr("assets/minecraft/items/diamond_sword.json", json.dumps(item, indent=1))
    o.writestr("CREDITS.txt", credits)
    for k in sorted(files): o.writestr(k, files[k])
print(len(cases), "knives,", len(files), "files ->", out_path)
