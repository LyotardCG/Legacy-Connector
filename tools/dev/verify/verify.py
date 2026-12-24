#!/usr/bin/env python3
"""Log parsing, baseline comparison and report formatting for tools/dev/verify.sh (standard library only).

  verify.py parse <latest.log> [<crash-dir> [<degraded.txt>]] prints the metrics as JSON
  verify.py compare <baseline.json> <suite> <metrics.json>    prints {"status", "regressions"} as JSON
  verify.py report <baseline.json> <results.json> [--update]  prints the table, exit 1 when a suite failed
  verify.py report [<baseline.json>] --run <id> [--dir D] [--update]   same, rebuilt from the per-suite result files of run <id>
  verify.py result-write <dir> <suite> <run> <rev>            stdin: the suite's result object; writes <dir>/verify-<suite>-result.json
  verify.py resume-check <dir> <suite> <run> <rev>            exit 0 when that suite already has a finished result of this run and revision
  verify.py collect <dir> <run> [suite ...]                   prints the results of the run as a JSON array (the given order, else by finish time)
"""
import time
import json
import os
import re
import sys

BAD = ["b173_callbacks_failed", "b173_tests_failed", "mods_failed", "mods_failed_1201", "blocks_problems", "entities_failed", "entities_not_spawned", "silent_failed", "crash_reports", "verify_errors", "real_level_sites", "mixins_not_applied", "village_overlaps", "village_streetless", "launcher_fatal"]
# launcher_fatal counts "!![Fatal]" and "Exception caught from launcher" lines: a launch the layer itself broke (startup smoke suites); never allowed, baseline or not
ALWAYS_BAD = ["launcher_fatal"]
GOOD = ["mixins_applied", "b173_mods_constructed", "b173_blocks", "mods_loaded_1201", "blocks_ok", "entities_alive", "placement_placed", "content_items", "content_blocks", "content_entities", "reached_selftest", "village_pieces", "village_blocks", "server_done"]
TOLERANCE = 0.02
# alive/removed after the entity self test is not deterministic (random despawns; Traincraft varies 308 to 319 between identical runs)
TOLERANCES = {"entities_alive": 0.10}
# a drop of this many (or fewer) is never a regression: the entity self test places the types at random spots, and a mod's explosive
# entity (Tinkers' slime explosive, a landmine) kills whichever neighbour happens to stand next to it
ABS_SLACK = {"entities_alive": 1}
# per-suite absolute slack (suite -> metric -> slack, replaces ABS_SLACK when larger); the global slack and the baseline numbers stay untouched.
# smoke-small1122: 16..19 alive of 42 in identical runs (measured 19 on master 9d9a52619, 18 on c7fd30f61, 16 by the lead): quark:arrow_explosive
# kills neighbours (quark:foxhound, quark:stoneling "KILLED, damage explosion") and botania:vine_ball discards itself when it finds no target.
# tc4 has the same kind of noise (33..35 alive of 50: eldritch crab, firebat, mind spider, tiny taintacle "KILLED, damage mob" by neighbouring
# hostile mobs) but keeps a floor in its baseline (entities_alive_min 31), which already covers it. entities_failed / entities_not_spawned stay strict.
SUITE_SLACK = {"smoke-small1122": {"entities_alive": 3}}
# a suite whose count spreads more than that between identical runs (projectiles that may or may not hit the arena wall, mobs that may or may
# not kill a neighbour) keeps a floor in its baseline: "<metric>_min", the lowest count of several runs. With a floor only a count below it
# is a regression, and "--update" keeps the floor (one run cannot measure a spread)
FLOORS = ["entities_alive"]
# the diagnostics ledgers (LEDGER SUMMARY line of core/degraded/LedgerSummary): distinct keys per heading; more keys than the baseline is
# a regression past a small slack (stub hits and swallowed failures depend a little on tick timing); miss_name and miss_reflection are
# recorded but not compared (mods probe for absent names on purpose)
LEDGERS = ["swallowed", "stub_hit", "miss_reflection", "miss_class", "miss_name", "event_never_posted", "packet_dropped", "gen_dropped",
           "gen_tile_lost", "gen_entity_rejected", "render_empty", "render_texture", "model_empty", "shader"]
