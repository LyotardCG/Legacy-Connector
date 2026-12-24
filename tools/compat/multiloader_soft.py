#!/usr/bin/env python3
"""Per-class proof that a reference of a multi-loader or multi-version jar sits in code Forge never runs (survey rule, 1.16.5 round 10).

A symbol is soft only when every class of the jar that holds it is out of reach of Forge:
- the Forge entry points are the @Mod classes, event subscriber classes, service providers and the mixin classes a Forge-read mixin config lists
  (soft_links.scan_jar; mixins of another loader's config never apply);
- reach follows class references (super, interfaces, constant-pool classes) and, to stay on the safe side, every class a reachable class names in a
  string constant ("a.b.C" or "a/b/C": Class.forName behind a loader or version switch is treated as taken);
- a symbol no class of the jar holds proves nothing and stays hard.
For each soft holder the guard is reported: the other loader's entry point that reaches it (fabric.mod.json entrypoint, a mixin no Forge config
lists) or "no entry point" (dead branch of a multi-version library).

usage: multiloader_soft.py <detail.tsv> --jars <dir> [--jars <dir>] [--md <out.md>]"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import argparse
import collections
import json
import os
import re
import struct
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import soft_links  # noqa: E402

NAME = re.compile(r"^[A-Za-z_$][\w$]*(?:[./][A-Za-z_$][\w$]*)+$")


def class_strings(b):
    """String constants (CONSTANT_String) of a class file."""
    if b[:4] != b"\xca\xfe\xba\xbe":
        return set()
    n = struct.unpack(">H", b[8:10])[0]
    utf, strs = {}, []
    i, p = 1, 10
    while i < n:
        t = b[p]
        if t == 1:
            ln = struct.unpack(">H", b[p + 1:p + 3])[0]
            utf[i] = b[p + 3:p + 3 + ln].decode("utf-8", "replace")
            p += 3 + ln
        elif t in (3, 4):
            p += 5
        elif t in (5, 6):
            p += 9
            i += 1
        elif t == 8:
            strs.append(struct.unpack(">H", b[p + 1:p + 3])[0])
            p += 3
        elif t in (7, 16, 19, 20):
            p += 3
        elif t in (9, 10, 11, 12, 17, 18):
            p += 5
        elif t == 15:
            p += 4
        else:
            return set()
        i += 1
    return {utf[k] for k in strs if k in utf}


def fabric_entrypoints(z):
    """Internal names of the classes fabric.mod.json / quilt.mod.json name as entry points (the other loader's roots)."""
    out = set()
    for meta in ("fabric.mod.json", "quilt.mod.json"):
        if meta not in z.namelist():
            continue
        try:
            j = json.loads(z.read(meta).decode("utf-8", "replace"))
        except Exception:
            continue
        eps = j.get("entrypoints") or (j.get("quilt_loader") or {}).get("entrypoints") or {}
        for v in eps.values():
            for e in (v if isinstance(v, list) else [v]):
                val = e.get("value") if isinstance(e, dict) else e
                if isinstance(val, str):
                    out.add(val.split("::", 1)[0].replace(".", "/"))
    return out


def scan(jar_path, meta_jar=None):
    """Classes, Forge roots, Forge reach (class refs + strings closure) and the other loader's roots of one jar.
    meta_jar: the original jar, when jar_path is a translated copy that lost fabric.mod.json."""
    cl = soft_links.scan_jar(jar_path)
    strings, raw = {}, {}
    with zipfile.ZipFile(jar_path) as z:
        for n in z.namelist():
            if n.endswith(".class") and not n.startswith("META-INF/"):
                c = n[:-6]
                if c in cl:
                    b = z.read(n)
                    raw[c] = b
                    strings[c] = {s.replace(".", "/") for s in class_strings(b) if NAME.match(s)}
        all_mixins = {c for c, d in cl.items() if b"Lorg/spongepowered/asm/mixin/Mixin;" in z.read(c + ".class")}
    raw_meta = {}
    if meta_jar:   # the original: a reference the translation replaced without a trace is still named there, in the same class
        with zipfile.ZipFile(meta_jar) as z:
            for n in z.namelist():
                if n.endswith(".class") and n[:-6] in cl:
                    raw_meta[n[:-6]] = z.read(n)
    other = set()
    for src in [p for p in (meta_jar, jar_path) if p]:
        with zipfile.ZipFile(src) as z:
            other |= fabric_entrypoints(z)
    roots = {c for c, d in cl.items() if d["mod"] or d["mixin"]}
    reach = walk(cl, strings, roots)
    fabric = {c for c in other if c in cl} - roots
    foreign_mixins = {c for c in all_mixins if not cl[c]["mixin"]} - roots
    return {"classes": cl, "strings": strings, "raw": raw, "rawMeta": raw_meta, "roots": roots, "reach": reach, "fabricEntry": fabric, "foreignMixins": foreign_mixins}


def walk(cl, strings, roots):
    seen, stack = set(roots), list(roots)
    while stack:
        c = stack.pop()
        d = cl[c]
        nxt = set(d["refs"]) | ({d["sup"]} if d["sup"] else set()) | set(d["ifs"]) | strings.get(c, set())
        for r in nxt:
            if r in cl and r not in seen:
                seen.add(r)
                stack.append(r)
    return seen


def holders(cl, kind, sym, raw=None, raw_meta=None):
    """Classes of the jar that hold a report symbol (soft_links' matching; a class also by a descriptor or signature naming it, "Lname;")."""
    out = set()
    if kind == "class":
        needle = ("L" + sym + ";").encode("utf-8")
        for c, d in cl.items():
            if sym in d["refs"] or d["sup"] == sym or sym in d["ifs"] or (raw and needle in raw.get(c, b"")):
                out.add(c)
    else:
        owner, rest = sym.split(".", 1)
        for c, d in cl.items():
            for o, desc in d["members"]:
                if o == owner and (desc == rest or (kind == "field" and ":" not in rest and desc.split(":", 1)[0] == rest)):
                    out.add(c)
    for blobs in (raw, raw_meta):
        if out or not blobs:
            continue
        # the layer's stand-ins (SoftLink1201) keep an unresolved reference as text in the class ("owner.name(desc) @ ..."): that class holds it
        if kind == "class":
            pat = re.compile(re.escape(sym.encode("utf-8")) + rb"(?![\w$/])")
        else:
            owner, rest = sym.split(".", 1)
            name = re.split(r"[(:]", rest, maxsplit=1)[0]
            pat = re.compile(re.escape((owner + "." + name).encode("utf-8")) + rb"(?![\w$])")
        out = {c for c, b in blobs.items() if pat.search(b)}
    return out


def guard(s, holder):
    """Why Forge never runs a holder class: the other loader's entry point that reaches it, or no entry point at all."""
    cl = s["classes"]
    for kind, rs in (("Fabric/Quilt entrypoint", s["fabricEntry"]), ("mixin no Forge config lists", s["foreignMixins"])):
        for r in sorted(rs):
            if holder in walk(cl, s["strings"], {r}):
                return f"reached only from {r.replace('/', '.')} ({kind})"
    return "reached from no entry point (unused branch)"


def verdict(s, syms):
    """[(kind, sym, soft, holders, guard)] for a jar's symbols: soft = held, and no holder inside Forge's reach."""
    out = []
    for kind, sym in syms:
        hs = holders(s["classes"], kind, sym, s.get("raw"), s.get("rawMeta"))
        soft = bool(hs) and not (hs & s["reach"])
        g = guard(s, sorted(hs)[0]) if soft else ("no class holds it" if not hs else "reachable from " + next(iter(sorted(hs & s["reach"]))).replace("/", "."))
        out.append((kind, sym, soft, sorted(hs), g))
    return out


MOD_METADATA = ("META-INF/mods.toml", "META-INF/neoforge.mods.toml", "mcmod.info", "fabric.mod.json", "quilt.mod.json")
LAUNCHER_SERVICES = ("META-INF/services/cpw.mods.modlauncher.api.ITransformationService",
                     "META-INF/services/cpw.mods.modlauncher.serviceapi.ILaunchPluginService")


def launcher_service(jar_path):
    """The launcher service a jar is, or None: a jar with no mod metadata at all whose only way in is a modlauncher transformation or launch plugin
    service (a 1.16 Mixin bootstrap). It is no mod: Forge never constructs anything of it, and on NeoForge 1.21.1 such a service is an engine part the
    layer does not host (NeoForge ships its own Mixin), so the survey counts it as engine, not as gaps."""
    with zipfile.ZipFile(jar_path) as z:
        names = set(z.namelist())
        if any(m in names for m in MOD_METADATA):
            return None
        for s in LAUNCHER_SERVICES:
            if s in names:
                impl = [l.strip() for l in z.read(s).decode("utf-8", "replace").splitlines() if l.strip() and not l.strip().startswith("#")]
                if impl:
                    return s.rsplit(".", 1)[1] + " " + ", ".join(impl)
    return None


def find(jar, dirs):
    return next((os.path.join(d, jar) for d in dirs if os.path.isfile(os.path.join(d, jar))), None)


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("detail", nargs="+")
    ap.add_argument("--jars", action="append", default=[], help="folder with the surveyed jars (best: the translated ones)")
    ap.add_argument("--meta", action="append", default=[], help="folder with the original jars (fabric.mod.json), when --jars holds translations")
    ap.add_argument("--only", choices=("foreign", "all"), default="foreign", help="foreign: only Fabric-intermediary and pre-1.17 MCP-named rows")
    ap.add_argument("--md", help="write the excluded-jar table as markdown")
    a = ap.parse_args(argv)
    import link_rate_1192 as L
    per = collections.defaultdict(list)
    for p in a.detail:
        for l in open(p, encoding="utf-8"):
            l = l.rstrip("\n")
            if not l:
                continue
            jar, kind, sym = l.split("\t", 2)
            if kind == "refs":
                continue
            c = L.classify(sym)
            if a.only == "foreign" and not (c == "intermediary" or L.is_mcp_named(sym)):
                continue
            if c in ("intermediary", "mc", "layer"):
                per[jar].append((kind, sym))
    rows = []
    for jar, syms in sorted(per.items()):
        path = find(jar, a.jars)
        if not path:
            rows.append((jar, len(syms), 0, "jar not found: not checked (counted as a gap)", []))
            continue
        s = scan(path, find(jar, a.meta))
        v = verdict(s, sorted(set(syms)))
        soft = [x for x in v if x[2]]
        hard = [x for x in v if not x[2]]
        guards = collections.Counter(x[4] for x in soft)
        rows.append((jar, len(v), len(soft), "; ".join(f"{g} ({n})" for g, n in guards.most_common(4)), hard))
    for jar, n, ns, g, hard in rows:
        print(f"{jar}: {ns} of {n} soft" + (f"; hard e.g. {hard[0][1]} ({hard[0][4]})" if hard else "") + (f"; {g}" if g else ""))
    if a.md:
        with open(a.md, "w", encoding="utf-8") as f:
            f.write("| jar | foreign symbols | soft (unreachable on Forge) | guard (holder class reached only from) | still a gap |\n|---|---|---|---|---|\n")
            for jar, n, ns, g, hard in rows:
                f.write(f"| {jar} | {n} | {ns} | {g or '-'} | {len(hard)}" + (f" (e.g. `{hard[0][1]}`, {hard[0][4]})" if hard else "") + " |\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
