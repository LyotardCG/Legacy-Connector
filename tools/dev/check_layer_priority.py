#!/usr/bin/env python3
"""Layer injectors into game methods that a legacy mod's mixin overwrites.

Mixin refuses an injection into a method another mixin merged (an @Overwrite) when the merging mixin's priority is the same or higher
("cannot inject into ... merged by ... with priority N"), and that stops the game when the target class loads. The layer's own mixins
mostly run at the default priority (1000), as do mods' mixins, so a layer injector into a vanilla method that a legacy mod overwrites crashes
the game with that mod. This lists every such pair: the layer's mixins (src/main/resources/legacyconnector*.mixins.json, compiled classes
from build/classes/java/main; run ./gradlew compileJava first) against the @Overwrite methods of the translated legacy jars given (the
translation cache of a pack run: <run dir>/.legacyconnector/cache, or single jars). A layer injector clears a hit with a priority above the
mod's; where the mod's body leaves nothing to inject into, the injector must not be required (require = 0).

Without arguments (what `./gradlew check` runs) it reads the overwrites recorded in tools/dev/legacy-overwrites.tsv, so it needs no jars;
--snapshot adds the overwrites of the given caches to that file (a fresh pack run's cache: rows are only added, never dropped).

Run: py -3 tools/dev/check_layer_priority.py [--report] [--snapshot] [<cache dir or translated jar> ...]   (exit 1 when a pair is found)
"""
import glob, json, os, sys, zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from host_symbol_diff import parse  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;"
OVERWRITE = "Lorg/spongepowered/asm/mixin/Overwrite;"
INJECTORS = {
    "Lorg/spongepowered/asm/mixin/injection/Inject;", "Lorg/spongepowered/asm/mixin/injection/Redirect;",
    "Lorg/spongepowered/asm/mixin/injection/ModifyArg;", "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;",
    "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;", "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;",
    "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", "Lcom/llamalad7/mixinextras/injector/wrapmethod/WrapMethod;",
    "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;", "Lcom/llamalad7/mixinextras/injector/ModifyReturnValue;",
    "Lcom/llamalad7/mixinextras/injector/WrapWithCondition;", "Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;",
    "Lcom/llamalad7/mixinextras/injector/ModifyReceiver;",
}


def annots(info, key=None):
    if key is None:
        return info["annots"]
    return info["mannots"].get(key, [])


def mixin_targets(info):
    """(targets, priority or None) of a mixin class, or None when it is not one."""
    for a in annots(info):
        if a["type"] != MIXIN:
            continue
        v = a["v"]
        out = []
        for c in v.get("value", []) or []:
            if isinstance(c, str) and c.startswith("class:L"):
                out.append(c[7:-1])
        for t in v.get("targets", []) or []:
            out.append(t.replace(".", "/"))
        pr = v.get("priority")
        return out, (pr if isinstance(pr, int) else None)
    return None


def selector(sel):
    """(name, desc or None) of a method selector such as 'name', 'name(I)V' or 'Lowner;name(I)V'."""
    s = sel
    if s.startswith("L") and ";" in s:
        s = s[s.index(";") + 1:]
    if "(" in s:
        return s[:s.index("(")], s[s.index("("):]
    return s, None


def configs(names):
    """(package, default priority, class names) of the mixin configs in a jar or folder."""
    out = []
    for name, data in names:
        try:
            j = json.loads(data)
        except Exception:
            continue
        if not isinstance(j, dict) or "package" not in j:
            continue
        pkg = j["package"].replace(".", "/")
        classes = []
        for k in ("mixins", "client", "server"):
            classes += [c.replace(".", "/") for c in (j.get(k) or []) if isinstance(c, str)]
        out.append((pkg, int(j.get("priority", 1000)), classes))
    return out


def layer_injectors():
    base = os.path.join(ROOT, "build", "classes", "java", "main")
    files = [(f, open(f, encoding="utf-8").read()) for f in sorted(glob.glob(os.path.join(ROOT, "src/main/resources/legacyconnector*.mixins.json")))]
    out = []
    for pkg, prio, classes in configs(files):
        for c in classes:
            path = os.path.join(base, pkg, c + ".class")
            if not os.path.exists(path):
                continue
            info = parse(open(path, "rb").read(), with_refs=False, with_annots=True)
            mt = mixin_targets(info)
            if not mt:
                continue
            targets, own = mt
            p = own if own is not None else prio
            for key, al in info["mannots"].items():
                if key[0] != "m":
                    continue
                for a in al:
                    if a["type"] not in INJECTORS:
                        continue
                    for sel in a["v"].get("method", []) or []:
                        name, desc = selector(sel)
                        for t in targets:
                            out.append((t, name, desc, p, pkg + "/" + c, key[1], a["type"].rsplit("/", 1)[-1][:-1]))
    return out


