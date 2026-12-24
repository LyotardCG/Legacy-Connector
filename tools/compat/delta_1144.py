#!/usr/bin/env python3
"""Offline delta of Minecraft 1.14.4 against 1.15.2 (no Gradle, no game) and a scan of 1.14.4 Forge jars against it: the worklist of forward stage 1.14.4 -> 1.15.2
(docs/wiki/Legacy-1.14.4-Estimate.md).

usage: delta_1144.py --mojang-a m1144.txt --mcp-a mcp_config-1.14.4.zip --mojang-b m1152.txt --mcp-b mcp_config-1.15.2.zip [--jars <dir>] [--top 60] [--dump-tables <dir>]

Inputs are the build-time inputs of `:loader:genSrgMojang*` (Mojang client.txt, MCPConfig zip with config/joined.tsrg), downloaded outside the repository.
Both versions are brought to Mojang class names; members are joined by their SRG id (func_/field_ ids are stable across 1.14 and 1.15; a changed signature gets a
new id). Reports: classes renamed/removed/added, members renamed/removed/retyped, and (with --jars) which of those the jars' constant pools reference, ranked by jars.
"""
import argparse, collections, io, pathlib, re, struct, sys, zipfile

sys.stdout.reconfigure(encoding="utf-8", errors="replace")
PRIM = {"void": "V", "int": "I", "long": "J", "float": "F", "double": "D", "boolean": "Z", "byte": "B", "short": "S", "char": "C"}


class Version:
    def __init__(self, mojang, mcpzip):
        self.cls = {}        # mojang name (slashes) -> dict(obf, mcp)
        self.by_obf = {}     # obf -> mojang
        self.by_mcp = {}     # mcp -> mojang
        self.members = {}    # srg id -> (mojang class, mojang name, mojang desc, kind)
        self.alts = collections.defaultdict(set)   # srg id -> {mojang desc} (a covariant bridge method has two)
        self.ctors = collections.defaultdict(set)   # mojang class -> {mojang desc}
        self.byname = collections.defaultdict(set)  # mojang class -> {(name, desc)} of every member
        self._read_mojang(mojang)
        self._read_tsrg(mcpzip)
        self.allsig = {x for v in self.byname.values() for x in v}   # (name, desc) declared anywhere: an override whose id changed

    def _read_mojang(self, path):
        raw = []
        cur = None
        for line in pathlib.Path(path).read_text(encoding="utf-8").splitlines():
            if not line or line.startswith("#"):
                continue
            if not line.startswith(" "):
                m = re.match(r"(\S+) -> (\S+):", line)
                cur = (m.group(1).replace(".", "/"), m.group(2))
                self.cls[cur[0]] = {"obf": cur[1], "mcp": None}
                self.by_obf[cur[1].replace(".", "/")] = cur[0]
            else:
                raw.append((cur[0], line.strip()))
        self._raw = raw

    def desc(self, jtype):
        dims = 0
        while jtype.endswith("[]"):
            jtype = jtype[:-2]
            dims += 1
        t = PRIM.get(jtype) or "L" + jtype.replace(".", "/") + ";"
        return "[" * dims + t

    def obfdesc(self, jtype):
        dims = 0
        while jtype.endswith("[]"):
            jtype = jtype[:-2]
            dims += 1
        t = PRIM.get(jtype)
        if t is None:
            n = jtype.replace(".", "/")
            t = "L" + (self.cls[n]["obf"].replace(".", "/") if n in self.cls else n) + ";"
        return "[" * dims + t

    def _read_tsrg(self, mcpzip):
        with zipfile.ZipFile(mcpzip) as z:
            text = z.read("config/joined.tsrg").decode("utf-8")
        obf_to_mcp, srgm, srgf = {}, {}, {}
        cur = None
        for line in text.splitlines():
            if not line.strip() or line.startswith("tsrg"):
                continue
            if line.startswith("\t"):
                p = line.strip().split()
                if cur is None:
                    continue
                if len(p) == 3:
                    srgm[(cur, p[0], p[1])] = p[2]
                elif len(p) == 2:
                    srgf[(cur, p[0])] = p[1]
            else:
                p = line.split()
                cur = p[0]
                obf_to_mcp[p[0]] = p[1]
        for obf, mcp in obf_to_mcp.items():
            moj = self.by_obf.get(obf)
            if moj:
                self.cls[moj]["mcp"] = mcp
                self.by_mcp[mcp] = moj
        for cls, line in self._raw:
            obf = self.cls[cls]["obf"].replace(".", "/")
            m = re.match(r"(?:\d+:\d+:)?(\S+) (\S+?)(?:\((.*)\))? -> (\S+)$", line)
            if not m:
                continue
            rtype, name, args, oname = m.groups()
            if args is None:
                srg = srgf.get((obf, oname))
                if srg and not srg.startswith("field_"):
                    srg = f"{cls}#{srg}#{self.desc(rtype)}"
                self.byname[cls].add((name, self.desc(rtype)))
                if srg:
                    self.members[srg] = (cls, name, self.desc(rtype), "f")
                    self.alts[srg].add(self.desc(rtype))
                continue
            plist = [a for a in args.split(",") if a]
            d = "(" + "".join(self.desc(a) for a in plist) + ")" + self.desc(rtype)
            od = "(" + "".join(self.obfdesc(a) for a in plist) + ")" + self.obfdesc(rtype)
            if name == "<init>":
                self.ctors[cls].add(d)
                continue
            self.byname[cls].add((name, d))
            srg = srgm.get((obf, oname, od))
            if srg and not srg.startswith("func_"):
                srg = f"{cls}#{srg}#{d}"
            if srg:
                self.members[srg] = (cls, name, d, "m")
                self.alts[srg].add(d)


