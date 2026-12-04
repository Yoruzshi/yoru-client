"""Builds Yoru-Client-<ver>.mrpack: Yoru jar in overrides + latest 26.3 Fabric builds of the listed Modrinth mods
(with their required dependencies) + PvP resource packs.

  python3 make_mrpack.py            -> writes the .mrpack (needs build/libs jar)
  python3 make_mrpack.py --fetch D  -> downloads the same mods to D/mods and packs to D/resourcepacks (for CI tests)
"""
import hashlib, json, os, sys, urllib.request, zipfile, glob, urllib.parse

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

if len(sys.argv) > 2 and sys.argv[1] == "--fetch":
    for f in files:
        out = os.path.join(sys.argv[2], f["path"])
        os.makedirs(os.path.dirname(out), exist_ok=True)
        data = get(f["downloads"][0])
        assert hashlib.sha1(data).hexdigest() == f["hashes"]["sha1"], f["path"]
        with open(out, "wb") as fh: fh.write(data)
        print("fetched", f["path"])
    sys.exit(0)

loader = os.environ.get("LOADER", "0.20.1")
version = os.environ.get("VERSION", "dev")
index = {
    "formatVersion": 1, "game": "minecraft", "versionId": version,
    "name": "Yoru Client", "summary": "Yoru Client for Minecraft 26.3",
    "files": files, "dependencies": {"minecraft": MC, "fabric-loader": loader},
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
    # vendor resourcepacks (PvP packs the user supplied directly): ship as-is, already .zip packs
    for v in glob.glob("vendor/resourcepacks/*.zip"):
        z.write(v, f"overrides/resourcepacks/{os.path.basename(v)}", zipfile.ZIP_STORED)
        print(f"+ vendor resourcepack {os.path.basename(v)}")
print("built", out)