LEDGER_BAD = ["ledger_" + n for n in LEDGERS if n not in ("miss_reflection", "miss_name")] + ["ledger_event_never_posted_pairs"]
# ledger_event_never_posted_pairs: the (mod, event) pairs of the end-of-session logs/legacyconnector-degraded.txt, when the run wrote one. The
# summary line is written when the self test ends, before the session's last events (saves, shutdown, the last chunk loads) are posted, so
# its event_never_posted key count moves between identical runs (85, 91, 97 on one mod set), while the final file lists the same pairs every
# time. Both are measured; a suite's baseline compares the keys it holds, and "--update" stores the pairs without the summary count, so
# old baselines keep comparing the summary count until their next update.
NEVER_POSTED_HEADING = re.compile(r"^    legacy event with subscribers that the layer never posted: (\d+) distinct")
COLUMNS = ["b173_mods_constructed", "b173_blocks", "b173_callbacks_failed", "b173_tests_failed", "mods_failed", "mods_failed_1201", "mods_loaded_1201", "blocks_placed", "blocks_ok", "blocks_problems", "entities_alive", "entities_failed", "entities_not_spawned",
           "silent_failed", "placement_placed", "placement_total", "content_items", "content_blocks", "content_entities",
           "crash_reports", "verify_errors", "real_level_sites", "mixins_applied", "mixins_not_applied", "launcher_fatal", "server_done", "reached_selftest",
           "ledger_swallowed", "ledger_stub_hit", "ledger_gen_dropped", "selftest_probes"]
SHORT = {"ledger_swallowed": "swal", "ledger_stub_hit": "stub", "ledger_gen_dropped": "genDrop", "selftest_probes": "probe", "b173_mods_constructed": "b173Mod", "b173_blocks": "b173Blk", "b173_callbacks_failed": "b173CbF", "b173_tests_failed": "b173TstF", "mods_failed": "modF", "mods_failed_1201": "modF21", "mods_loaded_1201": "mod21", "blocks_placed": "blkP", "blocks_ok": "blkOk", "blocks_problems": "blkBad", "entities_alive": "entOk",
         "entities_failed": "entF", "entities_not_spawned": "entNS", "silent_failed": "silF", "placement_placed": "plcP",
         "placement_total": "plcT", "content_items": "items", "content_blocks": "blocks", "content_entities": "ents",
         "crash_reports": "crash", "verify_errors": "verr", "real_level_sites": "rlSite", "mixins_applied": "mixOk", "mixins_not_applied": "mixBad", "launcher_fatal": "fatal", "server_done": "done", "reached_selftest": "test"}

# (regex, [(metric, group)])
PATTERNS = [
    (r"B1\.7\.3 BEHAVIOUR TEST: (\d+) blocks; (\d+) legacy callbacks failed", [("b173_blocks", 1), ("b173_callbacks_failed", 2)]),
    (r"Legacy 1\.20\.1 mods: (\d+) loaded, (\d+) failed", [("mods_loaded_1201", 1), ("mods_failed_1201", 2)]),
    (r"Legacy mods loaded in \d+ ms \((\d+) failed\)", [("mods_failed", 1)]),
    (r"BLOCK SELF TEST: (\d+) placed, (\d+) still there after 60 ticks, (\d+) activated, (\d+) with problems",
     [("blocks_placed", 1), ("blocks_ok", 2), ("blocks_problems", 4)]),
    (r"ENTITY SELF TEST: (\d+) alive, (\d+) removed, (\d+) failed, (\d+) not spawned of (\d+) types",
     [("entities_alive", 1), ("entities_failed", 3), ("entities_not_spawned", 4)]),
    (r"SILENT FAILURE CHECKS: (\d+) passed, (\d+) failed", [("silent_failed", 2)]),
    (r"1\.12\.2 item placement: (\d+) of (\d+) placed", [("placement_placed", 1), ("placement_total", 2)]),
    (r"Legacy Connector mixins: (\d+) injectors applied, (\d+) not applied", [("mixins_applied", 1), ("mixins_not_applied", 2)]),
    (r"VILLAGE TEST SUMMARY: \d+ villages, (\d+) legacy pieces, (\d+) blocks of mods in them, (\d+) overlapping, (\d+) away from a street",
     [("village_pieces", 1), ("village_blocks", 2), ("village_overlaps", 3), ("village_streetless", 4)]),
    (r"Legacy content: \d+ mods, (\d+) items, (\d+) blocks, (\d+) entity types", [("content_items", 1), ("content_blocks", 2), ("content_entities", 3)]),
]