def class_map(a, b):
    """mojang-a class -> mojang-b class, 'same' when unchanged, None when gone."""
    out = {}
    vote = collections.defaultdict(collections.Counter)
    for srg, (c, n, d, k) in a.members.items():
        nb = b.members.get(srg)
        if nb:
            vote[c][nb[0]] += 1
    for c in a.cls:
        if c in b.cls and (not vote[c] or vote[c].most_common(1)[0][0] == c or c in b.cls):
            out[c] = c
        elif vote[c]:
            tgt, n = vote[c].most_common(1)[0]
            out[c] = tgt if n >= 1 else None
        elif a.cls[c]["mcp"] and a.cls[c]["mcp"] in b.by_mcp:
            out[c] = b.by_mcp[a.cls[c]["mcp"]]
        else:
            out[c] = None
    # a class that exists in both under the same name but whose members all moved elsewhere is still 'same'; renames are classes missing from b
    return out


def rewrite_desc(d, cmap):
    return re.sub(r"L([^;]+);", lambda m: "L" + (cmap.get(m.group(1)) or m.group(1)) + ";", d)


def delta(a, b):
    """Joins the members of a to b: first by SRG id; a member whose id is gone is paired with the member of the mapped class that has the same
    descriptor and is nobody's partner (Mojang renamed it, MCP gave the new name a new id); the rest is removed or changed in signature."""
    cmap = class_map(a, b)
    renamed = {c: t for c, t in cmap.items() if t and t != c}
    removed = [c for c, t in cmap.items() if t is None]
    added = [c for c in b.cls if c not in a.cls and c not in set(renamed.values())]
    mren, mgone, mtype = {}, [], {}
    paired_b = set()
    pending = []
    moved = set()        # ids of a whose member is in b under the same name and signature but another id (the name step makes the id irrelevant)
    for srg, (c, n, d, k) in a.members.items():
        nb = b.members.get(srg)
        if nb is None and "#" in srg:
            tc0 = cmap.get(c)
            nb = b.members.get(f"{tc0}#{n}#{rewrite_desc(d, cmap)}") if tc0 else None
            if nb is not None:
                paired_b.add(f"{tc0}#{n}#{rewrite_desc(d, cmap)}")
                continue
        if nb is None:
            pending.append((srg, c, n, d, k))
            continue
        paired_b.add(srg)
        if nb[1] != n:
            mren[srg] = (c, n, nb[0], nb[1])
        elif not any(rewrite_desc(x, cmap) in b.alts[srg] for x in a.alts[srg]):
            mtype[srg] = (c, n, d, nb[2])
    bysig = collections.defaultdict(list)    # (class, mojang desc) -> [srg of b not yet paired]
    for srg, (c, n, d, k) in b.members.items():
        if srg not in paired_b:
            bysig[(c, d, k)].append(srg)
    for srg, c, n, d, k in pending:
        tc = cmap.get(c)
        cand = bysig.get((tc, rewrite_desc(d, cmap), k), []) if tc else []
        same = [x for x in cand if b.members[x][1] == n]
        if same:
            moved.add(srg)
            continue                                    # same name and signature under a new id: nothing to do
        under = [x for x in cand if b.members[x][1] == "_" + n]   # 1.15 GlStateManager: _enableBlend
        if under:
            cand = under
        if not cand and (n, rewrite_desc(d, cmap)) in b.allsig:
            moved.add(srg)                              # the mapped class or a supertype declares it by name and signature
            continue
        if len(cand) == 1:
            mren[srg] = (c, n, b.members[cand[0]][0], b.members[cand[0]][1])
        else:
            mgone.append((srg, c, n, d))
    delta.moved = moved
    return cmap, renamed, removed, added, mren, mgone, mtype


