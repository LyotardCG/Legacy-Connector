#!/usr/bin/env python3
"""Client scenarios on a machine without our jar folders and without a screen (.github/workflows/client-scenario.yml): downloads their pinned jars
(jars/client/<scenario>.json), runs tools/dev/verify/client.py for them under the X display it is started in (xvfb-run) and judges each by its own steps.

usage: xvfb-run ... python3 tools/dev/verify/ci_client.py <scenario> ...    exit 0 only when client.py says PASS for each and every expect line got its
                                                                       answer. Several scenarios need the same jars and world type: they share a
                                                                       client, each in a new world (client.py, "One client per group")
       python3 tools/dev/verify/ci_client.py --check [<scenario> ...]        offline: are they pinned, and can they be judged here (default: all)
       python3 tools/dev/verify/ci_client.py --matrix                       reads $SCENARIOS (names, `default`, `more`, `new` = jars/client/<group>.txt, a
                                                                       Minecraft version = every pinned scenario with a jar of it, `all`), prints
                                                                       matrix=<json>, one entry per client, count=<clients> and left_out=<each word
                                                                       or scenario that cannot run, and why>; exit 2 for too many

SKIP, a timeout, no result, a crash report, a missing game log or an expect line without an answer is a failure. No performance mods (NOPERF=1),
no sound (quick-shots.sh sets OpenAL's null driver). Published in build/ci-client/: result.json, report.md, a trimmed log, and in shots/ the
scenarios' screenshots (PNG files only; the workflow uploads them, for 3 days, only when its input 'screenshots' is ticked). Never a jar, a translated class or a full log.
"""
import glob
import json
import os
import re
import shutil
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import ci_suite  # noqa: E402
import client  # noqa: E402
import suite_jars  # noqa: E402

ROOT = ci_suite.ROOT
SCENARIOS = os.path.join(HERE, "scenarios")
OUT = os.path.join(ROOT, "build", "ci-client")
GROUPS = ("default", "more", "new")
PER_CLIENT, MAX_JOBS = 6, 80
RUN_TIMEOUT = 3600  # seconds for all scenarios of the call, the client's start included; the workflow's own limit lies above it
SEEN = re.compile(r"^  (?:server)?expect line (\d+) -> (.*)$", re.M)
EXPECTS = ("expect", "serverexpect")
SECTION = re.compile(r"^--- steps of (\S+)$", re.M)


def known():
    names = [os.path.basename(p)[:-5] for p in glob.glob(os.path.join(suite_jars.CLIENT, "*.json"))]
    return sorted(n for n in names if suite_jars.NAME.match(n) and os.path.isfile(os.path.join(SCENARIOS, n + ".txt")))


def manifest(name):
    with open(os.path.join(suite_jars.CLIENT, name + ".json"), encoding="utf-8") as f:
        return json.load(f)


CAUGHT = re.compile(r"""r\+=\s*(["'])(\s*err(?:or)?\b[^"']*)\1\s*\+""")
START = re.compile(r"""\br\s*=\s*(["'])([^"']*)\1""")


def takes_an_error(step):
    """True when the expect also matches the answer its own JavaScript gives after an exception (r="WORD"; catch(x){r+=" err "+x;}): it cannot fail."""
    if step.kind not in EXPECTS or not step.js:
        return False
    start, caught = START.search(step.js), CAUGHT.search(step.js)
    if not start or not caught:
        return False
    pattern = step.pattern.pattern if hasattr(step.pattern, "pattern") else step.pattern
    return re.search(pattern, start.group(2) + caught.group(2) + "java.lang.IllegalStateException: x") is not None


def problems(name, sc):
    """Why this scenario cannot run here."""
    doc = manifest(name)
    out = suite_jars.bad_entries(name, doc)
    if doc["missing"] or sorted(e["line"] for e in doc["jars"]) != sorted(map(list, sc.mods)):
        out.append("%s: the scenario's mods changed since its jars were pinned (suite_jars.py pin-client)" % name)
    if sc.data:
        out.append("%s: its data archive has no pinned source" % name)
    if not any(st.kind in EXPECTS for st in sc.steps):
        out.append("%s: no expect line, nothing here could judge it" % name)
    out += ["%s:%d: this expect also takes the answer of a failed probe (WORD err ...): name the value that proves the fix" % (name, st.no)
            for st in sc.steps if takes_an_error(st)]
    return out


