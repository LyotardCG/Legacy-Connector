#!/usr/bin/env python3
"""Ranks what a set of mod jars uses of the Minecraft API one version step removed or changed (docs/wiki/Legacy-1.16.5.md, "Testing").

Reads every class file's constant pool (no game, nothing executed), takes the Minecraft class, method and field references, brings them to Mojang's
names of the OLD version (1.16.5 jars: MCP class names and func_/field_ ids, through the build-time tables of :loader:genSrgMojang1165), and checks each
against Mojang's official mappings of both versions (tools/dev/version_index.py's cache and diff):

  class      the class is gone in the new version and no row of the stage moves it
  removed    the member is gone (version_index removed.tsv) and the stage has no rename row for it
  desc       same name, other descriptor (version_index desc-changed.tsv)

usage: removed_refs.py <old> <new> <jar-dir> [--stage-dir DIR] [--mcp-classes TSV] [--srg TSV] [--top N] [--out FILE]
  e.g. removed_refs.py 1.16.5 1.17.1 test-mods-atm6 --mcp-classes loader/build/generated/srg-mojang-1165/legacyconnector/mappings/1.16.5/mc-classes.tsv
       --srg loader/build/generated/srg-mojang-1165/legacyconnector/mappings/1.16.5/srg-mojang.tsv
Run `version_index.py diff <old> <new>` (or emit) first. Output: symbol TAB kind TAB jars TAB references, most jars first.
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import argparse, collections, pathlib, re, struct, sys, zipfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
CACHE = ROOT / "build" / "version-index"
FORWARD = ROOT / "loader" / "src" / "main" / "resources" / "legacyconnector" / "forward"
GAME = ("net/minecraft/", "com/mojang/blaze3d/", "com/mojang/math/", "com/mojang/realmsclient/")


def tsv(path, cols=2):
    out = {}
    if path and pathlib.Path(path).exists():
        for l in open(path, encoding="utf-8"):
            if l.startswith("#") or not l.strip():
                continue
            f = l.rstrip("\n").split("\t")
            if len(f) >= cols:
                out[f[0]] = f[1]
    return out


def mojang_classes(version):
    names = set()
    for l in open(CACHE / version / "client.txt", encoding="utf-8"):
        if l and not l[0].isspace() and not l.startswith("#") and l.rstrip().endswith(":"):
            names.add(l.split(" -> ")[0].replace(".", "/"))
    return names


def refs(data):
    """(kind, owner, name, desc) for every Fieldref/Methodref/InterfaceMethodref, and ('class', name) for every Class entry."""
    if data[:4] != b"\xca\xfe\xba\xbe":
        return
    n = struct.unpack(">H", data[8:10])[0]
    pool = [None] * n
    i, at = 1, 10
    while i < n:
        tag = data[at]
        if tag == 1:
            ln = struct.unpack(">H", data[at + 1:at + 3])[0]
            pool[i] = ("utf", data[at + 3:at + 3 + ln].decode("utf-8", "replace"))
            at += 3 + ln
        elif tag in (3, 4):
            at += 5
        elif tag in (5, 6):
            at += 9
            i += 1
        elif tag in (7, 8, 16, 19, 20):
            pool[i] = ("ref1", tag, struct.unpack(">H", data[at + 1:at + 3])[0])
            at += 3
        elif tag in (9, 10, 11, 12, 17, 18):
            a, b = struct.unpack(">HH", data[at + 1:at + 5])
            pool[i] = ("ref2", tag, a, b)
            at += 5
        elif tag == 15:
            at += 4
        else:
            return
        i += 1

    def utf(k):
        e = pool[k]
        return e[1] if e and e[0] == "utf" else None

    for e in pool:
        if not e:
            continue
        if e[0] == "ref1" and e[1] == 7:
            yield ("class", utf(e[2]), None, None)
        elif e[0] == "ref2" and e[1] in (9, 10, 11):
            c, nt = pool[e[2]], pool[e[3]]
            if not c or not nt:
                continue
            yield ("field" if e[1] == 9 else "method", utf(c[2]), utf(nt[2]), utf(nt[3]))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("old")
    ap.add_argument("new")
    ap.add_argument("jars")
    ap.add_argument("--stage-dir", help="folder name below forward/ (default: the old version)")
    ap.add_argument("--mcp-classes")
    ap.add_argument("--srg")
    ap.add_argument("--top", type=int, default=0)
    ap.add_argument("--out")
    a = ap.parse_args()

    mcp = tsv(a.mcp_classes)
    srg = tsv(a.srg)
    stage = FORWARD / (a.stage_dir or a.old)
    moved = tsv(stage / "mc-classes.tsv")
    renamed = set()
    if (stage / "mc-members.tsv").exists():
        for l in open(stage / "mc-members.tsv", encoding="utf-8"):
            f = l.rstrip("\n").split("\t")
            if len(f) >= 4 and not l.startswith("#"):
                renamed.add((f[0], f[1], f[2]))
    diff = CACHE / f"diff-{a.old}-{a.new}"
    removed = set()
    for l in open(diff / "removed.tsv", encoding="utf-8"):
        k, o, n, d = l.rstrip("\n").split("\t")[:4]
        removed.add((o, n, d if k == "method" else ":" + d))
    changed = {}
    for l in open(diff / "desc-changed.tsv", encoding="utf-8"):
        o, n, d, nd = l.rstrip("\n").split("\t")[:4]
        changed[(o, n, d)] = nd
    old_classes, new_classes = mojang_classes(a.old), mojang_classes(a.new)
    gone = {c for c in old_classes - new_classes if c not in moved}

    def cls(name):
        if name is None:
            return None
        if name in mcp:
            return mcp[name]
        d = name.find("$")
        if d > 0 and name[:d] in mcp:
            return mcp[name[:d]] + name[d:]
        return name

    def desc(d):
        return re.sub(r"L([^;]+);", lambda m: "L" + cls(m.group(1)) + ";", d) if d else d

    jars_by = collections.defaultdict(set)
    count = collections.Counter()
    kinds = {}
    jars = sorted(pathlib.Path(a.jars).glob("*.jar"))
    for jar in jars:
        try:
            z = zipfile.ZipFile(jar)
        except zipfile.BadZipFile:
            continue
        for info in z.infolist():
            if not info.filename.endswith(".class") or info.filename.startswith("META-INF/"):
                continue
            try:
                items = list(refs(z.read(info)))
            except Exception:
                continue
            for kind, owner, name, d in items:
                owner = cls(owner)
                if not owner:
                    continue
                if owner.startswith("["):
                    m = re.search(r"L([^;]+);", owner)
                    if not m:
                        continue
                    owner = m.group(1)
                if not owner.startswith(GAME):
                    continue
                if kind == "class":
                    outer = owner.split("$")[0]
                    if owner in gone or (outer in gone and owner not in new_classes):
                        sym, k = owner, "class"
                    else:
                        continue
                else:
                    name = srg.get(name, name)
                    dd = desc(d) if kind == "method" else ":" + desc(d)
                    if owner in gone:
                        continue  # counted as the class
                    if (owner, name, dd) in removed and (owner, name, dd.lstrip(":") if kind == "field" else dd) not in renamed and (owner, name, dd) not in renamed:
                        sym, k = f"{owner}.{name}{dd}", "removed"
                    elif kind == "method" and (owner, name, dd) in changed:
                        sym, k = f"{owner}.{name}{dd}", "desc"
                    else:
                        continue
                jars_by[sym].add(jar.name)
                count[sym] += 1
                kinds[sym] = k
    rows = sorted(jars_by, key=lambda s: (-len(jars_by[s]), -count[s], s))
    if a.top:
        rows = rows[:a.top]
    out = open(a.out, "w", encoding="utf-8") if a.out else sys.stdout
    for s in rows:
        out.write(f"{s}\t{kinds[s]}\t{len(jars_by[s])}\t{count[s]}\n")
    touched = set().union(*jars_by.values()) if jars_by else set()
    print(f"{len(jars)} jars; {len(touched)} use something {a.old} -> {a.new} removed or changed; {len(jars_by)} distinct symbols", file=sys.stderr)


if __name__ == "__main__":
    main()
