"""Adds the dimensions, biomes (and on request blocks/items) of a run's mods to the name mapping lists (docs/wiki/Name-Mappings.md).

    1. dump a pack (or one new mod jar with its dependencies) on a headless server:
         ./gradlew runServerSubTest -PsubTestDir=<run dir> -PselfTests=false -PserverTickScriptFrom=40 \
             -PserverTickScript=$PWD/tools/dev/server-scripts/scenarios/dump-names.js [-PsysProps=names.mods=<modid,...>]
    2. python tools/dev/names_add.py <run dir>/logs/latest.log [--kinds dimension,biome] [--mods a,b]
       [--compat <modid> --kinds block-item --from display]

Entries already listed (same mod and key) are kept as they are: the lists are reviewed data, a dump only adds what is missing. The name
added is the one the layer uses now (so adding an entry changes nothing until someone renames it), except for an unnamed dimension
(legacyconnector:dim/<id>) or effect (<mod>:legacy_potion_<id>), which gets its display name. --from display names blocks/items after their English display names
instead (a first draft for a mod with unreadable registry names, to review by hand). --compat <modid> writes a mod-specific list
(compat/<modid>-<kind>.tsv, added to compat/index.txt) instead of the shared one. --sort only sorts the lists in place.
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import argparse
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import names_list as nl  # noqa: E402

HEADERS = {
    "dimension": "# Shipped names of legacy mod dimensions (core/NameMappings, docs/wiki/Name-Mappings.md): modid<TAB>dimension id<TAB>name.",
    "biome": "# Shipped names of legacy mod biomes (core/NameMappings, docs/wiki/Name-Mappings.md): modid<TAB>biome id (or name)<TAB>name.",
    "effect": "# Names of legacy potion effects (core/NameMappings, docs/wiki/Name-Mappings.md): modid<TAB>potion id<TAB>name.",
    "block-item": "# Names of legacy blocks and items (core/NameMappings, docs/wiki/Name-Mappings.md): modid<TAB>derived id path<TAB>name.",
}


def dump(log, kinds, mods):
    out = []
    for line in open(log, encoding="utf-8", errors="replace"):
        i = line.find("NAMES\t")
        if i < 0:
            continue
        cols = line[i:].rstrip("\r\n").split("\t")
        if len(cols) < 5 or cols[1] not in kinds or (mods and cols[2] not in mods):
            continue
        out.append(cols[1:] + [""] * (6 - len(cols)))
    return out


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("log", nargs="?")
    ap.add_argument("--kinds", default="dimension,biome,effect")
    ap.add_argument("--mods", default="")
    ap.add_argument("--compat", default="")
    ap.add_argument("--from", dest="source", choices=("current", "display"), default="current")
    ap.add_argument("--sort", action="store_true")
    a = ap.parse_args()
    if a.sort or not a.log:
        for kind in nl.KINDS:
            for f in nl.list_files(kind):
                if f.exists():
                    h, rows = nl.read(f)
                    nl.write(f, h, rows)
        print("sorted")
        return 0
    kinds = [k for k in a.kinds.split(",") if k]
    mods = {m.lower() for m in a.mods.split(",") if m}
    added = {}
    for kind in kinds:
        target = nl.COMPAT / f"{a.compat}-{kind}.tsv" if a.compat else nl.NAMES / f"{kind}.tsv"
        header, rows = nl.read(target)
        if not header:
            header = [HEADERS[kind] + " Sorted; tools/dev/check_name_lists.py checks it."]
        known = set()
        for f in nl.list_files(kind) + [target]:
            known |= {(r[0], r[1].lower()) for r in nl.read(f)[1] if len(r) >= 2}
        taken = {(r[0], r[2]) for f in nl.list_files(kind) + [target] for r in nl.read(f)[1] if len(r) >= 3}
        n = 0
        for _, mod, key, current, display in [e[:5] for e in dump(a.log, {kind}, mods)]:
            if a.compat and mod != a.compat:
                continue
            if (mod, key.lower()) in known:
                continue
            name = current
            if (kind == "dimension" and current.startswith("dim/")) or (kind == "effect" and current.startswith("legacy_potion_")):
                name = nl.normalize(display) or ""
            elif a.source == "display" and display:
                name = nl.normalize(display) or current
            if not name or not nl.NAME_RE.fullmatch(name) or (kind == "dimension" and name.startswith("dim_")):
                print(f"skipped {kind} {mod} {key}: no usable name ({current!r}, {display!r})")
                continue
            if (mod, name) in taken:
                print(f"skipped {kind} {mod} {key}: {mod}:{name} is taken")
                continue
            rows.append([mod, key.lower(), name])
            known.add((mod, key.lower()))
            taken.add((mod, name))
            n += 1
        if n:
            nl.write(target, header, rows)
            if a.compat:
                index = nl.COMPAT / "index.txt"
                lines = index.read_text(encoding="utf-8").splitlines() if index.exists() else [
                    "# Mod-specific name mapping lists (core/NameMappings): one file name per line, <modid>-<kind>.tsv. Each serves one mod;"
                    " delete the file and its line to drop it."]
                if target.name not in lines:
                    lines.append(target.name)
                    index.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
        added[kind] = n
    print("added: " + ", ".join(f"{k} {v}" for k, v in added.items()))
    return 0


if __name__ == "__main__":
    sys.exit(main())