def group(name):
    with open(os.path.join(suite_jars.CLIENT, name + ".txt"), encoding="utf-8") as f:
        return [l.split("#")[0].strip() for l in f if l.split("#")[0].strip()]


def load(name):
    with open(os.path.join(SCENARIOS, name + ".txt"), encoding="utf-8") as f:
        return client.parse_scenario(name, f.read())


def chosen(text):
    """(the scenarios an input names that can run, none twice; an entry for each that cannot, as suite_jars.chosen)."""
    out, left, names = [], {}, known()
    of = {n: {e["line"][0] for e in manifest(n)["jars"]} for n in names}  # read once each, not once per version
    versions = {v: [n for n in names if v in of[n]] for v in client.MC_VERSIONS}
    for w in [w for w in re.split(r"[\s,]+", text.strip()) if w] or ["default"]:
        for name in names if w == "all" else group(w) if w in GROUPS else versions.get(w) or [w]:
            if name in out or name in left:
                continue
            if not suite_jars.NAME.match(name) or not os.path.isfile(os.path.join(SCENARIOS, name + ".txt")):
                left[name] = "unknown scenario"
            elif name not in names:
                left[name] = "no manifest, its jars are not on Modrinth or not pinned"
            else:
                try:
                    bad = problems(name, load(name))
                except (client.ScenarioError, ValueError) as e:
                    bad = ["cannot be read: %s" % e]
                if bad:
                    left[name] = "; ".join(b[len(name) + 2:] if b.startswith(name + ": ") else b for b in bad)
                else:
                    out.append(name)
    return out, [suite_jars.why_left_out(n, r) for n, r in left.items()]


def jobs(names):
    """One list of names per client: the same jars, version for version, and the same world type; client.py's reasons for a client of its own hold."""
    out, place = [], {}
    for name in names:
        sc = load(name)
        key = (sc.world, tuple(sorted((e["line"][0], e["sha512"]) for e in manifest(name)["jars"])), tuple(sorted(sc.mods)))
        if client.solo_reason(sc):
            out.append([name])
        elif key in place and len(place[key]) < PER_CLIENT:
            place[key].append(name)
        else:
            place[key] = [name]
            out.append(place[key])
    return out


def sections(output):
    """{scenario: what client.py printed during its steps}; the last run of a scenario counts (after a failure the others start again alone)."""
    parts = SECTION.split(output)
    return dict(zip(parts[1::2], parts[2::2]))


def judge(name, sc, code, output, results, log):
    """(problems, rows) of one scenario: code is client.py's exit code or None for a timeout, results the text of its report.txt."""
    out = []
    line = next((l for l in results.splitlines() if l.split()[:1] == [name]), "")
    if code is None:
        out.append("timed out after %ds" % RUN_TIMEOUT)
    if line.split()[1:] != ["PASS"]:
        out.append("result: " + (line or "none"))
    if not log.strip():
        out.append("no game log")
    seen = {int(n): answer for n, answer in SEEN.findall(sections(output).get(name, ""))}
    rows = [(st.no, st.pattern, seen.get(st.no)) for st in sc.steps if st.kind in EXPECTS]
    out += ["expect line %d got no matching answer" % no for no, _, answer in rows if answer is None]
    if not rows:
        out.append("no expect line")
    return out, rows


def client_problems(code, verdicts, crashes):
    """What went wrong with the game itself, whichever scenario it hit."""
    out = ["crash report: " + c for c in crashes]
    if code not in (0, None) and not any(verdicts):
        out.append("client.py ended with code %d" % code)
    return out


