"""Fetch Mojang's dedicated server jar and its official server mappings for the modern-oracle versions.

usage: python -I tools/dev/oracle/fetch_modern.py [version ...]   (default: 1.16.5 1.18.2 1.19.2 1.20.1 1.21.1)

Writes build/devtools/mojang/<version>/: server.jar (the game itself; from 1.18 the bundler's inner jar), libraries/ (the bundler's
libraries; 1.16.5 shades them into server.jar) and server.txt (Mojang's official mappings). Every download is checked against the
SHA-1 in Mojang's version manifest. The files are Mojang's: they stay in build/devtools, are never committed and never shipped.
"""
import hashlib
import io
import json
import os
import sys
import urllib.request
import zipfile

MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
DEFAULT = ["1.16.5", "1.18.2", "1.19.2", "1.20.1", "1.21.1"]
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))


def get(url, sha1=None):
    with urllib.request.urlopen(url, timeout=120) as r:
        data = r.read()
    if sha1 and hashlib.sha1(data).hexdigest() != sha1:
        raise SystemExit(f"SHA-1 mismatch for {url}")
    return data


def fetch(version, manifest):
    entry = next((v for v in manifest["versions"] if v["id"] == version), None)
    if entry is None:
        raise SystemExit(f"unknown version {version}")
    meta = json.loads(get(entry["url"], entry.get("sha1")))
    out = os.path.join(ROOT, "build", "devtools", "mojang", version)
    os.makedirs(out, exist_ok=True)
    done = os.path.join(out, ".complete")
    if os.path.exists(done):
        print(f"{version}: already fetched")
        return
    server = meta["downloads"]["server"]
    mappings = meta["downloads"]["server_mappings"]
    jar = get(server["url"], server["sha1"])
    with open(os.path.join(out, "server.txt"), "wb") as f:
        f.write(get(mappings["url"], mappings["sha1"]))
    z = zipfile.ZipFile(io.BytesIO(jar))
    names = z.namelist()
    inner = [n for n in names if n.startswith("META-INF/versions/") and n.endswith(".jar")]
    libs = 0
    if inner:  # 1.18+: bundler jar, the game and its libraries inside
        with open(os.path.join(out, "server.jar"), "wb") as f:
            f.write(z.read(inner[0]))
        for n in names:
            if n.startswith("META-INF/libraries/") and n.endswith(".jar"):
                dest = os.path.join(out, "libraries", os.path.basename(n))
                os.makedirs(os.path.dirname(dest), exist_ok=True)
                with open(dest, "wb") as f:
                    f.write(z.read(n))
                libs += 1
    else:  # 1.16.5: one jar with the libraries shaded in
        with open(os.path.join(out, "server.jar"), "wb") as f:
            f.write(jar)
    open(done, "w").close()
    print(f"{version}: server.jar, server.txt, {libs} libraries -> {out}")


def main():
    versions = sys.argv[1:] or DEFAULT
    manifest = json.loads(get(MANIFEST))
    for v in versions:
        fetch(v, manifest)


if __name__ == "__main__":
    main()
