#!/usr/bin/env python3
"""Offline delta scan of older Forge mods against the 1.12.2 shim (no Gradle, no game): which Minecraft/Forge classes, methods, fields and
OVERRIDES of the mods' jars have no counterpart in the 1.12.2 API the layer hosts them on. The worklist of a forward layer (docs/wiki/Legacy-1.8.9-Estimate.md).

usage: forward_delta.py <jar-dir> --mcp <mcp_stable zip of the jars' version> [--mcp-host <mcp_stable 39-1.12 zip>] [--out report.txt] [--top 60] [--json out.json]

Reads the class files' constant pools (no class loading). Names in the jars are SRG ids; <mcp zip> (methods.csv, fields.csv) names them like the 1.12.2 shim
(legacyconnector/legacy/1.12.2/{hierarchy,methods,fields}.txt, the API the shim implements). Classes the shim lacks are paired with a 1.12.2 class of the same
simple name when there is exactly one (a package move such as util.BlockPos -> util.math.BlockPos); the rest is listed as missing. Per jar the report counts:
  class     a class the shim lacks (after the simple-name pairing)
  member    a call/field read whose owner exists but whose name exists nowhere in the owner's shim hierarchy
  sig       the name exists but with other parameter types (a changed signature, or a pending class rename)
  orphan    a method of a mod class with an SRG id 1.12.2 does not have (changed or removed method): never called, whatever its name
  override  a method of a mod class that overrides an inherited Minecraft method by name but has no same-descriptor method in the shim (the bridge-method candidates)
Ranking: by the number of jars that hit it. The test jars are never read for anything but these references and never committed.
"""
import argparse, collections, csv, io, json, pathlib, re, struct, sys, zipfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
SHIM = ROOT / "loader/src/main/resources/legacyconnector/legacy/1.12.2"
SHIM_SRC = ROOT / "src/main/java/legacyconnector/v1_12_2"
PREFIXES = ("net/minecraft/", "net/minecraftforge/", "cpw/mods/fml/")


def load_shim():
    classes, supers = {}, {}
    for line in (SHIM / "hierarchy.txt").read_text(encoding="utf-8").splitlines():
        p = line.split()
        if len(p) >= 2:
            classes[p[0]] = True
            supers[p[0]] = [p[1]] + ([] if len(p) < 4 or p[2] == "-" else p[2].split(","))
    methods = collections.defaultdict(set)   # owner -> {(name, desc)}
    for line in (SHIM / "methods.txt").read_text(encoding="utf-8").splitlines():
        p = line.split()
        if len(p) >= 3:
            methods[p[0]].add((p[1], p[2]))
    fields = collections.defaultdict(set)    # owner -> {name}
    for line in (SHIM / "fields.txt").read_text(encoding="utf-8").splitlines():
        p = line.split()
        if len(p) >= 3:
            fields[p[1]].add(p[2])
    return classes, supers, methods, fields


_SRC = {}


def shim_text(owner):
    """The hand-written shim source of a Forge class (the member tables hold Minecraft's classes only), '' when the class is synthesized."""
    top = owner.split("$")[0]
    if top not in _SRC:
        f = SHIM_SRC / (top + ".java")
        _SRC[top] = f.read_text(encoding="utf-8", errors="replace") if f.exists() else ""
    return _SRC[top]


def load_names(zpath):
    names = {}
    with zipfile.ZipFile(zpath) as z:
        for f in ("methods.csv", "fields.csv"):
            for row in csv.reader(io.StringIO(z.read(f).decode("utf-8", "replace"))):
                if row and row[0] != "searge":
                    names[row[0]] = row[1]
    return names