def parse_log(text, crash_dir=None, degraded_text=None):
    m = {}
    compiled = [(re.compile(p), g) for p, g in PATTERNS]
    for line in text.splitlines():
        for rx, groups in compiled:
            hit = rx.search(line)
            if hit:
                for name, idx in groups:
                    m[name] = int(hit.group(idx))  # the last occurrence wins
    m["verify_errors"] = text.count("VerifyError")
    ledger = re.findall(r"LEDGER SUMMARY: (.*?); self-test probes (\d+)", text)
    if ledger:
        body, probes = ledger[-1]
        for name, keys in re.findall(r"(\w+)=(\d+)/\d+", body):
            m["ledger_" + name] = int(keys)
        m["selftest_probes"] = int(probes)
    # the real-level guard (core/worldgen/RealLevelGuard): call sites that reached the real level from a worldgen thread
    m["real_level_sites"] = text.count("REAL LEVEL GUARD: ")
    # Beta 1.7.3: mods constructed, and the server self tests that logged their own failure (the test names are the logger names)
    constructed = len(re.findall(r"b1\.7\.3 mod \S+ .*constructed", text))
    if constructed or "B1.7.3 BEHAVIOUR TEST" in text:
        m["b173_mods_constructed"] = constructed
        m["b173_tests_failed"] = len(re.findall(r"\[LegacyConnector/B173\w+/\]: B1\.7\.3 .*TEST failed", text))
    m["launcher_fatal"] = text.count("!![Fatal]") + text.count("Exception caught from launcher")
    m["server_done"] = 1 if re.search(r'\bDone \(\d+[.,]\d+s\)!', text) else 0
    m["reached_selftest"] = 1 if ("BLOCK SELF TEST" in text or "SILENT FAILURE CHECKS" in text) else 0
    failed = failed_mods_1201(text)
    if failed:
        # FML aborts the start at the first phase with errors: the mods it names are the failed ones (id -> first line of the cause)
        m["mods_failed_1201"] = len(failed)
        m["failed_mods_1201"] = failed
    n = 0
    if crash_dir and os.path.isdir(crash_dir):
        n = len([f for f in os.listdir(crash_dir) if os.path.isfile(os.path.join(crash_dir, f))])
    m["crash_reports"] = n
    never = never_posted_pairs(degraded_text, text)
    if never is not None:
        m["ledger_event_never_posted_pairs"] = never
    return m


def baseline_entry(metrics):
    """What "--update" stores for a run: its metrics, without the summary's never-posted count once the stable pair count was measured."""
    out = dict(metrics)
    if "ledger_event_never_posted_pairs" in out:
        out.pop("ledger_event_never_posted", None)
    return out


def never_posted_pairs(degraded_text, log_text=""):
    """Distinct (mod, event) pairs subscribed and never posted, from the end-of-session degraded file (sum of its per-mod headings); None when
    there is no file or it was written before this log began (a leftover of an earlier run in the same folder)."""
    if not degraded_text:
        return None
    written = re.search(r"\(written (\d{4})-(\d\d)-(\d\d)T(\d\d):(\d\d):(\d\d)\)", degraded_text)
    began = re.search(r"\[(\d\d)([A-Z][a-z]{2})(\d{4}) (\d\d):(\d\d):(\d\d)", log_text or "")
    if written and began:
        months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"]
        if began.group(2) in months:
            w = tuple(int(x) for x in written.groups())
            b = (int(began.group(3)), months.index(began.group(2)) + 1, int(began.group(1))) + tuple(int(began.group(i)) for i in (4, 5, 6))
            if w < b:
                return None
    return sum(int(h.group(1)) for h in (NEVER_POSTED_HEADING.match(l) for l in degraded_text.splitlines()) if h)


def failed_mods_1201(text):
    """The "Loading errors encountered:" block FML logs when mod loading fails: {mod id or name: first line of the cause}."""
    out = {}
    lines = text.splitlines()
    for i, line in enumerate(lines):
        if "Loading errors encountered:" not in line:
            continue
        for j in range(i + 1, len(lines)):
            hit = re.match(r"^	- (.*)$", lines[j])
            if not hit:
                if lines[j].strip() == "" or lines[j].startswith("	at "):
                    break
                continue
            msg = hit.group(1)
            ident = re.search(r"\(([\w.\-]+)\) has failed to load correctly", msg)
            ident = ident or re.search(r"\(([\w.\-]+)\) encountered an error", msg)
            mod = re.match(r"Mod (\S+) requires", msg)
            key = ident.group(1) if ident else (mod.group(1) if mod else msg[:60])
            cause = msg
            if ident and j + 1 < len(lines) and lines[j + 1].startswith("	  "):
                cause = lines[j + 1].strip()
            out.setdefault(key, cause[:300])
        break
    return out


