#!/usr/bin/env python3
"""Compares two fresh worlds of one seed: what tools/dev/server-scripts/scenarios/world-fingerprint.js wrote in each launch of a suite with
`# fresh-world: yes`, and the order the chunks of 1.12.2 dimensions were populated in (LC_POPULATE_AUDIT=1).

  world_compare.py <fingerprint folder> [<game log of launch 1> <game log of launch 2> ...]      after a run: run-verify/<suite>/fingerprint and
                                                                                         build/devtools/verify-<suite>-gradle.log, -gradle-launch2.log

  world_compare.py record <fingerprint folder> | <metrics.json of a job>      after a run of owed-samegen-control: writes world-control.json next to this file

The game without mods does not make the same world twice either: vanilla's ore veins, trees and boulders reach into the next chunk, and which of two neighbours
is decorated first depends on its worker threads. world-control.json holds what differed there (suite owed-samegen-control); of a dimension it knows, only what
goes beyond that is listed.

A difference is reported and is no failure: the order chunks are populated in may differ between runs, and with it what a generator that reaches into its
neighbours leaves (docs/wiki/World-Generation.md, "Same seed, same place?"). Exit 1 only when a launch wrote no complete file or not the same area.
"""
import json
import os
import re
import sys

ORDER = re.compile(r"populate order: dimension (-?\d+) number \d+ chunk (-?\d+,-?\d+)")
TWICE = re.compile(r"populate audit: dimension (-?\d+) chunk (-?\d+,-?\d+) populated \d+ times")
SHOWN = 12
CONTROL = os.path.join(os.path.dirname(os.path.abspath(__file__)), "world-control.json")
MARGIN = 0.05  # of the chunks: two pairs of worlds without mods do not differ in the same number of them either


def load(path):
    """(areas {dim: text}, blocks {dim: {chunk: {id: count}}}, starts {dim: {(chunk, id): box}}, complete)"""
    areas, blocks, starts, complete = {}, {}, {}, False
    with open(path, encoding="utf-8") as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            if p[0] == "area":
                areas[p[1]] = " ".join(p[2:])
            elif p[0] == "chunk":
                blocks.setdefault(p[1], {})[p[2]] = {k: int(n) for k, _, n in (e.rpartition("=") for e in p[3].split())}
            elif p[0] == "start":
                starts.setdefault(p[1], {})[p[2], p[3]] = p[4]
            elif p[0] == "done":
                complete = True
    return areas, blocks, starts, complete


def pieces(path):
    """{dimension: {"building at box"}} of a world written with LC_FINGERPRINT_VILLAGE=1."""
    out = {}
    with open(path, encoding="utf-8") as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            if p[0] == "piece" and len(p) == 6:
                out.setdefault(p[1], set()).add("%s at %s" % (p[4], p[5]))
    return out


def some(items):
    items = list(items)
    return ", ".join(items[:SHOWN]) + (", ... (%d)" % len(items) if len(items) > SHOWN else "")


def orders(log):
    """{dimension: chunks in the order they were populated}"""
    out = {}
    for dim, chunk in ORDER.findall(log):
        out.setdefault(dim, []).append(chunk)
    return out


def control():
    """What differs between two worlds without mods, {dim: {"chunks", "differ", "blocks"}}; None when nobody recorded it."""
    if not os.path.isfile(CONTROL):
        return None
    with open(CONTROL, encoding="utf-8") as f:
        return json.load(f)


def measure(folder):
    """The first two worlds of a folder in the form control() has: chunks in both, how many differ, and the kinds of blocks that differ in any."""
    (_, one, _, _), (_, two, _, _) = (load(os.path.join(folder, "%d.txt" % n)) for n in (1, 2))
    out = {}
    for dim in one:
        both = [c for c in one[dim] if c in two.get(dim, {})]
        differ = [c for c in both if one[dim][c] != two[dim][c]]
        kinds = {k for c in differ for k in set(one[dim][c]) | set(two[dim][c]) if one[dim][c].get(k, 0) != two[dim][c].get(k, 0)}
        out[dim] = {"chunks": len(both), "differ": len(differ), "blocks": sorted(kinds)}
    return out


def record(path):
    """Writes world-control.json from a fingerprint folder or from the metrics.json a job published."""
    if os.path.isdir(path):
        found = measure(path)
    else:
        with open(path, encoding="utf-8") as f:
            found = json.load(f)["world"]
    with open(CONTROL, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(found, indent=1, sort_keys=True) + "\n")
    return found


def beyond(known, both, differ, a, b, head):
    """(line about the number of chunks, the chunks that hold another number of a block that never differed without mods)."""
    more = len(differ) / max(1, len(both)) - known["differ"] / max(1, known["chunks"])
    line = "%s: %d of %d chunks hold other blocks, without mods %d of %d: %s" % (
        head, len(differ), len(both), known["differ"], known["chunks"], "MORE than the game's own" if more > MARGIN else "no more than the game's own")
    usual = set(known["blocks"])
    return line, [c for c in differ if any(a[c].get(k, 0) != b[c].get(k, 0) for k in (set(a[c]) | set(b[c])) - usual)]


