"""Builds Yoru-Client-<ver>.mrpack: Yoru jar in overrides + latest 26.3 Fabric builds of the listed Modrinth mods."""
import hashlib, json, os, sys, urllib.request, zipfile, glob, urllib.parse

MC = "26.3"
# Modrinth slugs. Missing ones are skipped (logged), so the pack still builds.
MODS = ["fabric-api", "sodium", "lithium", "ferrite-core", "entityculling", "immediatelyfast", "modmenu", "figura", "3dskinlayers"]
UA = {"User-Agent": "Yoruzshi/yoru-client (github actions)"}

def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
        return r.read()

files, missing = [], []
for slug in MODS:
    q = urllib.parse.urlencode({"loaders": '["fabric"]', "game_versions": f'["{MC}"]'})
    try:
        versions = json.loads(get(f"https://api.modrinth.com/v2/project/{slug}/version?{q}"))
    except Exception as e:
        missing.append(f"{slug} ({e})"); continue
    if not versions:
        missing.append(f"{slug} (no {MC} build)"); continue
    v = versions[0]
    f = next((x for x in v["files"] if x.get("primary")), v["files"][0])
    files.append({
        "path": f"mods/{f['filename']}",
        "hashes": {"sha1": f["hashes"]["sha1"], "sha512": f["hashes"]["sha512"]},
        "env": {"client": "required", "server": "unsupported"},
        "downloads": [f["url"]],
        "fileSize": f["size"],
    })
    print(f"+ {slug} {v['version_number']}")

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
print("built", out)
if missing:
    print("missing:", ", ".join(missing))
    with open("missing.txt", "w") as fh: fh.write("\n".join(missing))
