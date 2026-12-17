#!/usr/bin/env python3
"""Writes regression suites (tools/dev/verify/suites/<prefix>-NN.txt) for the mods of a pack folder.

usage: pack_suites.py <mods dir> <version> <prefix> [--size 10] [--dry]

Each jar's mod ids come from its mcmod.info (and the modid of its @Mod classes); its required dependencies from mcmod.info
("requiredMods", "dependencies") and the @Mod dependencies strings ("required-after:x", "required-before:x", "required:x").
Mods are packed into suites of about --size jars; a mod always travels with every jar it requires (transitively), so each
suite loads on its own. Jar file names are the fragments (brackets, which the picker reads as wildcards, become *).
"""
import json
import re
import sys
import zipfile
from pathlib import Path

DEP = re.compile(rb"required(?:-after|-before)?:([A-Za-z0-9_\-.]+)")
SKIP_IDS = {"forge", "minecraft", "fml", "mcp", "forgemultipartcbe"}


def read_jar(path):
    ids, deps = set(), set()
    try:
        with zipfile.ZipFile(path) as z:
            names = z.namelist()
            if "mcmod.info" in names:
                try:
                    raw = z.read("mcmod.info").decode("utf-8", "replace")
                    data = json.loads(raw, strict=False)
                    mods = data.get("modList", []) if isinstance(data, dict) else data
                    for m in mods if isinstance(mods, list) else []:
                        if not isinstance(m, dict):
                            continue
                        if m.get("modid"):
                            ids.add(str(m["modid"]).lower())
                        for key in ("requiredMods", "dependencies"):
                            for d in m.get(key) or []:
                                d = str(d).split("@")[0].strip().lower()
                                if d:
                                    deps.add(d)
                except (ValueError, KeyError):
                    pass
            for n in names:
                if not n.endswith(".class"):
                    continue
                b = z.read(n)
                if b"Lnet/minecraftforge/fml/common/Mod;" not in b:
                    continue
                for d in DEP.findall(b):
                    deps.add(d.decode().split("@")[0].lower())
    except (zipfile.BadZipFile, OSError):
        pass
    return ids, deps - SKIP_IDS


def class_names(path):
    try:
        with zipfile.ZipFile(path) as z:
            return [n[:-6] for n in z.namelist() if n.endswith(".class")]
    except (zipfile.BadZipFile, OSError):
        return []


SOFT = re.compile(rb"(?<![-\w])(?:after|before):([A-Za-z0-9_\-.]+)")


def soft_deps(path):
    """the mod ids a jar's @Mod annotation orders itself against without requiring them (after:refinedstorage)"""
    out = set()
    try:
        with zipfile.ZipFile(path) as z:
            for n in z.namelist():
                if n.endswith(".class"):
                    b = z.read(n)
                    if b"Lnet/minecraftforge/fml/common/Mod;" in b:
                        out.update(d.decode().split("@")[0].lower() for d in SOFT.findall(b))
    except (zipfile.BadZipFile, OSError):
        pass
    return out - SKIP_IDS


def package_roots(name):
    parts = name.split("/")
    return "/".join(parts[:3 if len(parts) > 3 else 2]) + "/" if len(parts) > 2 else None


