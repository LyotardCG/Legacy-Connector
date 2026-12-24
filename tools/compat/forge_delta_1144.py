#!/usr/bin/env python3
"""Offline Forge API delta 1.14.4 (Forge 28) against 1.15.2 (Forge 31) and what a jar directory references of it (no Gradle, no game).

usage: forge_delta_1144.py <forge-28-universal.jar> <forge-31-universal.jar> <jar-dir> [--top 40]

Reads class files only. A reference to a net/minecraftforge or net/minecraftforge-adjacent (cpw) class counts as missing when the 1.15.2 universal lacks the class, as
changed when the class exists but neither it nor a superclass/interface inside the jar declares the member with that name and descriptor. Members Forge patches into
Minecraft classes (IForge* interfaces) are in the universal jar since 1.13, so they are covered.
"""
import collections, pathlib, struct, sys, zipfile

sys.path.insert(0, str(pathlib.Path(__file__).parent))
from delta_1144 import pool  # noqa: E402

sys.stdout.reconfigure(encoding="utf-8", errors="replace")
PREFIX = ("net/minecraftforge/", "cpw/mods/")


def load(jar):
    """class -> (super, interfaces, {(name, desc)})"""
    out = {}
    with zipfile.ZipFile(jar) as z:
        for n in z.namelist():
            if not n.endswith(".class") or not n.startswith(PREFIX):
                continue
            data = z.read(n)
            cp, p = pool(data)
            u = lambda i: cp[i][1]
            cname = lambda i: u(cp[i][1])
            this, sup, nif = struct.unpack(">HHH", data[p + 2:p + 8])
            ifs = [cname(struct.unpack(">H", data[p + 8 + 2 * i:p + 10 + 2 * i])[0]) for i in range(nif)]
            q = p + 8 + 2 * nif
            members = set()
            for kind in (0, 1):
                cnt = struct.unpack(">H", data[q:q + 2])[0]
                q += 2
                for _ in range(cnt):
                    nme, dsc, na = struct.unpack(">HHH", data[q + 2:q + 8])
                    q += 8
                    members.add((u(nme), u(dsc)))
                    for _ in range(na):
                        ln = struct.unpack(">I", data[q + 2:q + 6])[0]
                        q += 6 + ln
            out[cname(this)] = (cname(sup) if sup else None, ifs, members)
    return out


def has(api, cls, name, desc, seen=None):
    seen = seen if seen is not None else set()
    if cls in seen:
        return True
    seen.add(cls)
    if cls not in api:
        return None   # outside the jar: unknown
    sup, ifs, members = api[cls]
    if (name, desc) in members:
        return True
    unknown = False
    for s in ([sup] if sup else []) + ifs:
        r = has(api, s, name, desc, seen)
        if r:
            return True
        if r is None:
            unknown = True
    return None if unknown else False


def main():
    a, b, jars = load(sys.argv[1]), load(sys.argv[2]), pathlib.Path(sys.argv[3])
    top = int(sys.argv[sys.argv.index("--top") + 1]) if "--top" in sys.argv else 40
    gone = [c for c in a if c not in b]
    print(f"Forge 28: {len(a)} api classes, Forge 31: {len(b)}; gone in 31: {len(gone)}, new: {len([c for c in b if c not in a])}")
    pk = collections.Counter("/".join(c.split("/")[:4]) for c in gone)
    print("gone by package:", dict(pk.most_common(10)))
    hits = collections.defaultdict(set)
    n = 0
    for jp in sorted(jars.glob("*.jar")):
        n += 1
        try:
            z = zipfile.ZipFile(jp)
        except Exception:
            continue
        for info in z.infolist():
            if not info.filename.endswith(".class"):
                continue
            try:
                r = pool(z.read(info))
            except Exception:
                continue
            if not r:
                continue
            cp = r[0]
            u = lambda i: cp[i][1]
            for e in cp:
                if not e:
                    continue
                if e[0] == "c":
                    c = u(e[1])
                    if c.startswith(PREFIX) and c in a and c not in b:
                        hits[("class-gone", c)].add(jp.name)
                elif e[0] in "FMI":
                    c = u(cp[e[1]][1])
                    if c.startswith(PREFIX) and c in a and c in b:
                        nt = cp[e[2]]
                        name, desc = u(nt[1]), u(nt[2])
                        if has(a, c, name, desc) and has(b, c, name, desc) is False:
                            hits[("member-changed", f"{c}.{name}{desc}")].add(jp.name)
    agg = collections.defaultdict(set)
    per = collections.defaultdict(collections.Counter)
    for (k, s), js in hits.items():
        agg[k] |= js
        per[k][s] = len(js)
    print(f"{n} jars scanned")
    for k in sorted(agg):
        print(f"\n== {k}: {len(per[k])} distinct symbols, {len(agg[k])} jars")
        for s, c in per[k].most_common(top):
            print(f"{c:4d}  {s}")
    allj = set().union(*agg.values()) if agg else set()
    print(f"\njars with any Forge API difference: {len(allj)}")


if __name__ == "__main__":
    main()