def parse_class(data):
    """(this, super, interfaces, refs, declared) from a class file. refs: set of (kind, owner, name, desc); declared: [(name, desc)]."""
    if data[:4] != b"\xca\xfe\xba\xbe":
        return None
    n = struct.unpack(">H", data[8:10])[0]
    pos, cp, i = 10, [None] * n, 1
    while i < n:
        t = data[pos]
        if t == 1:
            ln = struct.unpack(">H", data[pos + 1:pos + 3])[0]
            cp[i] = ("U", data[pos + 3:pos + 3 + ln].decode("utf-8", "replace"))
            pos += 3 + ln
        elif t in (3, 4):
            pos += 5
        elif t in (5, 6):
            pos += 9
            i += 1
        elif t in (7, 8, 16, 19, 20):
            cp[i] = ("C" if t == 7 else "x", struct.unpack(">H", data[pos + 1:pos + 3])[0])
            pos += 3
        elif t in (9, 10, 11):
            cp[i] = ("R" + str(t), struct.unpack(">HH", data[pos + 1:pos + 5]))
            pos += 5
        elif t == 12:
            cp[i] = ("N", struct.unpack(">HH", data[pos + 1:pos + 5]))
            pos += 5
        elif t == 15:
            pos += 4
        elif t in (17, 18):
            pos += 5
        else:
            return None
        i += 1

    def utf(k):
        return cp[k][1] if cp[k] and cp[k][0] == "U" else ""

    def cname(k):
        return utf(cp[k][1]) if cp[k] and cp[k][0] == "C" else ""

    pos += 2
    this = cname(struct.unpack(">H", data[pos:pos + 2])[0])
    sup = cname(struct.unpack(">H", data[pos + 2:pos + 4])[0])
    ni = struct.unpack(">H", data[pos + 4:pos + 6])[0]
    ifs = [cname(struct.unpack(">H", data[pos + 6 + 2 * k:pos + 8 + 2 * k])[0]) for k in range(ni)]
    refs = set()
    for e in cp:
        if e and e[0] in ("R9", "R10", "R11"):
            owner = cname(e[1][0])
            nt = cp[e[1][1]]
            if owner and nt and nt[0] == "N":
                refs.add((e[0], owner, utf(nt[1][0]), utf(nt[1][1])))
    # declared methods
    pos += 6 + 2 * ni

    def skip_attrs(p):
        na = struct.unpack(">H", data[p:p + 2])[0]
        p += 2
        for _ in range(na):
            ln = struct.unpack(">I", data[p + 2:p + 6])[0]
            p += 6 + ln
        return p

    nf = struct.unpack(">H", data[pos:pos + 2])[0]
    pos += 2
    for _ in range(nf):
        pos = skip_attrs(pos + 6)
    nm = struct.unpack(">H", data[pos:pos + 2])[0]
    pos += 2
    declared = []
    for _ in range(nm):
        acc, ni_, di_ = struct.unpack(">HHH", data[pos:pos + 6])
        declared.append((utf(ni_), utf(di_), acc))
        pos = skip_attrs(pos + 6)
    return this, sup, ifs, refs, declared


JAVA_METHODS = {"ordinal", "name", "values", "valueOf", "equals", "hashCode", "toString", "getClass", "compareTo", "clone", "getDeclaringClass", "add", "size", "get", "put", "remove", "clear", "isEmpty", "contains", "iterator", "stream", "forEach", "keySet", "values", "entrySet", "containsKey", "addAll", "set", "indexOf", "toArray", "sort", "removeAll", "getKey", "getValue"}


OLD_MARK = [b"net/minecraft/util/BlockPos", b"net/minecraft/util/IChatComponent", b"net/minecraft/util/MovingObjectPosition", b"net/minecraft/util/EnumWorldBlockLayer"]
NEW_MARK = [b"net/minecraft/util/EnumHand", b"net/minecraft/util/math/BlockPos", b"RegistryEvent$Register", b"net/minecraft/util/text/ITextComponent", b"net/minecraft/core/BlockPos"]


