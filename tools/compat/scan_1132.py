#!/usr/bin/env python3
"""Offline delta scan of Forge 1.13.2 jars against Minecraft 1.14.4 (no Gradle, no game): which net/minecraft classes and SRG ids the jars reference
that 1.14.4's MCPConfig table lacks, and how many classes can be paired through surviving SRG ids. Estimate input of docs/wiki/Legacy-1.13.2-Estimate.md.

usage: scan_1132.py <jar-dir> <mcp_config-1.13.2 zip> <mcp_config-1.14.4 zip>
(zips: https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_config/1.13.2-20190213.203750/ and 1.14.4-20201018.162339/; jars: tools/compat/fetch_probe_mods.py 1.13.2 test-mods-1132)
Only jars with META-INF/mods.toml, Java 8 class files, no fabric.mod.json and >= 3 classes count (Modrinth tags datapacks and multi-version jars as 1.13.2 too)."""
import sys, zipfile, struct, collections, pathlib


def load(zp):
    owner, classes, cur = {}, set(), None
    for l in zipfile.ZipFile(zp).read("config/joined.tsrg").decode().splitlines():
        if not l.startswith("\t"):
            p = l.split(); cur = p[1] if len(p) >= 2 else p[0]; classes.add(cur)
        else:
            for t in l.split()[1:]:
                if t.startswith(("func_", "field_")): owner[t] = cur
    return classes, owner


def cp(data):
    n = struct.unpack(">H", data[8:10])[0]; i = 1; utf = {}; cls = {}; nt = {}; refs = []; pos = 10
    while i < n:
        t = data[pos]
        if t == 1:
            l = struct.unpack(">H", data[pos+1:pos+3])[0]; utf[i] = data[pos+3:pos+3+l].decode("utf8", "replace"); pos += 3 + l
        elif t in (3, 4): pos += 5
        elif t in (5, 6): pos += 9; i += 1
        elif t == 7: cls[i] = struct.unpack(">H", data[pos+1:pos+3])[0]; pos += 3
        elif t in (8, 16, 19, 20): pos += 3
        elif t in (9, 10, 11): refs.append(struct.unpack(">HH", data[pos+1:pos+5])); pos += 5
        elif t == 12: nt[i] = struct.unpack(">HH", data[pos+1:pos+5]); pos += 5
        elif t == 15: pos += 4
        elif t in (17, 18): pos += 5
        else: break
        i += 1
    return utf, cls, nt, refs


def main():
    d, z13, z14 = sys.argv[1:4]
    c13, o13 = load(z13); c14, o14 = load(z14)
    ids13 = collections.defaultdict(set)
    for i, c in o13.items(): ids13[c].add(i)
    pair = {}
    for c in c13 - c14:
        v = collections.Counter(o14[i] for i in ids13.get(c, ()) if i in o14)
        if v: pair[c] = v.most_common(1)[0][0]
    mcls, mem, jars = collections.defaultdict(set), collections.defaultdict(set), []
    for f in sorted(pathlib.Path(d).glob("*.jar")):
        try: z = zipfile.ZipFile(f)
        except Exception: continue
        names = z.namelist(); cl = [n for n in names if n.endswith(".class")]
        if "META-INF/mods.toml" not in names or "fabric.mod.json" in names or len(cl) < 3: continue
        if max(struct.unpack(">H", z.read(n)[6:8])[0] for n in cl[:50]) > 52: continue
        jars.append(f.name)
        for n in cl:
            try: utf, cls, nt, refs = cp(z.read(n))
            except Exception: continue
            for ci in cls.values():
                nm = utf.get(ci, "")
                if nm.startswith("net/minecraft/"): mcls[nm.split("$")[0] if False else nm].add(f.name)
            for c, nti in refs:
                if not utf.get(cls.get(c, 0), "").startswith("net/minecraft/"): continue
                nm = utf.get(nt[nti][0], "") if nti in nt else ""
                if nm.startswith(("func_", "field_")): mem[nm].add(f.name)
    miss = [c for c in mcls if c not in c14]; gone = [m for m in mem if m not in o14 and m not in {i for i in o14}]
    unp = [c for c in miss if c not in pair]
    hit = lambda cs, m: set().union(*[m[c] for c in cs]) if cs else set()
    print(f"jars {len(jars)}; classes 1.13.2/1.14.4 {len(c13)}/{len(c14)}; ids kept {len(set(o13) & set(o14))} of {len(o13)}")
    print(f"referenced MC classes {len(mcls)}, missing in 1.14.4 {len(miss)} ({len(hit(miss, mcls))} jars), paired through ids {len(miss) - len(unp)}, unpaired {len(unp)}")
    print(f"referenced SRG ids {len(mem)}, absent in 1.14.4 {len(gone)} ({len(hit(gone, mem))} jars)")
    print("jars blocked by unpaired classes or removed ids:", len(hit(unp, mcls) | hit(gone, mem)))
    for c in sorted(unp, key=lambda c: -len(mcls[c]))[:25]: print(len(mcls[c]), c)
    for m in sorted(gone, key=lambda m: -len(mem[m]))[:25]: print(len(mem[m]), m)


main()
