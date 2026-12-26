"""Builds Hoshi-Client-<ver>.mrpack: Yoru jar in overrides + latest 26.4 Fabric builds of the listed Modrinth mods
(with their required dependencies) + PvP resource packs.

  python3 make_mrpack.py            -> writes the .mrpack (needs build/libs jar)
  python3 make_mrpack.py --fetch D  -> downloads the same mods to D/mods and packs to D/resourcepacks (for CI tests)
"""
import re, hashlib, io, json, os, sys, urllib.request, zipfile, glob, urllib.parse

MC = "26.4"
# Modrinth slugs. Core dependencies must resolve; optional extras may be skipped with a warning.
REQUIRED_MODS = {"fabric-api"}
# Final mod list: performance mods plus what Yoru itself uses (Freecam/Mod Menu/Nuit). The rest is vendor/mods (jars) or left for players to add themselves.
MODS = ["fabric-api", "sodium", "lithium", "ferrite-core", "entityculling", "immediatelyfast", "dynamic-fps", "badoptimizations", "scalablelux",
        "modmenu", "sodium-extra", "debugify", "ksyxis", "particle-core", "ixeris",
        # lets OptiFine-format sky resourcepacks (custom skyboxes like starfields) render on Fabric (FabricSkyBoxes was renamed "Nuit")
        "nuit", "nuit-interop",
        # re-added at the user's request (their final list): chunk gen/loading, extra culling, async particles, cloth-config library
        "c2me-fabric", "moreculling", "cloth-config",
        # from the user's own 240 fps list: cached Enum.values() (less garbage) and HUD updates spread over several frames
        "jasione", "gnetum",
        # referenced by Modrinth project id (the fetch endpoint takes either)
        "TjSm1wrD",  # modernfix
        "AtOSAunf",  # obe
        "PD2xMNLQ",  # optimizedcushions
        "ayPU0OHc"]  # structure_layout_optimizer
# Resource packs: newest version for MC if there is one, else the newest version at all (item textures rarely break).
PACKS = ["blades-of-majestica", "spunky-pvp-texture-pack", "short-pvp-swords", "fresh-weapons-and-tools",
         "low-on-fire", "low-shield-pack", "clean-deepslate"]
UA = {"User-Agent": "Yoruzshi/yoru-client (github actions)"}
API = "https://api.modrinth.com/v2"

def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
        return r.read()

def sanitize_pack_bytes(data, label):
    """Validate a resource-pack archive and repair 1.21+ pack format ranges."""
    try:
        with zipfile.ZipFile(io.BytesIO(data)) as src:
            bad = src.testzip()
            if bad:
                raise zipfile.BadZipFile(f"CRC failure in {bad}")
            entries = [(info.filename, src.read(info)) for info in src.infolist() if not info.is_dir()]
        if not any(name == "pack.mcmeta" for name, _ in entries):
            raise zipfile.BadZipFile("missing root pack.mcmeta")
        repaired = []
        for name, content in entries:
            if name == "pack.mcmeta":
                meta = json.loads(content.decode("utf-8-sig"))
                pack = meta.get("pack")
                if isinstance(pack, dict):
                    # the shape 26.4 accepts without flagging the pack red (same as Elfaria): pack_format 64 + a wide supported range, no min/max_format
                    pack["pack_format"] = 64
                    pack["supported_formats"] = {"min_inclusive": 30, "max_inclusive": 999}
                    pack["min_format"] = [30, 0]  # 26.x logs a stack trace per pack and reload when a range above 64 has no min/max_format
                    pack["max_format"] = [999, 0]
                # overlays whose folder is missing in the zip (e.g. min_format 84 only) would flag the pack as too new
                    names = {n for n, _ in entries}
                    ov = meta.get("overlays", {}).get("entries", [])
                    ov = [o for o in ov if any(n.startswith(o.get("directory", "\0") + "/") for n in names)]
                    if ov: meta["overlays"]["entries"] = ov
                    else: meta.pop("overlays", None)
                    content = json.dumps(meta, ensure_ascii=False).encode("utf-8")
            repaired.append((name, content))
        out = io.BytesIO()
        with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as dst:
            for name, content in repaired:
                dst.writestr(name, content)
        return out.getvalue()
    except Exception as e:
        print(f"! skipping invalid resource pack {label}: {e}")
        return None


def sanitize_dir(root):
    folder = os.path.join(root, "resourcepacks")
    if not os.path.isdir(folder):
        return
    for name in os.listdir(folder):
        path = os.path.join(folder, name)
        if not os.path.isfile(path) or not name.lower().endswith(".zip"):
            continue
        with open(path, "rb") as fh:
            cleaned = sanitize_pack_bytes(fh.read(), name)
        if cleaned is None:
            os.remove(path)
        else:
            with open(path, "wb") as fh:
                fh.write(cleaned)



def versions(project, loader=True, mc=True):
    q = {}
    if loader: q["loaders"] = '["fabric"]'
    if mc: q["game_versions"] = f'["{MC}"]'
    return json.loads(get(f"{API}/project/{urllib.parse.quote(project)}/version?{urllib.parse.urlencode(q)}"))

def too_new(v):
    """Some authors tag a build for MC 26.4 but its jar needs 26.4.1+ (Fabric then refuses to boot: 'incompatible mods'); skip those."""
    m = re.search(r"(?<![\d.])26\.(\d+)(?:\.(\d+))?", v.get("version_number", "") + " " + " ".join(f["filename"] for f in v["files"]))
    return bool(m) and (int(m.group(1)), int(m.group(2) or 0)) > (4, 0)

