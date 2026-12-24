#!/usr/bin/env python3
"""Candidate Forge class moves between two Forge versions, for a forward stage's forge-classes.tsv (docs/wiki/Legacy-1.18.2.md).

usage: forge_class_moves.py <old forge_api_index.tsv> <new forge_api_index.tsv> [--stage-dir DIR]

Reads two indexes written by tools/compat/forge_api_index.py (Forge universal, fmlcore, javafmllanguage, fmlloader, eventbus of each version; the jars
are read at development time and never committed) and pairs every class of the old version that the new one lacks with a class of the new version:
  1. the same name with the 1.19 "world" to "level" renames applied (package event/world -> event/level, WorldEvent -> LevelEvent,
     EntityJoinWorldEvent -> EntityJoinLevelEvent, WorldTickEvent -> LevelTickEvent ...), when that class exists;
  2. the unique class of the same simple name (outer and nested names) among the classes the new version added.
Everything else is printed as "gone" (the work list). With --stage-dir the generated rows are merged into DIR/forge-classes.tsv: rows marked "hand"
are kept and win over generated rows of the same old name; generated rows ("gen") are replaced on every run.
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import argparse
import pathlib
import re

HEADER = ("# Forge class renames and moves of this stage (old Forge name TAB newer Forge name TAB provenance), applied to a jar's Forge classes before the\n"
          "# 1.20.1 Forge-to-NeoForge renames; composed over the stage chain (a name an earlier stage produces is renamed again by a later one). gen = emitted\n"
          "# by tools/dev/forge_class_moves.py (replaced on every run), hand = curated (wins over gen for the same old name). An identity row cancels a\n"
          "# generated one.\n")


def classes(path):
    return set(index(path)[0])


def index(path):
    """class -> super, class -> interfaces, class -> {(kind, name, desc)} of the public and protected members."""
    supers, members = {}, {}
    for line in open(path, encoding="utf-8"):
        c = line.rstrip("\n").split("\t")
        if c[0] == "class":
            supers[c[1]] = [c[2]] + [i for i in (c[3].split(",") if len(c) > 3 and c[3] else [])]
            members.setdefault(c[1], set())
        elif c[0] in ("m", "f") and len(c) >= 4:
            members.setdefault(c[1], set()).add((c[0], c[2], c[3]))
    return supers, members


def map_desc(desc, moves):
    return re.sub(r"L([^;]+);", lambda m: "L" + moves.get(m.group(1), m.group(1)) + ";", desc)


def member_renames(old_idx, new_idx, moves):
    """(owner, kind, name, desc, newName): a member the old class has and its counterpart lacks, paired with the one member of the same kind and
    descriptor (class names mapped through the moves) that the counterpart added; the old owner's Forge subclasses that inherit it get the row too."""
    old_sup, old_mem = old_idx
    new_sup, new_mem = new_idx
    rows = []
    for owner, mem in sorted(old_mem.items()):
        target = moves.get(owner, owner)
        if target not in new_mem:
            continue
        now = new_mem[target]
        # SRG ids (m_123_) of Minecraft methods a Forge class overrides are the SRG table's business, not a Forge rename
        gone = [(k, n, d) for k, n, d in mem if (k, n, map_desc(d, moves)) not in now and n not in ("<init>", "<clinit>") and not re.fullmatch(r"[mf]_\d+_", n)]
        added = [(k, n, d) for k, n, d in now if not any(n == n0 and k == k0 for k0, n0, _ in mem)]
        for k, n, d in gone:
            want = map_desc(d, moves)
            if k == "f":
                same = [a for a in added if a[0] == "f" and a[2] == want]
            else:
                same = [a for a in added if a[0] == "m" and a[2] == want]
            names = {a[1] for a in same}
            if len(names) == 1:
                rows.append((owner, k, n, d, names.pop()))
    # inherited: every old Forge class below the owner that does not declare the member itself
    children = {}
    for c, sups in old_sup.items():
        for s in sups:
            children.setdefault(s, []).append(c)
    out = list(rows)
    for owner, k, n, d, new in rows:
        todo, seen = list(children.get(owner, [])), set()
        while todo:
            c = todo.pop()
            if c in seen:
                continue
            seen.add(c)
            if (k, n, d) in old_mem.get(c, set()):
                continue
            out.append((c, k, n, d, new))
            todo += children.get(c, [])
    return sorted(set(out))


