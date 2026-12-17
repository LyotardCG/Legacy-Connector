#!/usr/bin/env python3
"""Phase timeline of one graphical test run (runScreenshotTest / quick-shots.sh / pack-shots.sh) from its game log.

usage: shot_timeline.py <latest.log or .log.gz> [--json out.json]

Prints wall time from the first log line to: mod loading (first resource reload), the title screen, the world (create-world screen or
saved world opened, data packs loaded, spawn ready, player in), the first and last screenshot, and the end; then the time per shot kind
(the gap before each shot, grouped by the name prefix: blocks_, items_, terrain_...) and the known slow spots: a resource reload rolled
back after an error (a second full reload), recipe parse errors (and the time they took), translation cache hits and misses.
"""
import gzip, json, re, sys
from collections import OrderedDict, defaultdict

TS = re.compile(r'^\[(\d+)(\w{3})(\d{4}) (\d+):(\d+):(\d+)\.(\d+)\]')


def seconds(m):
    return int(m[4]) * 3600 + int(m[5]) * 60 + int(m[6]) + int(m[7]) / 1000.0


def read(path):
    opener = gzip.open if path.endswith(".gz") else open
    with opener(path, "rt", encoding="utf-8", errors="replace") as f:
        return f.read().splitlines()


MARKS = [
    # (key, label, regex); the first match counts
    ("jvm", "JVM up (mixin init)", r"\[mixin/\]: (Compatibility level|SpongePowered MIXIN)"),
    ("reload1", "first resource reload starts (mods constructed)", r"ReloadableResourceManager/\]: Reloading ResourceManager"),
    ("title", "title screen (test begins)", r"LegacyConnector/Screenshots/\]: (Creating the screenshot world|Opening the existing world|Connecting the screenshot client|Title screen is)"),
    ("datapack", "data packs loaded (recipes)", r"RecipeManager/\]: Loaded \d+ recipes"),
    ("server", "integrated server starts", r"Starting integrated minecraft server"),
    ("spawn", "spawn area ready", r"LoggerChunkProgressListener/\]: Time elapsed"),
    ("joined", "player joined", r"\]: \w+\[local:E:[0-9a-f]+\] logged in|joined the game"),
    ("shot1", "first screenshot", r"LegacyConnector/Screenshots/\]: Screenshot \S+\.png"),
    ("finished", "test finished", r"Screenshot test finished"),
]


def main():
    args = sys.argv[1:]
    if not args:
        print(__doc__)
        return 2
    out_json = None
    if "--json" in args:
        i = args.index("--json")
        out_json = args[i + 1]
        del args[i:i + 2]
    lines = read(args[0])
    start = None
    day_offset = 0
    last_t = None
    found = OrderedDict()
    shots = []
    rollback = []
    recipe_errors = defaultdict(int)
    recipe_err_time = 0.0
    prev_recipe_t = None
    cache = defaultdict(int)
    rx = [(k, lbl, re.compile(r)) for k, lbl, r in MARKS]
    prev_t = None
    for line in lines:
        m = TS.match(line)
        if not m:
            continue
        t = seconds(m)
        if last_t is not None and t + day_offset < last_t - 3600:
            day_offset += 86400  # past midnight
        t += day_offset
        last_t = t
        if start is None:
            start = t
        for k, lbl, r in rx:
            if k not in found and r.search(line):
                found[k] = t
        if "LegacyConnector/Screenshots/]: Screenshot " in line and line.rstrip().endswith(".png"):
            name = line.rsplit(" ", 1)[1][:-4]
            shots.append((t, name))
        if "Caught error loading resourcepacks" in line:
            rollback.append(t)
        if "Parsing error loading recipe" in line:
            kind = "StackOverflowError" if "StackOverflowError" in line else "other"
            recipe_errors[kind] += 1
            if prev_recipe_t is not None and kind == "StackOverflowError":
                recipe_err_time += t - prev_recipe_t
            prev_recipe_t = t
        elif prev_recipe_t is not None and "RecipeManager" not in line:
            pass
        cm = re.search(r"Legacy Connector: translated \S+ .* in (\d+) ms", line)
        if cm:
            # a cached jar is reported with 0 ms; a real translation with its time
            if int(cm[1]) == 0:
                cache["cached"] += 1
            else:
                cache["translated"] += 1
                cache["translateMs"] += int(cm[1])
        if "taken from the shared cache" in line:
            cache["sharedHits"] += 1
        if "published to the shared cache" in line:
            cache["published"] += 1
        prev_t = t
    if start is None:
        print("no timestamps in", args[0])
        return 1
    end = last_t
    print("log:", args[0])
    print("%-48s %8s %8s" % ("phase", "at (s)", "delta"))
    prev = start
    for k, lbl, _ in MARKS:
        if k in found:
            print("%-48s %8.1f %8.1f" % (lbl, found[k] - start, found[k] - prev))
            prev = found[k]
    print("%-48s %8.1f" % ("last log line", end - start))
    kinds = defaultdict(list)
    for i, (t, name) in enumerate(shots):
        before = shots[i - 1][0] if i else found.get("title", start)
        kind = re.sub(r"_\d+$", "", name.split("_")[0]) if "_" in name else name
        kinds[kind].append(t - before)
    if shots:
        print("\nshots: %d in %.1f s (first to last)" % (len(shots), shots[-1][0] - shots[0][0]))
        for kind, gaps in kinds.items():
            print("  %-12s %4d  avg %5.2f s  max %6.2f s" % (kind, len(gaps), sum(gaps) / len(gaps), max(gaps)))
    if rollback:
        print("\nresource reload rolled back after an error at %s s: a second full resource reload follows" % ", ".join("%.1f" % (r - start) for r in rollback))
    if recipe_errors:
        print("recipe parse errors: %s; StackOverflowError ones took about %.0f s" % (dict(recipe_errors), recipe_err_time))
    if cache:
        print("translation: %d jar(s) translated (%.1f s of translation threads), %d reported from the cache, %d taken from the shared cache, %d published to it"
              % (cache["translated"], cache["translateMs"] / 1000.0, cache["cached"], cache["sharedHits"], cache["published"]))
    if out_json:
        with open(out_json, "w", encoding="utf-8") as f:
            json.dump({"phases": {k: found[k] - start for k in found}, "end": end - start, "shots": len(shots),
                       "shotKinds": {k: [len(v), sum(v)] for k, v in kinds.items()}, "rollbacks": len(rollback),
                       "recipeErrors": recipe_errors, "recipeStackOverflowSeconds": recipe_err_time, "cache": cache}, f, indent=1)
    return 0


if __name__ == "__main__":
    sys.exit(main())