def report(name, bad, rows, notes):
    cell = ci_suite.cell
    lines = ["## client scenario %s: %s" % (name, "FAIL" if bad else "PASS"), ""]
    lines += ["- FAILED: " + cell(b) for b in bad] + ["- " + cell(n) for n in notes]
    lines += ["", "| line | expected | answer |", "|---|---|---|"]
    lines += ["| %d | %s | %s |" % (no, cell(getattr(p, "pattern", p)), cell(a if a is not None else "none")) for no, p, a in rows]
    return "\n".join(lines) + "\n"


def publish_shots(name, folder, dest):
    """Copies a scenario's screenshots, only files that are PNG pictures; their count."""
    count = 0
    for path in sorted(glob.glob(os.path.join(folder, "*.png"))):
        with open(path, "rb") as f:
            if os.path.islink(path) or f.read(8) != b"\x89PNG\r\n\x1a\n":
                continue
        os.makedirs(dest, exist_ok=True)
        shutil.copyfile(path, os.path.join(dest, "%s-%s" % (name, re.sub(r"[^A-Za-z0-9._-]", "_", os.path.basename(path)))))
        count += 1
    return count


def main(argv):
    if argv[1:] == ["--matrix"]:
        try:
            names, left = chosen(os.environ.get("SCENARIOS", ""))
            plan = jobs(names)
            if len(plan) > MAX_JOBS:
                raise ValueError("%d clients, at most %d in one run: choose a group or a Minecraft version" % (len(plan), MAX_JOBS))
        except ValueError as e:
            print(e, file=sys.stderr)
            return 2
        suite_jars.print_plan({"include": [{"first": names[0], "scenarios": " ".join(names)} for names in plan]}, len(plan), left)
        if left:
            print("known: " + " ".join(known()), file=sys.stderr)
        return 0
    check = argv[1:2] == ["--check"]
    names = argv[2:] or known() if check else argv[1:]
    unknown = [n for n in names if not suite_jars.NAME.match(n) or n not in known()]
    if not names or unknown or len(set(names)) != len(names):
        sys.stderr.write(__doc__ + "\nnot known: %s\nknown scenarios: %s\n" % (" ".join(unknown), " ".join(known())))
        return 2
    scs = {n: load(n) for n in names}
    bad = [p for n in names for p in problems(n, scs[n])]
    if check:
        bad += ["%s.txt: %s" % (g, n) for g in GROUPS for n in group(g) if n not in known()]
        print("\n".join(bad) or "%d scenario(s) ok" % len(names))
        return 1 if bad else 0
    if bad or len(jobs(names)) != 1:
        raise SystemExit("; ".join(bad) or "these scenarios cannot share a client: " + " ".join(names))
    if sys.platform.startswith("linux") and not os.environ.get("DISPLAY"):
        print("no DISPLAY: start this under xvfb-run", file=sys.stderr)
        return 2
    if any(sc.server is not None for sc in scs.values()) and os.environ.get("MINECRAFT_EULA") != "true":  # client.py writes its server's eula.txt
        print("Read https://aka.ms/MinecraftEULA and set MINECRAFT_EULA=true if you accept it.", file=sys.stderr)
        return 2
    return run(names, scs)