def simple(c):
    return c.rsplit("/", 1)[-1]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("jar_dir")
    ap.add_argument("--mcp", required=True)
    ap.add_argument("--mcp-host", help="mcp_stable zip of 1.12.2 (39-1.12): its name wins for an id both versions have, as in the loader's chain")
    ap.add_argument("--renames", help="a forward/<ver>/class-renames.tsv: classes it renames count as present (shows the delta that is left once the table applies)")
    ap.add_argument("--only-old", action="store_true", help="only jars with the 1.8 API names and none of 1.9+ (Mc189Jars' class evidence): drops jars that merely list 1.8.9 among many versions")
    ap.add_argument("--out")
    ap.add_argument("--top", type=int, default=60)
    ap.add_argument("--json")
    a = ap.parse_args()
    classes, supers, smethods, sfields = load_shim()
    names = load_names(a.mcp)
    host_ids = set()
    if a.mcp_host:
        host = load_names(a.mcp_host)
        host_ids = set(host)
        names.update(host)
    by_simple = collections.defaultdict(list)
    for c in classes:
        if c.startswith(PREFIXES):
            by_simple[simple(c)].append(c)

    table = {}
    if a.renames:
        for line in pathlib.Path(a.renames).read_text(encoding="utf-8").splitlines():
            if line and not line.startswith("#") and "\t" in line:
                k, v = line.split("\t")[:2]
                table[k] = v

    def pair(c):
        """The 1.12.2 class standing for class c of the old API, or None."""
        if c in table:
            return table[c]
        if c in classes:
            return c
        outer, _, inner = c.partition("$")
        cands = by_simple.get(simple(outer), [])
        if len(cands) == 1:
            return cands[0] + ("$" + inner if inner else "")
        return None

    def fix_desc(d):
        def r(m):
            c = m.group(1)
            p = pair(c) if c.startswith(PREFIXES) else c
            return "L" + (p or c) + ";"
        return re.sub(r"L([^;]+);", r, d)

    def hierarchy(c, seen=None):
        out, todo = [], [c]
        seen = seen or set()
        while todo:
            x = todo.pop()
            if x in seen:
                continue
            seen.add(x)
            out.append(x)
            todo.extend(supers.get(x, []))
        return out

    jars = sorted(pathlib.Path(a.jar_dir).glob("*.jar"))
    hits = {k: collections.defaultdict(set) for k in ("class", "member", "sig", "override", "orphan")}
    paired = collections.defaultdict(set)
    per_jar = {}
    for jar in jars:
        try:
            z = zipfile.ZipFile(jar)
        except Exception:
            continue
        parsed = []
        old_hit = new_hit = False
        for n in z.namelist():
            if n.endswith(".class") and not n.startswith("META-INF/"):
                try:
                    raw = z.read(n)
                    old_hit = old_hit or any(t in raw for t in OLD_MARK)
                    new_hit = new_hit or any(t in raw for t in NEW_MARK)
                    r = parse_class(raw)
                except Exception:
                    r = None
                if r:
                    parsed.append(r)
        if a.only_old and (new_hit or not old_hit):
            continue
        own = {p[0] for p in parsed}
        own_super = {p[0]: [x for x in [p[1]] + p[2]] for p in parsed}
        jname = jar.name
        counts = collections.Counter()
        for this, sup, ifs, refs, declared in parsed:
            for kind, owner, name, desc in refs:
                if not owner.startswith(PREFIXES) or owner in own:
                    continue
                if owner.startswith("cpw/"):
                    continue
                mapped = pair(owner)
                if mapped is None:
                    hits["class"][owner].add(jname)
                    counts["class"] += 1
                    continue
                if mapped != owner:
                    paired[owner].add(mapped)
                nm = names.get(name, name)
                if nm == "<init>" or nm in JAVA_METHODS:   # the member tables do not list constructors or what Object/Enum/Map supply
                    continue
                hier = hierarchy(mapped)
                if owner.startswith("net/minecraftforge/"):   # names only, from the shim source (`name(` for methods; any word for fields)
                    txt = "".join(shim_text(h) for h in hier)
                    if not txt:
                        continue
                    if not re.search(r"\b" + re.escape(nm) + (r"\s*\(" if kind != "R9" else r"\b"), txt) and nm != "<init>":
                        hits["member"][f"{owner}.{nm}"].add(jname)
                        counts["member"] += 1
                    continue
                if kind == "R9":
                    if not any(nm in sfields.get(h, ()) for h in hier) and not any(re.search(r"\b" + re.escape(nm) + r"\b", shim_text(h)) for h in hier):
                        hits["member"][f"{owner}.{nm}"].add(jname)
                        counts["member"] += 1
                else:
                    ds = [d for h in hier for (n2, d) in smethods.get(h, ()) if n2 == nm]
                    if nm in ("<init>",):
                        ds = [d for (n2, d) in smethods.get(mapped, ()) if n2 == nm]
                    if not any(nm == n2 for h in hier for (n2, d) in smethods.get(h, ())) and not any(
                            re.search(r"\b" + re.escape(nm) + r"\s*\(", shim_text(h)) for h in hier):   # Forge's patches of vanilla classes live in the shim source only
                        hits["member"][f"{owner}.{nm}{fix_desc(desc)}"].add(jname)
                        counts["member"] += 1
                    elif fix_desc(desc) not in ds:
                        hits["sig"][f"{owner}.{nm}{desc}"].add(jname)
                        counts["sig"] += 1
            # overrides: walk the mod class's super chain to the first Minecraft class
            if this in own:
                anc, x, seen = None, sup, set()
                while x in own_super and x not in seen:
                    seen.add(x)
                    x = own_super[x][0] if own_super[x] else None
                if x and x.startswith(PREFIXES):
                    anc = [x]
                bases = anc or []
                for i in ifs + [y for q in seen for y in own_super.get(q, [])[1:]]:
                    if i.startswith(PREFIXES):
                        bases.append(i)
                for base in bases:
                    mb = pair(base)
                    if not mb:
                        continue
                    hier = hierarchy(mb)
                    for name, desc, acc in declared:
                        if name.startswith("<") or acc & 0x0008 or acc & 0x1000:
                            continue
                        nm = names.get(name, name)
                        if host_ids and name.startswith("func_") and name not in host_ids:
                            # the SRG id does not exist in 1.12.2: Minecraft changed the method (signature or removal), so the shim never calls this override
                            hits["orphan"][f"{base}.{nm}{desc}"].add(jname)
                            counts["orphan"] += 1
                            continue
                        have = [d for h in hier for (n2, d) in smethods.get(h, ()) if n2 == nm]
                        if have and fix_desc(desc) not in have:
                            hits["override"][f"{base}.{nm}{desc}"].add(jname)
                            counts["override"] += 1
        per_jar[jname] = dict(counts)
    out = io.StringIO()
    p = lambda s="": print(s, file=out)
    p(f"jars scanned: {len(per_jar)} of {len(jars)} in the folder" + (" (only the ones with 1.8 API names and none of 1.9+)" if a.only_old else ""))
    p(f"classes with a same-simple-name 1.12.2 pairing (renames the pairing would make): {len(paired)}")
    for k in ("class", "member", "sig", "override", "orphan"):
        p(f"\n== {k}: {len(hits[k])} distinct, top {a.top} by jars ==")
        for key, js in sorted(hits[k].items(), key=lambda kv: (-len(kv[1]), kv[0]))[:a.top]:
            p(f"{len(js):4d}  {key}")
    p("\n== class pairings (old -> 1.12.2, same simple name) ==")
    for o, m in sorted(paired.items()):
        p(f"{o}\t{sorted(m)[0]}")
    text = out.getvalue()
    if a.out:
        pathlib.Path(a.out).write_text(text, encoding="utf-8")
    else:
        print(text)
    if a.json:
        pathlib.Path(a.json).write_text(json.dumps({k: {x: sorted(v) for x, v in h.items()} for k, h in hits.items()} | {"paired": {o: sorted(m) for o, m in paired.items()}, "perJar": per_jar}), encoding="utf-8")


if __name__ == "__main__":
    main()