def jar_entries(path):
    if os.path.isdir(path):
        for jar in sorted(glob.glob(os.path.join(path, "*.jar"))):
            yield jar
    else:
        yield path


def overwrites(paths):
    """(target class, name, desc) -> [(priority, mixin class, jar)] over the translated jars."""
    out = {}
    for p in paths:
        for jar in jar_entries(p):
            try:
                z = zipfile.ZipFile(jar)
            except Exception as ex:
                print("skip", jar, ex, file=sys.stderr)
                continue
            names = z.namelist()
            cfgs = configs((n, z.read(n)) for n in names if n.endswith(".json") and "/" not in n.strip("/") or n.endswith("mixins.json"))
            for pkg, prio, classes in cfgs:
                for c in classes:
                    entry = pkg + "/" + c + ".class"
                    if entry not in names:
                        continue
                    try:
                        info = parse(z.read(entry), with_refs=False, with_annots=True)
                    except Exception as ex:
                        print("bad", jar, entry, ex, file=sys.stderr)
                        continue
                    mt = mixin_targets(info)
                    if not mt:
                        continue
                    targets, own = mt
                    pr = own if own is not None else prio
                    for key, al in info["mannots"].items():
                        if key[0] == "m" and any(a["type"] == OVERWRITE for a in al):
                            for t in targets:
                                out.setdefault((t, key[1], key[2]), []).append((pr, pkg + "/" + c, os.path.basename(jar)))
    return out


SNAPSHOT = os.path.join(ROOT, "tools", "dev", "legacy-overwrites.tsv")


def read_snapshot():
    out = {}
    if os.path.exists(SNAPSHOT):
        for line in open(SNAPSHOT, encoding="utf-8"):
            if not line.strip() or line.startswith("#"):
                continue
            t, n, d, pr, mixin, jar = line.rstrip("\n").split("\t")
            out.setdefault((t, n, d), []).append((int(pr), mixin, jar))
    return out


def write_snapshot(over):
    rows = set()
    for (t, n, d), v in read_snapshot().items():
        rows.update((t, n, d, str(pr), m, j) for pr, m, j in v)
    for (t, n, d), v in over.items():
        # the jar name without the cache's hash suffix
        rows.update((t, n, d, str(pr), m, j.rsplit("-", 1)[0] if j.endswith(".jar") and len(j.rsplit("-", 1)[-1]) == 20 else j) for pr, m, j in v)
    with open(SNAPSHOT, "w", encoding="utf-8", newline="\n") as f:
        f.write("# game methods translated legacy mods overwrite (check_layer_priority.py --snapshot <translation cache>): target, name, desc, priority, mixin, jar\n")
        for r in sorted(rows):
            f.write("\t".join(r) + "\n")
    return len(rows)


def main():
    args = sys.argv[1:]
    report = "--report" in args
    snapshot = "--snapshot" in args
    args = [a for a in args if a not in ("--report", "--snapshot")]
    if snapshot and not args:
        sys.exit("--snapshot needs a translation cache or translated jar")
    over = overwrites(args) if args else read_snapshot()
    if snapshot:
        print("check_layer_priority: %d overwritten method(s) recorded in %s" % (write_snapshot(over), os.path.relpath(SNAPSHOT, ROOT)), file=sys.stderr)
        over = read_snapshot()
    by_name = {}
    for (t, n, d), v in over.items():
        by_name.setdefault((t, n), []).append((d, v))
    hits = []
    for t, name, desc, prio, layer, handler, kind in layer_injectors():
        for d, mods in by_name.get((t, name), []):
            if desc is not None and desc != d:
                continue
            for mp, mod_mixin, jar in mods:
                if mp >= prio:
                    hits.append((t, name + d, layer, prio, kind, handler, mod_mixin, mp, jar))
    for h in sorted(set(hits)):
        print("\t".join(str(x) for x in h))
    print("check_layer_priority: %d layer injector(s) into methods a mod overwrites at the same or a higher priority (%d overwritten methods seen)"
          % (len(set(hits)), len(over)), file=sys.stderr)
    return 0 if report or not hits else 1


if __name__ == "__main__":
    sys.exit(main())