def entry(v, folder):
    f = next((x for x in v["files"] if x.get("primary")), v["files"][0])
    return {
        "path": f"{folder}/{f['filename']}",
        "hashes": {"sha1": f["hashes"]["sha1"], "sha512": f["hashes"]["sha512"]},
        "env": {"client": "required", "server": "unsupported"},
        "downloads": [f["url"]],
        "fileSize": f["size"],
    }

files, missing, seen = [], [], set()
resolved_mods = set()
queue = list(MODS)
while queue:
    slug = queue.pop(0)
    try:
        vs = versions(slug)
    except Exception as e:
        missing.append(f"{slug} ({e})"); continue
    vs = [x for x in vs if not too_new(x)]
    if not vs:
        missing.append(f"{slug} (no {MC} build)"); continue
    v = vs[0]
    if v["project_id"] in seen: continue
    seen.add(v["project_id"])
    files.append(entry(v, "mods"))
    if slug in MODS: resolved_mods.add(slug)
    print(f"+ mod {slug} {v['version_number']}")
    for d in v.get("dependencies", []):
        if d.get("dependency_type") == "required" and d.get("project_id") and d["project_id"] not in seen:
            queue.append(d["project_id"])

for slug in PACKS:
    try:
        vs = versions(slug, loader=False) or versions(slug, loader=False, mc=False)
    except Exception as e:
        missing.append(f"{slug} ({e})"); continue
    if not vs:
        missing.append(f"{slug} (no version)"); continue
    files.append(entry(vs[0], "resourcepacks"))
    print(f"+ pack {slug} {vs[0]['version_number']}")

if missing:
    print("missing:", ", ".join(missing))
    with open("missing.txt", "w") as fh: fh.write("\n".join(missing))

unresolved_required = REQUIRED_MODS - resolved_mods
if unresolved_required:
    raise SystemExit("Refusing to publish an incomplete pack; required mods unavailable for Minecraft " + MC + ": " + ", ".join(sorted(unresolved_required)))

if len(sys.argv) > 2 and sys.argv[1] == "--sanitize":
    sanitize_dir(sys.argv[2])
    sys.exit(0)

if len(sys.argv) > 2 and sys.argv[1] == "--fetch":
    for f in files:
        out = os.path.join(sys.argv[2], f["path"])
        os.makedirs(os.path.dirname(out), exist_ok=True)
        data = get(f["downloads"][0])
        assert hashlib.sha1(data).hexdigest() == f["hashes"]["sha1"], f["path"]
        if f["path"].startswith("resourcepacks/"):
            data = sanitize_pack_bytes(data, f["path"])
            if data is None:
                continue
        with open(out, "wb") as fh: fh.write(data)
        print("fetched", f["path"])
    sys.exit(0)

loader = os.environ.get("LOADER", "0.20.1")
version = os.environ.get("VERSION", "dev")
pack_entries = [f for f in files if f["path"].startswith("resourcepacks/")]
index = {
    "formatVersion": 1, "game": "minecraft", "versionId": version,
    "name": "Hoshi Client", "summary": "Hoshi Client for Minecraft 26.4",
    "files": [f for f in files if not f["path"].startswith("resourcepacks/")],
    "dependencies": {"minecraft": MC, "fabric-loader": loader},
}
jar = [p for p in glob.glob("build/libs/yoru-client-*.jar") if not p.endswith("-sources.jar")][0]
out = f"Hoshi-Client-{version}.mrpack"
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("modrinth.index.json", json.dumps(index, indent=2))
    z.write(jar, f"overrides/mods/{os.path.basename(jar)}")
    # vendor mods: not on Modrinth, so they ship as overrides instead of index entries
    for v in glob.glob("vendor/mods/*.jar"):
        z.write(v, f"overrides/mods/{os.path.basename(v)}")
        print(f"+ vendor mod {os.path.basename(v)}")
    bundled = []  # the client's own packs: PvP Packs / Sky Packs list only these, never a pack the user dropped in resourcepacks
    # Modrinth resourcepacks are vendored after validation/metadata repair so broken archives never enter the instance.
    for f in pack_entries:
        data = get(f["downloads"][0])
        assert hashlib.sha1(data).hexdigest() == f["hashes"]["sha1"], f["path"]
        cleaned = sanitize_pack_bytes(data, f["path"])
        if cleaned is not None:
            z.writestr(f"overrides/{f['path']}", cleaned, zipfile.ZIP_DEFLATED)
            bundled.append(os.path.basename(f["path"]))
    # User-supplied resourcepacks are also validated; malformed ZIPs are skipped rather than breaking pack discovery.
    for v in glob.glob("vendor/resourcepacks/*.zip"):
        with open(v, "rb") as fh:
            cleaned = sanitize_pack_bytes(fh.read(), os.path.basename(v))
        if cleaned is not None:
            z.writestr(f"overrides/resourcepacks/{os.path.basename(v)}", cleaned, zipfile.ZIP_DEFLATED)
            bundled.append(os.path.basename(v))
        print(f"+ vendor resourcepack {os.path.basename(v)}")
    z.writestr("overrides/config/yoru/bundled_packs.txt", "\n".join(sorted(bundled)))
    # Iris shader packs: zips as-is, no Modrinth version resolution (shaders aren't per-MC-version Fabric mods).
    for v in glob.glob("vendor/shaderpacks/*.zip"):
        z.write(v, f"overrides/shaderpacks/{os.path.basename(v)}")
        print(f"+ vendor shaderpack {os.path.basename(v)}")
print("built", out)
