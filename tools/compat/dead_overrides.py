#!/usr/bin/env python3
"""Overrides that nothing calls any more: methods a legacy jar's classes override (declared under a func_ or m_ id below a Minecraft class) whose method 1.21.1 no longer has, and
which no bridge or rename row of the version's forward tables carries on. Such a method links and loads, and is silently ignored (1.14's Block.isSolid, say).

usage: dead_overrides.py <version> <jar dir> [--top 80]     (offline, no Gradle run; needs loader/build from `:loader:genSrgMojang<version>`)

A loader pass written in Java (BlockOverrides1152Pass, ...) or a stand-in super class may still handle a listed method: read before adding a row.
"""
import argparse, collections, io, pathlib, re, struct, sys, zipfile

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1] / "dev"))
import audit_stage_rows as audit  # noqa: E402


def parse(b):
    """(name, super, interfaces, [(access, name, desc)]) of a class file."""
    count, p, i = struct.unpack(">H", b[8:10])[0], 10, 1
    pool = [None] * count
    while i < count:
        t = b[p]
        if t == 1:
            n = struct.unpack(">H", b[p + 1:p + 3])[0]
            pool[i] = b[p + 3:p + 3 + n].decode("utf-8", "replace")
            p += 3 + n
        elif t in (5, 6):
            p += 9
            i += 1
        elif t in (7, 8, 16, 19, 20):
            pool[i] = struct.unpack(">H", b[p + 1:p + 3])[0]
            p += 3
        elif t == 15:
            p += 4
        else:
            p += 5
        i += 1

    def u2():
        nonlocal p
        p += 2
        return struct.unpack(">H", b[p - 2:p])[0]

    u2()
    name, sup = pool[pool[u2()]], u2()
    interfaces = [pool[pool[u2()]] for _ in range(u2())]
    found = []
    for kind in range(2):
        for _ in range(u2()):
            access, n, d = u2(), pool[u2()], pool[u2()]
            for _ in range(u2()):
                u2()
                p += 4 + struct.unpack(">I", b[p:p + 4])[0]
            if kind:
                found.append((access, n, d))
    return name, pool[pool[sup]] if sup else None, interfaces, found


def carried(key, chain, up):
    """Whether a row makes 1.21.1 call the override. A mc-members.tsv row does not: it renames calls, the mod's own method keeps its name."""
    owners = audit.ancestry(key[0], up)
    return any(r[0] in owners and r[1:3] == list(key[1:3]) for s in chain
               for t, width in (("mc-bridges.tsv", 8), ("lib-bridges.tsv", 8), ("mc-overrides.tsv", 4)) for r in audit.rows_cached(s, t) if len(r) >= width)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("version")
    ap.add_argument("jars")
    ap.add_argument("--top", type=int, default=80)
    a = ap.parse_args()
    v = a.version
    if v not in audit.STAGES:
        audit.STAGES.insert(0, v)
    renames, names = audit.class_renames(v), audit.chain_names(v)
    mojang = {}
    for line in (audit.MAPPINGS / f"{v}-client.txt").read_text(encoding="utf-8").splitlines():
        if line and line[0] not in " #":
            left, right = line.split(" -> ")
            mojang[right.rstrip(":").replace(".", "/")] = left.replace(".", "/")
    final = {}   # MCP class -> final name
    for line in (audit.ROOT / f"loader/build/tmp/mcpconfig{v.replace('.', '')}/joined.tsrg").read_text(encoding="utf-8").splitlines():
        if not line.startswith("\t"):
            f = line.split()
            m = mojang.get(f[0], f[1])
            final[f[1]] = renames.get(m, m)
            final[m] = renames.get(m, m)   # Forge has Mojang's class names at run time since 1.17
    now, up = audit.host(), audit.supers()
    chain = audit.STAGES[audit.STAGES.index(v):]
    dead = collections.defaultdict(set)
    verdicts = {}

    def alive(key):
        if key not in verdicts:
            seeded = key[:2] + (key[2].replace("Ljava/util/Random;", "Lnet/minecraft/util/RandomSource;"),)   # Random1182Pass
            verdicts[key] = audit.inherits(key, now, up) or audit.inherits(seeded, now, up) or carried(key, chain, up) or carried(seeded, chain, up)
        return verdicts[key]

    for jar in sorted(pathlib.Path(a.jars).glob("*.jar")):
        classes = {}
        try:
            with zipfile.ZipFile(jar) as z:
                for n in z.namelist():
                    if n.endswith(".class") and not n.startswith("META-INF/"):
                        try:
                            c = parse(z.read(n))
                            classes[c[0]] = c
                        except (IndexError, struct.error, TypeError):
                            pass
        except (zipfile.BadZipFile, OSError):
            continue
        for name, sup, interfaces, methods in classes.values():
            roots, todo, seen, unknown = set(), [sup] + interfaces, set(), False
            while todo:
                c = todo.pop()
                if c is None or c in seen:
                    continue
                seen.add(c)
                if c in final:
                    roots.add(final[c])
                elif c in classes:
                    todo += [classes[c][1]] + classes[c][2]
                elif not c.startswith("java/"):
                    unknown = True   # a Forge class or another mod's: the method may override one of its own super classes
            roots = {r for r in roots if r.startswith(("net/minecraft/", "com/mojang/"))}
            if not roots or unknown:
                continue
            for access, m, d in methods:
                if not re.match(r"func_\d+_|m_\d+_$", m) or access & 0x100A:   # private, static, a compiler's bridge
                    continue
                d = re.sub(r"L([^;]+);", lambda x: "L" + final.get(x[1], x[1]) + ";", d)
                if not any(alive((r, names.get(m, m), d)) for r in roots):
                    dead[(min(roots, key=len), names.get(m, m), d, m)].add((jar.name, name.rsplit("/", 1)[-1]))
    merged = collections.defaultdict(set)
    for (root, m, d, srg), where in dead.items():
        merged[m, d, srg].update((j, c, root) for j, c in where)
    for (m, d, srg), where in sorted(merged.items(), key=lambda e: -len({w[0] for w in e[1]}))[:a.top]:
        roots = collections.Counter(w[2].rsplit("/", 1)[-1] for w in where).most_common(3)
        print(f"{len({w[0] for w in where})}\t{len(where)}\t{m}{re.sub(r'L[^;]*/', '', d)}\t{srg}\t{','.join(r for r, _ in roots)}\t{min(where)[0][:24]} {min(where)[1]}")


if __name__ == "__main__":
    main()