def unstable_metrics(suite, suites_dir=None):
    """Metrics a suite file exempts from the comparison: lines '# unstable: <metric> - <reason>' (the reason is required). The value is still
    measured and printed; every other metric of the suite is compared as usual."""
    d = suites_dir or os.path.join(os.path.dirname(os.path.abspath(__file__)), "suites")
    out = set()
    try:
        with open(os.path.join(d, suite + ".txt"), encoding="utf-8") as f:
            for line in f:
                m = re.match(r"#\s*unstable:\s*([a-z0-9_]+)\s*(?:-|\u2014)\s*\S", line)
                if m:
                    out.add(m.group(1))
    except OSError:
        pass
    return out


def compare(baseline, metrics, unstable=(), suite=None):
    """baseline: {metric: value} or None. Returns (status, [regression strings]). Metrics in unstable are not compared."""
    if unstable:
        baseline = None if baseline is None else {k: v for k, v in baseline.items() if k not in unstable}
        metrics = {k: v for k, v in metrics.items() if k not in unstable}
    regs = []
    if not metrics.get("reached_selftest"):
        regs.append("reached_selftest: baseline %s, measured 0" % (baseline or {}).get("reached_selftest", 1))
    for k in ALWAYS_BAD:
        if metrics.get(k, 0) > (baseline or {}).get(k, 0):
            regs.append("%s: baseline %s, measured %s" % (k, (baseline or {}).get(k, 0), metrics.get(k, 0)))
    if baseline is None:
        return ("FAIL" if regs else "NEW"), regs
    for k in BAD:
        if k in baseline and metrics.get(k, 0) > baseline[k]:
            regs.append("%s: baseline %s, measured %s" % (k, baseline[k], metrics.get(k, 0)))
    for k in LEDGER_BAD:
        if k in baseline and k in metrics and metrics[k] > baseline[k] + max(2, -(-baseline[k] * 5 // 100)):
            regs.append("%s: baseline %s, measured %s" % (k, baseline[k], metrics[k]))
    for k in GOOD:
        if k == "reached_selftest" or k not in baseline:
            continue
        b, v = baseline[k], metrics.get(k, 0)
        if k in FLOORS and k + "_min" in baseline:
            if v < baseline[k + "_min"]:
                regs.append("%s: floor %s (baseline %s), measured %s" % (k, baseline[k + "_min"], b, v))
            continue
        if v < b * (1 - TOLERANCES.get(k, TOLERANCE)) and b - v > max(ABS_SLACK.get(k, 0), SUITE_SLACK.get(suite, {}).get(k, 0)):
            regs.append("%s: baseline %s, measured %s" % (k, b, v))
    return ("FAIL" if regs else "PASS"), regs


def format_table(rows):
    """rows: list of dicts {suite, status, metrics, regressions, note}."""
    head = ["suite", "status"] + [SHORT[c] for c in COLUMNS]
    table = [head]
    for r in rows:
        mm = r.get("metrics") or {}
        table.append([r["suite"], r["status"]] + [str(mm[c]) if c in mm else "-" for c in COLUMNS])
    widths = [max(len(row[i]) for row in table) for i in range(len(head))]
    lines = ["  ".join(c.ljust(widths[i]) for i, c in enumerate(row)).rstrip() for row in table]
    for r in rows:
        for reg in r.get("regressions") or []:
            lines.append("  %s REGRESSION %s" % (r["suite"], reg))
        if r.get("note"):
            lines.append("  %s %s: %s" % (r["suite"], r["status"], r["note"]))
    return "\n".join(lines)


def result_path(d, suite):
    return os.path.join(d, "verify-%s-result.json" % suite)


def write_result(d, suite, run, rev, entry):
    """One file per suite, written as soon as the suite finishes (temp name + rename, so a killed run never leaves a half file)."""
    os.makedirs(d, exist_ok=True)
    doc = {"run": run, "rev": rev, "finished": time.time(), "result": entry}
    path = result_path(d, suite)
    tmp = path + ".tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(doc, f)
    os.replace(tmp, path)


def read_result(d, suite):
    doc = load(result_path(d, suite), None)
    return doc if isinstance(doc, dict) and "result" in doc else None


def reusable(d, suite, run, rev):
    """A finished suite of this run and revision that actually ran (not SETUP/skipped, not timed out)."""
    doc = read_result(d, suite)
    if not doc or doc.get("run") != run or doc.get("rev") != rev:
        return False
    r = doc["result"]
    return bool(r.get("metrics")) and not r.get("note")


def collect(d, run, suites=None):
    docs = []
    if suites:
        for s in suites:
            doc = read_result(d, s)
            if doc and doc.get("run") == run:
                docs.append(doc)
    else:
        for name in (os.listdir(d) if os.path.isdir(d) else []):
            m = re.match(r"verify-(.+)-result\.json$", name)
            doc = read_result(d, m.group(1)) if m else None
            if doc and doc.get("run") == run:
                docs.append(doc)
        docs.sort(key=lambda x: x.get("finished", 0))
    return [x["result"] for x in docs]


def load(path, default):
    try:
        with open(path, encoding="utf-8") as f:
            return json.load(f)
    except (OSError, ValueError):
        return default


def main(argv):
    if len(argv) >= 3 and argv[1] == "parse":
        with open(argv[2], encoding="utf-8", errors="replace") as f:
            text = f.read()
        degraded = None
        if len(argv) > 4 and os.path.isfile(argv[4]):
            with open(argv[4], encoding="utf-8", errors="replace") as f:
                degraded = f.read()
        print(json.dumps(parse_log(text, argv[3] if len(argv) > 3 else None, degraded), indent=1, sort_keys=True))
        return 0
    if len(argv) >= 5 and argv[1] == "compare":
        base = load(argv[2], {}).get(argv[3])
        status, regs = compare(base, load(argv[4], {}), unstable_metrics(argv[3]), argv[3])
        print(json.dumps({"status": status, "regressions": regs}))
        return 0
    if len(argv) >= 6 and argv[1] == "result-write":
        write_result(argv[2], argv[3], argv[4], argv[5], json.loads(sys.stdin.read()))
        return 0
    if len(argv) >= 6 and argv[1] == "resume-check":
        return 0 if reusable(argv[2], argv[3], argv[4], argv[5]) else 1
    if len(argv) >= 4 and argv[1] == "collect":
        print(json.dumps(collect(argv[2], argv[3], argv[4:]), indent=1))
        return 0
    if len(argv) >= 3 and argv[1] == "report":
        args = argv[2:]
        run = rundir = None
        pos = []
        i = 0
        while i < len(args):
            if args[i] == "--run" and i + 1 < len(args):
                run = args[i + 1]
                i += 2
            elif args[i] == "--dir" and i + 1 < len(args):
                rundir = args[i + 1]
                i += 2
            else:
                if not args[i].startswith("--"):
                    pos.append(args[i])
                i += 1
        here = os.path.dirname(os.path.abspath(__file__))
        if run is not None:
            baseline_path = pos[0] if pos else os.path.join(here, "baseline.json")
            base = load(baseline_path, {})
            results = collect(rundir or os.path.join(here, "..", "..", "..", "build", "devtools"), run)
            if not results:
                sys.stderr.write("no results for run %s\n" % run)
                return 2
        else:
            if len(pos) < 2:
                sys.stderr.write(__doc__)
                return 2
            baseline_path = pos[0]
            base = load(baseline_path, {})
            results = load(pos[1], [])
        update = "--update" in argv
        rows = []
        for r in results:
            if r.get("setup"):
                rows.append({"suite": r["suite"], "status": "SETUP", "note": "ambiguous or drifted jar pick for: " + r["setup"] + " (see build/devtools/verify-" + r["suite"] + "-jars.txt)"})
                continue
            if r.get("skipped"):
                rows.append({"suite": r["suite"], "status": "SKIP", "note": "missing jar: " + r["skipped"]})
                continue
            if update and r["metrics"].get("reached_selftest"):
                floors = {k + "_min": base[r["suite"]][k + "_min"] for k in FLOORS if k + "_min" in base.get(r["suite"], {})}
                base[r["suite"]] = dict(baseline_entry(r["metrics"]), **floors)
                rows.append({"suite": r["suite"], "status": "PASS", "metrics": r["metrics"], "regressions": [], "note": "baseline updated"})
                continue
            unstable = unstable_metrics(r["suite"])
            status, regs = compare(base.get(r["suite"]), r["metrics"], unstable, r["suite"])
            if r.get("note"):
                regs = regs + [r["note"]]
                status = "FAIL"
            seen = ", ".join("%s %s" % (k, r["metrics"][k]) for k in sorted(unstable) if k in r["metrics"])
            rows.append({"suite": r["suite"], "status": status, "metrics": r["metrics"], "regressions": regs,
                         "note": ("measured, not compared (unstable): " + seen) if seen else None})
        if update:
            with open(baseline_path, "w", encoding="utf-8") as f:
                json.dump(base, f, indent=1, sort_keys=True)
                f.write("\n")
        print(format_table(rows))
        return 1 if any(r["status"] in ("FAIL", "SETUP") for r in rows) else 0
    sys.stderr.write(__doc__)
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv))