def compare_blocks(dim, one, two, head, known=None):
    """Lines about one dimension: chunks with other counts, the blocks that differ, structure starts. known: what differs there without mods."""
    (_, a, sa, _), (_, b, sb, _) = one, two
    a, b, sa, sb = a.get(dim, {}), b.get(dim, {}), sa.get(dim, {}), sb.get(dim, {})
    both = [c for c in a if c in b]
    differ = [c for c in both if a[c] != b[c]]
    total = lambda chunks: {k: sum(c.get(k, 0) for c in chunks) for k in sorted({k for c in chunks for k in c})}
    ta, tb = total([a[c] for c in both]), total([b[c] for c in both])
    ids = {k for c in differ for k in set(a[c]) | set(b[c]) if a[c].get(k, 0) != b[c].get(k, 0)}
    # blocks of mods first: their places are what players see move
    ranked = sorted(ids, key=lambda k: (k.startswith("minecraft:"), -abs(ta.get(k, 0) - tb.get(k, 0)), k))
    if known:
        line, own = beyond(known, both, differ, a, b, head)
        ranked = [k for k in ranked if k not in known["blocks"]]
        out = [line, "%s: %d chunks differ in blocks that never do without mods%s" % (head, len(own), "" if not own else ": " + some(own))]
    else:
        out = ["%s: %d of %d chunks hold other blocks%s" % (head, len(differ), len(both), "" if not differ else ": " + some(differ))]
    if ranked:
        out.append("%s: blocks %s" % (head, some("%s %d -> %d" % (k, ta.get(k, 0), tb.get(k, 0)) for k in ranked)))
    mods = lambda chunks: {c for c in both if any(not k.startswith("minecraft:") for k in chunks[c])}
    if mods(a) != mods(b):
        out.append("%s: chunks with blocks of mods in one world only: %s" % (head, some(sorted(mods(a) ^ mods(b)))))
    moved = sorted(k for k in set(sa) | set(sb) if sa.get(k) != sb.get(k))
    out.append("%s: %d structure starts%s" % (head, len(sa), ", the same" if not moved else "; other: " + some("%s at %s" % (s, c) for c, s in moved)))
    return out


def compare(folder, launches, logs=(), without_mods=None):
    """(problems, lines): each launch after the first against the first; without_mods: control()."""
    problems, lines, worlds = [], [], []
    for n in range(1, launches + 1):
        path = os.path.join(folder, "%d.txt" % n)
        world = load(path) if os.path.isfile(path) else None
        if world is None or not world[3] or not world[0]:
            problems.append("launch %d wrote no complete world fingerprint" % n)
        worlds.append(world)
    if problems:
        return problems, lines
    first = worlds[0]
    for n, world in enumerate(worlds[1:], 2):
        if world[0] != first[0]:
            problems.append("launch %d wrote another area: %s, launch 1 %s" % (n, world[0], first[0]))
            continue
        for dim in first[0]:
            head = dim if launches == 2 else "%s, launch %d" % (dim, n)
            if set(first[1].get(dim, {})) != set(world[1].get(dim, {})):
                problems.append("%s: not the same chunks were finished" % head)
            lines += compare_blocks(dim, first, world, head, (without_mods or {}).get(dim))
            a, b = (pieces(os.path.join(folder, "%d.txt" % k)).get(dim, set()) for k in (1, n))
            if a or b:
                lines.append("%s: %d village buildings and streets%s" % (head, len(a), ", the same" if a == b else "; other: " + some(sorted(a ^ b))))
    read = [orders(log) for log in logs]
    for n, other in enumerate(read[1:], 2):
        for dim in sorted(set(read[0]) | set(other), key=int):
            a, b = read[0].get(dim, []), other.get(dim, [])
            at = next((i for i, (x, y) in enumerate(zip(a, b)) if x != y), min(len(a), len(b)))
            lines.append("populate order of 1.12.2 dimension %s: %s" % (dim, "the same, %d chunks" % len(a) if a == b else "%d and %d chunks, the first %d in the same order, %d in one run only"
                                                                    % (len(a), len(b), at, len(set(a) ^ set(b)))))
    twice = ["launch %d, dimension %s, %s" % (n, d, c) for n, log in enumerate(logs, 1) for d, c in dict.fromkeys(TWICE.findall(log))]
    if twice:
        lines.append("chunks populated more than once: " + some(twice))
    return problems, lines


def main(argv):
    if len(argv) < 2:
        sys.stderr.write(__doc__)
        return 2
    if argv[1] == "record" and len(argv) == 3:
        for dim, m in sorted(record(argv[2]).items()):
            print("%s: %d of %d chunks, %d kinds of blocks" % (dim, m["differ"], m["chunks"], len(m["blocks"])))
        return 0
    logs = []
    for path in argv[2:]:
        with open(path, encoding="utf-8", errors="replace") as f:
            logs.append(f.read())
    problems, lines = compare(argv[1], max(2, len(logs)), logs, control())
    print("\n".join(["PROBLEM: " + p for p in problems] + lines))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
