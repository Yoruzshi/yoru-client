#!/usr/bin/env python3
"""Merges community knife packs into one resource pack (vendor/resourcepacks/Hoshi_Knives.zip).

usage: make_knives.py OUT.zip KARAMBIT.zip COUNTERCRAFT.zip CSKNIVES.zip
Each pack keeps its models under its own folder (kv/, cc/, cs/) in the minecraft namespace; one diamond_sword.json
selects them by custom name, the way PvP Packs already discovers 3D swords. Pack authors are listed in CREDITS.txt.
"""
import json, re, sys, zipfile, os

def jload(zf, name):
    t = zf.read(name).decode("utf-8-sig")
    return json.loads(re.sub(r",(\s*[}\]])", r"\1", t))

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