def world_to_level(name):
    n = name.replace("/event/world/", "/event/level/")
    n = re.sub(r"World(?=[A-Z$]|Event|$)", "Level", n)
    return n


def pair(old, new):
    gone = sorted(old - new)
    added = new - old
    by_simple = {}
    for c in added:
        by_simple.setdefault(c.rsplit("/", 1)[-1], []).append(c)
    rows, left = [], []
    for c in gone:
        w = world_to_level(c)
        if w != c and w in new:
            rows.append((c, w, "world to level"))
            continue
        cand = by_simple.get(c.rsplit("/", 1)[-1], [])
        if len(cand) == 1:
            rows.append((c, cand[0], "unique simple name"))
            continue
        left.append(c)
    return rows, left


def merge(path, rows):
    hand = []
    if path.exists():
        for line in open(path, encoding="utf-8"):
            line = line.rstrip("\n")
            if not line.strip() or line.startswith("#"):
                continue
            c = line.split("\t")
            if c[-1] != "gen":
                hand.append(c if c[-1] == "hand" else c + ["hand"])
    keys = {c[0] for c in hand}
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(HEADER)
        for c in hand:
            f.write("\t".join(c) + "\n")
        for o, n, _ in rows:
            if o not in keys:
                f.write(f"{o}\t{n}\tgen\n")
    return len(hand), sum(1 for o, _, _ in rows if o not in keys)


def main():
    p = argparse.ArgumentParser()
    p.add_argument("old")
    p.add_argument("new")
    p.add_argument("--stage-dir")
    a = p.parse_args()
    old_idx, new_idx = index(a.old), index(a.new)
    rows, left = pair(set(old_idx[0]), set(new_idx[0]))
    for o, n, why in rows:
        print(f"move\t{o}\t{n}\t{why}")
    for c in left:
        print(f"gone\t{c}")
    moves = {o: n for o, n, _ in rows}
    mrows = member_renames(old_idx, new_idx, moves)
    for o, k, n, d, nn in mrows:
        print(f"member\t{o}\t{n}\t{d}\t{nn}")
    if a.stage_dir:
        h, g = merge(pathlib.Path(a.stage_dir) / "forge-classes.tsv", rows)
        print(f"# forge-classes.tsv: {h} hand + {g} generated rows; {len(left)} classes gone without a candidate")
        h, g = merge_members(pathlib.Path(a.stage_dir) / "forge-members.tsv", mrows)
        print(f"# forge-members.tsv: {h} hand + {g} generated rows")


MEMBERS_HEADER = ("# Forge members this stage renamed: original-owner TAB name(descriptor) TAB new name TAB provenance (fields: name only, any descriptor);\n"
                  "# columns as forward/1.20.1/forge-members.tsv. Owner and descriptor in the jar's own names; inherited calls name the subclass, so the\n"
                  "# generator also writes a row per Forge subclass. gen = tools/dev/forge_class_moves.py (replaced on every run), hand = curated (wins).\n")


def merge_members(path, mrows):
    hand = []
    if path.exists():
        for line in open(path, encoding="utf-8"):
            line = line.rstrip("\n")
            if not line.strip() or line.startswith("#"):
                continue
            c = line.split("\t")
            if c[-1] != "gen":
                hand.append(c if c[-1] == "hand" else c + ["hand"])
    keys = {(c[0], c[1]) for c in hand}
    n = 0
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(MEMBERS_HEADER)
        for c in hand:
            f.write("\t".join(c) + "\n")
        for o, k, name, d, new in mrows:
            key = (o, name if k == "f" else name + d)
            if key in keys:
                continue
            keys.add(key)
            f.write(f"{key[0]}\t{key[1]}\t{new}\tgen\n")
            n += 1
    return len(hand), n


if __name__ == "__main__":
    main()