# ---------------------------------------------------------------- class file constant pools
def pool(data):
    n = struct.unpack(">H", data[8:10])[0]
    p, i, cp = 10, 1, [None] * n
    while i < n:
        t = data[p]
        if t == 1:
            ln = struct.unpack(">H", data[p + 1:p + 3])[0]
            cp[i] = ("u", data[p + 3:p + 3 + ln].decode("utf-8", "replace"))
            p += 3 + ln
        elif t in (3, 4):
            p += 5
        elif t in (5, 6):
            p += 9
            i += 1
        elif t in (7, 8, 16, 19, 20):
            cp[i] = ("c" if t == 7 else "x", struct.unpack(">H", data[p + 1:p + 3])[0])
            p += 3
        elif t in (9, 10, 11, 12, 17, 18):
            cp[i] = ({9: "F", 10: "M", 11: "I", 12: "N", 17: "D", 18: "D"}[t],) + struct.unpack(">HH", data[p + 1:p + 5])
            p += 5
        elif t == 15:
            p += 4
        else:
            return None
        i += 1
    return cp, p


def scan_jar(path):
    """(refs, own_methods): refs = set of (kind, owner, name, desc) to net/minecraft classes; own_methods = {(super, srg name, desc)} declared by the jar's classes."""
    refs, decl = set(), set()
    with zipfile.ZipFile(path) as z:
        for info in z.infolist():
            if not info.filename.endswith(".class") or info.filename.startswith("META-INF/"):
                continue
            data = z.read(info)
            try:
                r = pool(data)
            except Exception:
                r = None
            if not r:
                continue
            cp, p = r
            u = lambda i: cp[i][1]
            cname = lambda i: u(cp[i][1])
            for e in cp:
                if e and e[0] in "FMI":
                    owner = cname(e[1])
                    nt = cp[e[2]]
                    refs.add((e[0], owner, u(nt[1]), u(nt[2])))
                elif e and e[0] == "c":
                    refs.add(("C", u(e[1]), "", ""))
            # declared members
            try:
                access, this, sup, nif = struct.unpack(">HHHH", data[p:p + 8])
                q = p + 8 + 2 * nif
                nf = struct.unpack(">H", data[q:q + 2])[0]
                q += 2
                for _ in range(nf):
                    ac = struct.unpack(">H", data[q + 6:q + 8])[0] if False else 0
                    na = struct.unpack(">H", data[q + 6:q + 8])[0]
                    q += 8
                    for _ in range(na):
                        ln = struct.unpack(">I", data[q + 2:q + 6])[0]
                        q += 6 + ln
                nm = struct.unpack(">H", data[q:q + 2])[0]
                q += 2
                for _ in range(nm):
                    nme, dsc, na = struct.unpack(">HHH", data[q + 2:q + 8])
                    q += 8
                    decl.add((cname(sup) if sup else "", u(nme), u(dsc), cname(this)))
                    for _ in range(na):
                        ln = struct.unpack(">I", data[q + 2:q + 6])[0]
                        q += 6 + ln
            except Exception:
                pass
    return refs, decl


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--mojang-a", required=True)
    ap.add_argument("--mcp-a", required=True)
    ap.add_argument("--mojang-b", required=True)
    ap.add_argument("--mcp-b", required=True)
    ap.add_argument("--jars")
    ap.add_argument("--top", type=int, default=60)
    ap.add_argument("--dump-tables")
    args = ap.parse_args()
    a, b = Version(args.mojang_a, args.mcp_a), Version(args.mojang_b, args.mcp_b)
    cmap, renamed, removed, added, mren, mgone, mtype = delta(a, b)
    print(f"1.14.4: {len(a.cls)} classes, {len(a.members)} members with ids; 1.15.2: {len(b.cls)} classes, {len(b.members)} members with ids")
    print(f"classes: same name {sum(1 for c,t in cmap.items() if t==c)}, renamed/moved {len(renamed)}, removed {len(removed)}, added in 1.15.2 {len(added)}")
    print(f"members (joined by SRG id): renamed {len(mren)}, signature changed {len(mtype)}, gone (removed or new id) {len(mgone)}, of {len(a.members)}")
    bya = collections.Counter()
    for srg, (c, n, d) in ((s, (v[0], v[1], v[2])) for s, v in a.members.items()):
        pass
    top = collections.Counter(c.split("/")[-2] if "/" in c else c for c, _, _, _ in [(m[1], 0, 0, 0) for m in mgone])
    print("gone members by package:", dict(top.most_common(12)))
    if args.dump_tables:
        d = pathlib.Path(args.dump_tables)
        d.mkdir(parents=True, exist_ok=True)
        (d / "class-renames.tsv").write_text("".join(f"{c}\t{t}\n" for c, t in sorted(renamed.items())), encoding="utf-8")
        (d / "removed-classes.txt").write_text("".join(c + "\n" for c in sorted(removed)), encoding="utf-8")
        (d / "member-renames.tsv").write_text("".join(f"{c}\t{n}\t{t}\t{m}\n" for srg, (c, n, t, m) in sorted(mren.items())), encoding="utf-8")
        (d / "gone-members.tsv").write_text("".join(f"{c}\t{n}\t{dd}\t{s}\n" for s, c, n, dd in sorted(mgone, key=lambda x: (x[1], x[2]))), encoding="utf-8")
        (d / "retyped.tsv").write_text("".join(f"{c}\t{n}\t{o}\t{nw}\n" for srg, (c, n, o, nw) in sorted(mtype.items())), encoding="utf-8")
    if not args.jars:
        return
    hits = collections.defaultdict(set)    # (kind, symbol text) -> {jar}
    jars = sorted(pathlib.Path(args.jars).glob("*.jar"))
    tot = collections.Counter()
    blocked = set()
    jar_with_mc = 0
    for jp in jars:
        try:
            refs, decl = scan_jar(jp)
        except Exception as e:
            print("unreadable", jp.name, e)
            continue
        uses = False
        for kind, owner, name, desc in refs:
            if not owner.startswith(("net/minecraft/", "com/mojang/blaze3d/", "com/mojang/math/")):
                continue
            uses = True
            moj = a.by_mcp.get(owner)
            if moj is None:
                if kind == "C":
                    hits[("class-unmapped", owner)].add(jp.name)
                continue
            tgt = cmap.get(moj)
            if kind == "C":
                if tgt is None:
                    hits[("class-removed", moj)].add(jp.name)
                elif tgt != moj:
                    hits[("class-renamed", f"{moj} -> {tgt}")].add(jp.name)
                continue
            if name == "<init>":
                if tgt and tgt in b.cls:
                    # translate the descriptor's MCP classes
                    mojd = re.sub(r"L([^;]+);", lambda m: "L" + (a.by_mcp.get(m.group(1)) or m.group(1)) + ";", desc)
                    if rewrite_desc(mojd, cmap) not in b.ctors.get(tgt, ()):
                        hits[("ctor-changed", f"{tgt}{rewrite_desc(mojd, cmap)}")].add(jp.name)
                continue
            mojd0 = re.sub(r"L([^;]+);", lambda m: "L" + (a.by_mcp.get(m.group(1)) or m.group(1)) + ";", desc)
            key = name if name.startswith(("func_", "field_")) else f"{moj}#{name}#{mojd0}"
            if key in a.members:
                name = key
                nb = b.members.get(name) or (b.members.get(f"{tgt}#{a.members[name][1]}#{rewrite_desc(a.members[name][2], cmap)}") if "#" in name and tgt else None)
                am = a.members.get(name)
                if nb is None and name in delta.moved:
                    continue
                if nb is None and name in mren:
                    hits[("member-renamed", f"{mren[name][0]}.{mren[name][1]} -> {mren[name][3]}")].add(jp.name)
                elif nb is None:
                    hits[("member-gone", f"{am[0]}.{am[1]}" if am else f"{owner}.{name}")].add(jp.name)
                elif am and nb[1] != am[1]:
                    hits[("member-renamed", f"{am[0]}.{am[1]} -> {nb[1]}")].add(jp.name)
                elif am:
                    if not any(rewrite_desc(x, cmap) in b.alts[name] for x in a.alts[name]):
                        hits[("member-retyped", f"{am[0]}.{am[1]}{am[2]} -> {nb[2]}")].add(jp.name)
        for sup, name, desc, this in decl:
            if name.startswith(("func_", "field_")):
                if name in a.members and name not in b.members and name not in delta.moved:
                    am = a.members[name]
                    hits[("override-renamed" if name in mren else "override-gone", f"{am[0]}.{am[1]}" + (f" -> {mren[name][3]}" if name in mren else ""))].add(jp.name)
        if uses:
            jar_with_mc += 1
    print(f"\n{len(jars)} jars, {jar_with_mc} reference net/minecraft")
    agg = collections.defaultdict(set)
    perkind = collections.defaultdict(collections.Counter)
    for (k, s), js in hits.items():
        agg[k] |= js
        perkind[k][s] = len(js)
    clean = jar_with_mc - len(set().union(*[agg[k] for k in agg if k != "class-unmapped"])) if agg else jar_with_mc
    print(f"jars with no difference at all against 1.15.2 (Minecraft side): {clean}")
    perjar = collections.defaultdict(set)
    for (k, sym), js in hits.items():
        if k == "class-unmapped":
            continue
        for j in js:
            perjar[j].add(k)
    mech = {"class-renamed", "member-renamed", "override-renamed"}
    print(f"jars with a difference: {len(perjar)}; only mechanical renames (class, member, override): {sum(1 for ks in perjar.values() if ks <= mech)}; "
          f"with a removed/changed member, constructor or class: {sum(1 for ks in perjar.values() if not ks <= mech)}")
    for k in sorted(agg):
        print(f"\n== {k}: {len(perkind[k])} distinct symbols, {len(agg[k])} jars")
        for s, n in perkind[k].most_common(args.top):
            print(f"{n:4d}  {s}")


if __name__ == "__main__":
    main()
