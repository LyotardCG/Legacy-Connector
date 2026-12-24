#!/usr/bin/env python3
"""Lint of the forward tables (loader/src/main/resources/legacyconnector/forward/<version>/*.tsv).

usage: check_forward_tables.py [--update] [--list]

Reports two kinds of problems:
  dup      two rows of one stage with the same key. The loader keeps the LAST row of a key (mc-classes, mc-members, mc-calls, mc-fields,
           lib-lambdas, forge-classes, forge-members, forge-call-rewrites; lib-X rows count after mc-X rows), so the earlier row silently
           loses. A generated mc-classes row below a hand row of the same class is skipped by design and not reported. In the other tables
           (and in the 1.4.7-1.6.4 and 1.11.2 tables) only rows repeated word for word are reported.
  missing  a helper of this repository (org/kylepitcock/..., legacyconnector/...) a row names whose class has no source file under
           src/main/java, or whose method name occurs nowhere in that file:
           mc-calls helpers (column 4 + 5; a bare class name is in the stage's helper package), the Class.method tokens of "=args"/"=post:"
           rows, mc-fields post helpers, mc-bridges argument helpers, mc-defaults helpers and forge-call-rewrites helpers (bare names are in
           the 1.20.1 helper package, as the loader resolves them).
Existing problems are frozen in tools/dev/forward-tables-baseline.txt: the check fails only on a problem that is not listed there, and
reports listed problems that are gone (run with --update to drop them from the baseline; the list is meant to shrink, not grow).
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import os, pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
FWD = ROOT / "loader/src/main/resources/legacyconnector/forward"
SRC = ROOT / "src/main/java"
BASELINE = ROOT / "tools/dev/forward-tables-baseline.txt"
STAGE_PACKAGES = {"1.16.5": "v1_16_5", "1.17.1": "v1_17_1", "1.18.2": "v1_18_2", "1.19.2": "v1_19_2", "1.20.1": "v1_20_1"}
D_PACKAGE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/"
FORGE_API = "legacyconnector/v1_20_1/"
FORGE_PREFIXES = {"Tail.": "ForgeApiTail1201", "TailClient.": "ForgeApiTailClient1201", "Early.": "Early1201"}


def rows(path):
    """(line number, columns) of the data rows of a table, as the loader splits them (stripped line, tab separated)."""
    if not path.exists():
        return []
    out = []
    for i, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
        if line.strip() and not line.startswith("#"):
            out.append((i, line.strip().split("\t")))
    return out


_sources = {}


def source(cls):
    top = cls.split("$")[0]
    if top not in _sources:
        p = SRC / (top + ".java")
        _sources[top] = p.read_text(encoding="utf-8") if p.exists() else None
    return _sources[top]


def scan():
    problems = {}   # stable id -> where (file:line), for the message

    def report(pid, where):
        problems.setdefault(pid, where)

    def check_helper(table, line, cls, method):
        if not cls or not method or not cls.startswith(("org/kylepitcock/", "legacyconnector/")):
            return   # a Minecraft, library or JDK class (a row that calls a vanilla static instead): not a helper of this repository
        method = method.split("@")[0]
        if not re.fullmatch(r"[\w$]+", method) or method in ("<init>",):
            return
        text = source(cls)
        if text is None:
            report(f"missing\t{table}\t{cls}", f"{table}:{line}")
        elif not re.search(r"\b" + re.escape(method) + r"\s*\(", text):
            report(f"missing\t{table}\t{cls}.{method}", f"{table}:{line}")

    def split_token(token, package):
        """'Class.method@x' / 'org/x/Class.method@x' -> (internal class, method), or (None, None) for an index or keyword token."""
        token = token.split("@")[0]
        if "." not in token or not re.match(r"[A-Za-z]", token):
            return None, None
        cls, method = token.rsplit(".", 1)
        return (cls if "/" in cls else package + cls), method

    for version_dir in sorted(p for p in FWD.iterdir() if p.is_dir()):
        version = version_dir.name
        modern = version in STAGE_PACKAGES

        def keyed(files, key, skip=lambda earlier, later: False):
            seen = {}
            for name in files:
                for line, f in rows(version_dir / name):
                    try:
                        k = key(f)
                    except IndexError:
                        continue
                    if k is None:
                        continue
                    if k in seen and not skip(seen[k][1], f):
                        report(f"dup\t{version}/{name}\t{k}", f"{version}/{seen[k][0]} and {version}/{name}:{line}")
                    if k not in seen or not skip(seen[k][1], f):
                        seen[k] = (f"{name}:{line}", f)

        listed = set()
        if modern:
            gen = lambda f: len(f) > 2 and f[2] == "gen"
            keyed(["mc-classes.tsv", "lib-classes.tsv"], lambda f: f[0], skip=lambda a, b: gen(b) and not gen(a))
            keyed(["mc-members.tsv", "lib-members.tsv"],
                  lambda f: None if "<init>" in (f[1], f[3]) or "<clinit>" in (f[1], f[3]) else f[0] + "." + f[1] + f[2])
            keyed(["mc-calls.tsv", "lib-calls.tsv"], lambda f: f[0] + "." + f[1] + f[2])
            keyed(["mc-fields.tsv", "lib-fields.tsv"], lambda f: f[0] + "." + f[1] + ":" + f[2])
            keyed(["lib-lambdas.tsv"], lambda f: f[0] + "." + f[1] + f[2])
            keyed(["forge-classes.tsv"], lambda f: f[0])
            keyed(["forge-members.tsv"], lambda f: f[0] + "." + f[1] if len(f) in (3, 4) else None)
            keyed(["forge-call-rewrites.tsv"], lambda f: f[0] if len(f) == 2 else None)
            listed = {"mc-classes.tsv", "lib-classes.tsv", "mc-members.tsv", "lib-members.tsv", "mc-calls.tsv", "lib-calls.tsv", "mc-fields.tsv",
                      "lib-fields.tsv", "lib-lambdas.tsv", "forge-classes.tsv", "forge-members.tsv", "forge-call-rewrites.tsv"}
        for table in sorted(version_dir.glob("*.tsv")):
            if table.name not in listed:
                keyed([table.name], lambda f: "\t".join(f))
        if not modern:
            continue

        stage_package = f"org/kylepitcock/legacyconnector/{STAGE_PACKAGES[version]}/migrate/"
        for name in ("mc-calls.tsv", "lib-calls.tsv"):
            table = f"{version}/{name}"
            for line, f in rows(version_dir / name):
                if len(f) < 5:
                    continue
                if f[3].startswith("=post:"):
                    check_helper(table, line, *split_token(f[3][len("=post:"):], D_PACKAGE))
                if f[3].startswith("="):
                    for token in f[4].split(","):
                        check_helper(table, line, *split_token(token, D_PACKAGE))
                else:
                    check_helper(table, line, f[3] if "/" in f[3] else stage_package + f[3], f[4])
        for name in ("mc-fields.tsv", "lib-fields.tsv"):
            for line, f in rows(version_dir / name):
                if len(f) >= 6 and f[5] not in ("-", "value", "location"):
                    check_helper(f"{version}/{name}", line, *split_token(f[5], D_PACKAGE))
        for name in ("mc-bridges.tsv", "lib-bridges.tsv"):
            for line, f in rows(version_dir / name):
                if len(f) >= 6 and f[5] != "-":
                    for token in f[5].split(","):
                        check_helper(f"{version}/{name}", line, *split_token(token, D_PACKAGE))
        for line, f in rows(version_dir / "mc-defaults.tsv"):
            if len(f) >= 4 and f[3] != "-":
                check_helper(f"{version}/mc-defaults.tsv", line, *split_token(f[3], D_PACKAGE))
        for line, f in rows(version_dir / "forge-call-rewrites.tsv"):
            if len(f) != 2 or f[1].startswith("@"):
                continue
            helper = f[1]
            if "/" in helper:
                check_helper(f"{version}/forge-call-rewrites.tsv", line, *split_token(helper, D_PACKAGE))
                continue
            cls = "Caps1201" if "getcapability" in helper.lower() else "ForgeApi1201"
            for prefix, owner in FORGE_PREFIXES.items():
                if helper.startswith(prefix):
                    cls, helper = owner, helper[len(prefix):]
            check_helper(f"{version}/forge-call-rewrites.tsv", line, FORGE_API + cls, helper)
    return problems


def main(argv):
    problems = scan()
    if "--list" in argv:
        for pid, where in sorted(problems.items()):
            print(f"{pid}\t{where}")
        return 0
    if "--update" in argv:
        BASELINE.write_text("# Forward-table problems that existed when tools/dev/check_forward_tables.py was added; may only shrink.\n"
                            + "".join(p + "\n" for p in sorted(problems)), encoding="utf-8", newline="\n")
        print(f"baseline: {len(problems)} problem(s)")
        return 0
    base = {l for l in BASELINE.read_text(encoding="utf-8").splitlines() if l and not l.startswith("#")} if BASELINE.exists() else set()
    new = sorted(p for p in problems if p not in base)
    gone = sorted(base - set(problems))
    for p in new:
        print(f"NEW {p.replace(chr(9), ' ')}  ({problems[p]})")
    if gone:
        print(f"{len(gone)} baseline problem(s) are fixed; run tools/dev/check_forward_tables.py --update to drop them:")
        for p in gone:
            print(f"  fixed {p.replace(chr(9), ' ')}")
    if new:
        print(f"{len(new)} new forward-table problem(s). A duplicate key: keep one row (the loader uses the last). A missing helper: point the row at "
              "an existing helper or add it. See the docstring of tools/dev/check_forward_tables.py.")
        return 1
    print(f"ok: {len(problems)} known forward-table problem(s) in the baseline, none new")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
