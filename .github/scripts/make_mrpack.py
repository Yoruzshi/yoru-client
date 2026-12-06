"""Builds Yoru-Client-<ver>.mrpack: Yoru jar in overrides + latest 26.3 Fabric builds of the listed Modrinth mods
(with their required dependencies) + PvP resource packs.

  python3 make_mrpack.py            -> writes the .mrpack (needs build/libs jar)
  python3 make_mrpack.py --fetch D  -> downloads the same mods to D/mods and packs to D/resourcepacks (for CI tests)
"""
import hashlib, io, json, os, sys, urllib.request, zipfile, glob, urllib.parse

MC = "26.3"
# Modrinth slugs. Core dependencies must resolve; optional extras may be skipped with a warning.
REQUIRED_MODS = {"hotbar-keybinds", "not-enough-animations", "fabric-api"}
MODS = ["hotbar-keybinds", "not-enough-animations", "fabric-api", "sodium", "lithium", "ferrite-core", "entityculling", "immediatelyfast", "moreculling",
        "dynamic-fps", "badoptimizations", "scalablelux", "fastquit", "fast-ip-ping", "modmenu", "figura",
        "bactromod", "clear-waterlavapowdersnow"]
# Resource packs: newest version for MC if there is one, else the newest version at all (item textures rarely break).
PACKS = ["blades-of-majestica", "spunky-pvp-texture-pack", "short-pvp-swords", "fresh-weapons-and-tools",
         "low-on-fire", "low-shield-pack", "clean-deepslate"]
UA = {"User-Agent": "Yoruzshi/yoru-client (github actions)"}
API = "https://api.modrinth.com/v2"

def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
        return r.read()

def sanitize_pack_bytes(data, label):
    """Validate a resource-pack archive and normalize legacy/modern format metadata."""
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
                    fmt = pack.get("pack_format")
                    supported = pack.get("supported_formats")
                    low = high = None
                    if isinstance(supported, list) and supported:
                        low, high = supported[0], supported[-1]
                    elif isinstance(supported, dict):
                        low, high = supported.get("min_inclusive"), supported.get("max_inclusive")
                    elif isinstance(supported, (int, float)) and not isinstance(supported, bool):
                        low = high = supported
                    changed = False
                    if isinstance(fmt, (int, float)) and not isinstance(fmt, bool) and fmt <= 64:
                        # Formats 1..64 require the supported_formats range.
                        try:
                            low = min(int(fmt), int(low)) if low is not None else int(fmt)
                        except (TypeError, ValueError):
                            low = int(fmt)
                        desired = [max(15, low), 64]
                        if pack.get("supported_formats") != desired:
                            pack["supported_formats"] = desired
                            changed = True
                        if "min_format" in pack:
                            pack.pop("min_format", None)
                            changed = True
                        if "max_format" in pack:
                            pack.pop("max_format", None)
                            changed = True
                    else:
                        # Modern formats (65+) use min_format/max_format instead.
                        if "supported_formats" in pack:
                            pack.pop("supported_formats", None)
                            changed = True
                        if "min_format" not in pack:
                            pack["min_format"] = low if low is not None else fmt
                            changed = True
                        if "max_format" not in pack:
                            pack["max_format"] = high if high is not None else fmt
                            changed = True
                    if changed:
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
    "name": "Yoru Client", "summary": "Yoru Client for Minecraft 26.3",
    "files": [f for f in files if not f["path"].startswith("resourcepacks/")],
    "dependencies": {"minecraft": MC, "fabric-loader": loader},
}
jar = [p for p in glob.glob("build/libs/yoru-client-*.jar") if not p.endswith("-sources.jar")][0]
out = f"Yoru-Client-{version}.mrpack"
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    z.writestr("modrinth.index.json", json.dumps(index, indent=2))
    z.write(jar, f"overrides/mods/{os.path.basename(jar)}")
    # vendor mods: not on Modrinth, so they ship as overrides instead of index entries
    for v in glob.glob("vendor/mods/*.jar"):
        z.write(v, f"overrides/mods/{os.path.basename(v)}")
        print(f"+ vendor mod {os.path.basename(v)}")
    # Modrinth resourcepacks are vendored after validation/metadata repair so broken archives never enter the instance.
    for f in pack_entries:
        data = get(f["downloads"][0])
        assert hashlib.sha1(data).hexdigest() == f["hashes"]["sha1"], f["path"]
        cleaned = sanitize_pack_bytes(data, f["path"])
        if cleaned is not None:
            z.writestr(f"overrides/{f['path']}", cleaned, zipfile.ZIP_DEFLATED)
    # User-supplied resourcepacks are also validated; malformed ZIPs are skipped rather than breaking pack discovery.
    for v in glob.glob("vendor/resourcepacks/*.zip"):
        with open(v, "rb") as fh:
            cleaned = sanitize_pack_bytes(fh.read(), os.path.basename(v))
        if cleaned is not None:
            z.writestr(f"overrides/resourcepacks/{os.path.basename(v)}", cleaned, zipfile.ZIP_DEFLATED)
        print(f"+ vendor resourcepack {os.path.basename(v)}")
print("built", out)