def library_users(jars, libraries, candidates=None):
    """jar name -> the jars it needs: any of `libraries` (id-less library jars) whose packages its classes name, and any of its own
    `candidates` (jar name -> jar names: mods it names as a load-order dependency) whose packages its @Mod class names (the mod's main
    class cannot load without them; references elsewhere are usually optional plugins that load only beside that mod). Packages count
    three levels deep; a library's only when that jar alone defines them (a load-order dependency is known by its mod id: forks share packages)."""
    candidates = candidates or {}
    roots = {}
    for p in jars:
        for c in class_names(p):
            r = package_roots(c)
            if r:
                roots.setdefault(r, set()).add(p.name)
    by_jar, all_roots = {}, {}
    for r, o in roots.items():
        for owner in o:
            all_roots.setdefault(owner, []).append(r)
        if len(o) == 1:
            by_jar.setdefault(next(iter(o)), []).append(r)
    users = {}
    for p in jars:
        libs = [(r.encode(), t) for t in set(libraries) - {p.name} for r in by_jar.get(t, ())]
        soft = [(r.encode(), t) for t in set(candidates.get(p.name, ())) - {p.name} for r in all_roots.get(t, ())]
        if not libs and not soft:
            continue
        try:
            with zipfile.ZipFile(p) as z:
                for n in z.namelist():
                    if not n.endswith(".class"):
                        continue
                    b = z.read(n)
                    for r, t in libs:
                        if r in b:
                            users.setdefault(p.name, set()).add(t)
                    if soft and b"Lnet/minecraftforge/fml/common/Mod;" in b:
                        for r, t in soft:
                            if r in b:
                                users.setdefault(p.name, set()).add(t)
        except (zipfile.BadZipFile, OSError):
            pass
    return users


def main(argv):
    if len(argv) < 3:
        print(__doc__)
        return 2
    mods_dir, version, prefix = Path(argv[0]), argv[1], argv[2]
    size = int(argv[argv.index("--size") + 1]) if "--size" in argv else 10
    dry = "--dry" in argv
    jars = sorted(p for p in mods_dir.glob("*.jar"))
    # the picker labels a jar by a version in its name: a jar whose name reads as another version cannot be picked for this one
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    import picker
    clash = [p for p in jars if picker.NAME_TOKEN.search(p.name) and picker.infer(str(Path(version) / p.name)) != version]
    for p in clash:
        print(f"left out (name reads as another Minecraft version): {p.name}", file=sys.stderr)
    jars = [p for p in jars if p not in clash]
    info = {p.name: read_jar(p) for p in jars}
    owner = {}
    for name, (ids, _) in info.items():
        for i in ids:
            owner.setdefault(i, name)

    # a mod id no mcmod.info names (a library whose id is only in its @Mod annotation, TBone): the jar whose name starts with it
    def norm(s):
        return re.sub(r"[^a-z0-9]", "", s.lower())

    for _, deps in info.values():
        for d in deps:
            if d not in owner:
                hits = [n for n in info if norm(n).startswith(norm(d))]
                if len(hits) == 1:
                    owner[d] = hits[0]

    # a library jar without any mod id (librikka) is declared nowhere, and a mod named only as a load-order dependency (after:refinedstorage)
    # may still be built on (RebornStorage's nodes implement its API): a jar whose classes name such a jar's packages needs it
    soft = {p.name: {owner[d] for d in soft_deps(p) if d in owner} for p in jars}
    libs = library_users(jars, {p.name for p in jars if not info[p.name][0]}, soft)

    def closure(name, seen=None):
        seen = seen if seen is not None else set()
        if name in seen:
            return seen
        seen.add(name)
        for d in info[name][1]:
            if d in owner and owner[d] != name:
                closure(owner[d], seen)
        for lib in libs.get(name, ()):
            closure(lib, seen)
        return seen

    suites, current, placed = [], [], set()
    for name in sorted(info, key=lambda n: (len(closure(n)), n.lower())):
        if name in placed:
            continue
        group = [j for j in sorted(closure(name)) if j not in current]
        if current and len(current) + len(group) > size:
            suites.append(current)
            current = [j for j in sorted(closure(name))]
        else:
            current += group
        placed.update(closure(name))
    if current:
        suites.append(current)

    out = Path(__file__).resolve().parent / "suites"
    for i, suite in enumerate(suites, 1):
        name = f"{prefix}-{i:02d}"
        lines = [f"# {prefix}: generated by tools/dev/verify/pack_suites.py from a pack's mods folder (a mod with the jars it requires)"]
        lines += [version + " " + re.sub(r"[\[\]]", "*", j) for j in suite]
        if dry:
            print(name, len(suite))
        else:
            (out / f"{name}.txt").write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    print(f"{len(suites)} suites, {len(jars)} jars", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
