#!/usr/bin/env python3
"""Counts, per jar, which Forge 47 API (net/minecraftforge/**, cpw/mods/**) a set of 1.20.1 mod jars references.

usage: scan_forge_use_1201.py <out.tsv> <jar-or-dir> [...]

Output rows: kind TAB owner TAB member TAB descriptor TAB jars TAB sample-jar
kind is c (class referenced, incl. annotations by descriptor) or m (member reference on a Forge class). Jars counted once per symbol.
Pure Python class file reader; jar contents are not executed. Used by docs/agent-notes/worker-g7-1201-2026-12-12.md (area audit).
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import collections, pathlib, struct, sys, zipfile, re

def parse(data):
    p = 8
    n = struct.unpack(">H", data[p:p+2])[0]; p += 2
    cp = [None]*n
    i = 1
    while i < n:
        t = data[p]; p += 1
        if t == 1:
            l = struct.unpack(">H", data[p:p+2])[0]; p += 2
            cp[i] = ("u", data[p:p+l].decode("utf-8", "replace")); p += l
        elif t in (3, 4): p += 4
        elif t in (5, 6): p += 8; i += 1
        elif t in (7, 8, 16, 19, 20): cp[i] = ("r", t, struct.unpack(">H", data[p:p+2])[0]); p += 2
        elif t in (9, 10, 11): cp[i] = ("m", struct.unpack(">HH", data[p:p+4])); p += 4
        elif t == 12: cp[i] = ("nt", struct.unpack(">HH", data[p:p+4])); p += 4
        elif t in (17, 18): p += 4
        elif t == 15: p += 3
        else: raise ValueError(t)
        i += 1
    def u(ix):
        e = cp[ix]
        return e[1] if e and e[0] == "u" else None
    out = set()
    for e in cp:
        if not e: continue
        if e[0] == "r" and e[1] == 7:
            out.add(("c", u(e[2]), "", ""))
        elif e[0] == "m":
            c = cp[e[1][0]]; nt = cp[e[1][1]]
            owner = u(c[2]); nm = u(cp[nt[1][0]][2] if False else nt[1][0]); ds = u(nt[1][1])
            out.add(("m", owner, nm, ds))
        elif e[0] == "u":
            for m in re.finditer(r"L((?:net/minecraftforge|cpw/mods)/[A-Za-z0-9_/$]+);", e[1]):
                out.add(("c", m.group(1), "", ""))
    return out

def main():
    out = sys.argv[1]
    jars = []
    for a in sys.argv[2:]:
        p = pathlib.Path(a)
        jars += sorted(p.rglob("*.jar")) if p.is_dir() else [p]
    cnt = collections.Counter(); sample = {}
    for j in jars:
        seen = set()
        try:
            z = zipfile.ZipFile(j)
        except Exception:
            continue
        names = z.namelist()
        if "META-INF/mods.toml" not in names:
            continue
        for nme in names:
            if nme.endswith(".class"):
                try: seen |= parse(z.read(nme))
                except Exception: pass
        for k in seen:
            if k[1] and (k[1].startswith("net/minecraftforge/") or k[1].startswith("cpw/mods/")):
                cnt[k] += 1; sample.setdefault(k, j.name)
    with open(out, "w", encoding="utf-8") as f:
        for k, v in cnt.most_common():
            f.write("\t".join([k[0], k[1], k[2], k[3], str(v), sample[k]]) + "\n")
    print(len(jars), "jars,", len(cnt), "symbols")
main()