def run(names, scs):
    jars = os.path.join(ROOT, "test-mods-ci", "client-" + names[0])  # gitignored
    settings = dict(NOPERF="1", JAR_ROOT=ROOT, SEARCH_EXTRA=jars, ALSOFT_DRIVERS="null", PYTHONUNBUFFERED="1")
    for key in ("VERIFY_EXTRA", "VERIFY_KEEP_SAVES", "VERIFY_CLIENT_DIR", "VERIFY_CLIENT_GRADLE", "VERIFY_NO_GROUP", "LAUNCH_FILE"):
        os.environ.pop(key, None)
    env = dict(os.environ, **settings)
    shutil.rmtree(OUT, ignore_errors=True)
    os.makedirs(OUT)
    suite_jars.download(manifest(names[0]), jars)
    client.JAR_ROOT, client.SEARCH = ROOT, [jars]
    for n in names:
        picked = [(ver, os.path.basename(path)) for ver, path in client.resolve(scs[n])[0]]
        want = {tuple(e["line"]): (e["line"][0], e["file"]) for e in manifest(n)["jars"]}
        if picked != [want[m] for m in map(tuple, scs[n].mods)]:
            raise SystemExit("client.py would not take the pinned files: %s" % picked)
    work = os.path.join(ROOT, "build", "devtools", "verify-client")
    results, printed = os.path.join(work, "report.txt"), os.path.join(work, "ci-output.txt")
    games = [os.path.join(ROOT, "run-verify-client", n) for n in names]
    servers = [os.path.join(ROOT, "run-verify-client", n + "-server") for n in names if scs[n].server is not None]
    for old in [results] + [os.path.join(work, n) for n in names] + [os.path.join(g, d) for g in games + servers for d in ("crash-reports", "logs/kubejs")]:
        shutil.rmtree(old, ignore_errors=True) if os.path.isdir(old) else os.path.exists(old) and os.remove(old)
    os.makedirs(work, exist_ok=True)
    with open(printed, "w", encoding="utf-8") as f:
        try:
            code = subprocess.run([sys.executable, os.path.join(HERE, "client.py"), "run"] + names, cwd=ROOT, env=env, stdout=f, stderr=subprocess.STDOUT,
                                  timeout=RUN_TIMEOUT).returncode
        except subprocess.TimeoutExpired:
            code = None
            for g in games:
                client.kill_client(g)
    read = ci_suite.read
    output, answers = read(printed), read(results)
    crashes = [c for g in games + servers for c in sorted(glob.glob(os.path.join(g, "crash-reports", "*.txt")))]
    summary, rows_out, logs = "", [], {}
    for n, g in zip(names, games):
        log = read(os.path.join(work, n, "latest.log")) or read(os.path.join(g, "logs", "latest.log"))
        logs.setdefault(log, []).append(n)
        if scs[n].server is not None:
            server_log = read(os.path.join(work, n, "server-latest.log"))
            logs.setdefault(server_log, []).append(n + ", its server")
            if not server_log.strip():
                answers = "\n".join(l for l in answers.splitlines() if l.split()[:1] != [n])  # no log of its server: no result
        bad, rows = judge(n, scs[n], code, output, answers, log)
        notes = ["%d screenshot(s), uploaded only on request (input screenshots)" % publish_shots(n, os.path.join(work, n), os.path.join(OUT, "shots"))]
        notes += [m.group(0) for m in re.finditer(r"=== \d+ legacy mod\(s\) failed to load[^\n]*", log)][:1]
        notes += [note for note in [client.fabric_note(scs[n].mods, log)] if note]
        summary += report(n, bad, rows, notes) + "\n"
        rows_out.append({"scenario": n, "status": "FAIL" if bad else "PASS", "problems": bad, "expects": [[no, a] for no, _, a in rows]})
    general = client_problems(code, [r["problems"] for r in rows_out], [client.crash_summary(c) or os.path.basename(c) for c in crashes])
    summary += "".join("- FAILED: the client: %s\n" % ci_suite.cell(p) for p in general)
    failed = general or any(r["problems"] for r in rows_out)
    with open(os.path.join(OUT, "result.json"), "w", encoding="utf-8") as f:
        json.dump({"status": "FAIL" if failed else "PASS", "client": general, "scenarios": rows_out}, f, indent=1)
    with open(os.path.join(OUT, "report.md"), "w", encoding="utf-8") as f:
        f.write(summary)
    start = "" if any(logs) else read(os.path.join(work, "launch", "gradle.log"))[-10000:] + read(os.path.join(work, names[0], "gradle.log"))[-10000:]
    with open(os.path.join(OUT, "log.txt"), "w", encoding="utf-8") as f:
        f.write("client.py:\n" + "\n".join(l[:ci_suite.LINE_CHARS] for l in output.splitlines()[-600:]) + "\n")
        f.write("".join("\ngame (%s):\n%s" % (", ".join(of), ci_suite.trim(log)) for log, of in logs.items()))
        f.write("".join(ci_suite.script_logs(g) for g in games + servers))
        f.write("".join("\ncrash report:\n" + ci_suite.trim(read(c)) for c in crashes[:3]) + start)
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as f:
            f.write(summary)
    print(summary.replace("::", ": :"))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
