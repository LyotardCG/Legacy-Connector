#!/usr/bin/env python3
"""Client pass over the Forge 1.20.1 corpus: does what loads on the headless server also render?

usage: corpus_client_1201.py <jar-dir> --results <server results.json> [--results ...] [--batch 20] [--only a,b] [--out DIR]
                             [--native-dir DIR] [--timeout 900] [--min-free-gb G] [--skip-done]

Takes the seed mods that tools/dev/corpus_run_1201.py measured as "loads" and starts one real client per batch (the screenshot test:
hidden window, all sound off, superflat world): it shows up to 12 blocks of every translated mod on a platform and up to 54 of its
items in an opened double chest, writes a screenshot of each, then quits. The layer's runtime problem collector (missing textures and
models after the model bake, items without a model, blocks without a blockstate model, display names that are raw keys) writes its
"Runtime problems" section to logs/legacyconnector-report.txt; this script reads it per mod.

One Gradle run per script (writeScreenshotTestLaunch), then every client is started from that java command in its own run folder
(run-corpus1201-client/cN). A batch that never finishes is split in halves down to the seed that breaks it.

Results: <out>/client-results.json (per seed jar: status client-ok, client-problems, client-fails or client-stuck; the problem counts
and examples of each of its mod ids), <out>/shots/cN/*.png, <out>/logs/cN.log and cN.report.txt.
"""
import sys as _sys; [_s.reconfigure(encoding="utf-8", errors="replace") for _s in (_sys.stdout, _sys.stderr) if hasattr(_s, "reconfigure")]  # Windows cp1252 consoles
import argparse
import json
import os
import pathlib
import re
import shutil
import subprocess
import sys
import time

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import corpus_run_1201 as cr  # noqa: E402  (jar index, dependency closure helpers, memory gate and locks)

ROOT = cr.ROOT
WINDOWS = cr.WINDOWS
SHOT_PROPS = ["-PshotScenario=full", "-PshotWorldType=minecraft:flat", "-PshotTour=0", "-PshotRenderDistance=4", "-PshotBlocksPerMod=12",
              "-PshotItemsPerMod=54", "-PshotWidth=960", "-PshotHeight=540", "-PshotHeap=3G"]
FINISHED = "Screenshot test finished"
OPTIONS = ("onboardAccessibility:false\npauseOnLostFocus:false\nnarrator:0\ntutorialStep:none\nrenderDistance:4\nsimulationDistance:5\n"
           + "".join("soundCategory_%s:0.0\n" % c for c in ("master", "music", "record", "weather", "block", "hostile", "neutral", "player", "ambient", "voice")))


def prepare(env):
    log = ROOT / "build/devtools/corpus-client-launch-gradle.log"
    log.parent.mkdir(parents=True, exist_ok=True)
    cmd = ([str(ROOT / "gradlew.bat")] if WINDOWS else ["./gradlew"]) + ["writeScreenshotTestLaunch", "-q", "--priority", "low", "--max-workers=2"] + SHOT_PROPS
    with open(log, "w", encoding="utf-8") as out:
        rc = subprocess.run(cmd, cwd=ROOT, env=env, stdout=out, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL).returncode
    launch, envfile = ROOT / "build/moddev/screenshotTestLaunch.txt", ROOT / "build/moddev/screenshotTestLaunchEnv.txt"
    if rc != 0 or not launch.exists():
        sys.exit("writeScreenshotTestLaunch failed, see %s" % log)
    argv = [l for l in launch.read_text(encoding="utf-8").splitlines() if l.strip()]
    extra = {}
    if envfile.exists():
        for l in envfile.read_text(encoding="utf-8").splitlines():
            if "=" in l:
                k, v = l.split("=", 1)
                extra[k] = v
    return argv, extra


def setup(rd, jars, natives):
    shutil.rmtree(rd, ignore_errors=True)
    (rd / "mods").mkdir(parents=True)
    for j in list(jars) + list(natives):
        shutil.copy2(j, rd / "mods" / j.name)
    (rd / "config").mkdir()
    (rd / "config/fml.toml").write_text("earlyWindowControl = false\n", encoding="utf-8")   # FML's early loading window would open on the desktop
    (rd / "options.txt").write_text(OPTIONS, encoding="utf-8")


def kill_tree(p):
    if WINDOWS:
        subprocess.run(["taskkill", "/T", "/F", "/PID", str(p.pid)], capture_output=True)
    else:
        p.kill()
    try:
        p.wait(timeout=30)
    except subprocess.TimeoutExpired:
        pass


def run_client(rd, launch, timeout):
    """Starts the client in rd and waits until it quits (the test ends with mc.stop()), a fatal error shows in the log, or the timeout."""
    cr.wait_for_memory()
    cr.take_lock()
    t0 = time.time()
    try:
        argv, extra = launch
        env = dict(os.environ)
        env.update(extra)
        if cr.SHARED_CACHE[0]:
            env["LEGACYCONNECTOR_SHARED_CACHE"] = cr.SHARED_CACHE[0]
        glog = rd.parent / (rd.name + "-out.log")
        with open(glog, "w", encoding="utf-8") as out:
            p = subprocess.Popen(argv, cwd=rd, env=env, stdout=out, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL,
                                 **({"creationflags": 0x4000} if WINDOWS else {"start_new_session": True}))   # below normal priority
            log = rd / "logs/latest.log"
            fatal_at = finished_at = None
            while True:
                try:
                    p.wait(timeout=5)
                    break
                except subprocess.TimeoutExpired:
                    pass
                text = log.read_text(encoding="utf-8", errors="replace") if log.exists() else ""
                now = time.time()
                if finished_at is None and FINISHED in text:
                    finished_at = now
                if fatal_at is None and any(m in text for m in cr.FATAL):
                    fatal_at = now
                # a client that said it is done, or crashed, gets a moment to write its log and report, then it is ended
                if (finished_at and now - finished_at > 60) or (fatal_at and now - fatal_at > 15) or now - t0 > timeout:
                    kill_tree(p)
                    break
        text = (rd / "logs/latest.log").read_text(encoding="utf-8", errors="replace") if (rd / "logs/latest.log").exists() else ""
        return text, glog.read_text(encoding="utf-8", errors="replace") if glog.exists() else "", time.time() - t0
    finally:
        cr.release_lock()


PROBLEMS = re.compile(r"^\s*problems (\S+): (.*)$")
CENSUS = re.compile(r"^\s*census (\S+): (.*)$")
EXAMPLE = re.compile(r"^\s{4}(\w+) (\S+?):(\S*)(?::|\s)(.*)$")


def runtime_problems(report):
    """{mod id: {"counts": {...}, "census": {...}, "examples": [...]}} from the report's Runtime problems section."""
    out = {}
    if not report.exists():
        return out
    text = report.read_text(encoding="utf-8", errors="replace")
    i = text.find("Runtime problems")
    if i < 0:
        return out
    cur = None
    for line in text[i:].splitlines()[1:]:
        m = CENSUS.match(line)
        if m:
            out.setdefault(m.group(1), {"counts": {}, "census": {}, "examples": []})["census"] = dict(kv.split("=", 1) for kv in m.group(2).split() if "=" in kv)
            continue
        m = PROBLEMS.match(line)
        if m:
            cur = m.group(1)
            out.setdefault(cur, {"counts": {}, "census": {}, "examples": []})["counts"] = {k: int(v) for k, v in (kv.split("=", 1) for kv in m.group(2).split() if "=" in kv) if v.isdigit()}
            continue
        if line.startswith("    ") and cur:
            if len(out[cur]["examples"]) < 12:
                out[cur]["examples"].append(line.strip())
            continue
        if line.startswith("total:") or (line and not line.startswith(" ")):
            break
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("dirs", nargs="+")
    ap.add_argument("--results", action="append", required=True, help="results.json of corpus_run_1201.py runs: their 'loads' seeds are tested")
    ap.add_argument("--batch", type=int, default=20)
    ap.add_argument("--only", default="")
    ap.add_argument("--out", default=str(ROOT / "build/devtools/c1201-client"))
    ap.add_argument("--native-dir", default="")
    ap.add_argument("--timeout", type=int, default=900)
    ap.add_argument("--min-free-gb", type=float, default=4.0)
    ap.add_argument("--skip-done", action="store_true")
    ap.add_argument("--shared-cache", default=os.environ.get("LEGACYCONNECTOR_SHARED_CACHE") or os.path.join(cr.tempfile.gettempdir(), "legacyconnector-corpus-cache"))
    a = ap.parse_args()
    cr.MIN_FREE_GB[0] = a.min_free_gb
    cr.SHARED_CACHE[0] = "" if a.shared_cache == "off" else str(pathlib.Path(a.shared_cache).resolve())
    out = pathlib.Path(a.out)
    for sub in ("logs", "shots"):
        (out / sub).mkdir(parents=True, exist_ok=True)
    ndir = pathlib.Path(a.native_dir) if a.native_dir else pathlib.Path(a.dirs[0]).resolve().parent / "test-mods-1201-native"
    libs = cr.load_libs()

    loads = set()
    for rf in a.results:
        for name, r in json.loads(pathlib.Path(rf).read_text(encoding="utf-8")).items():
            if r.get("status") == "loads":
                loads.add(name)
    index = {}
    for d in a.dirs:
        for p in sorted(pathlib.Path(d).resolve().rglob("*.jar")):
            info = cr.jar_info(p)
            if info and info["ids"]:
                index[p] = info
    lib_pk = cr.lib_packages(ndir, libs)
    icache = {}
    for p, i in index.items():
        i["deps"] |= cr.implicit_deps(p, i["ids"], lib_pk, icache) - i["ids"]
    by_id = {}
    for p, i in index.items():
        for mid in i["ids"]:
            if mid not in by_id or cr.vkey(i["version"]) > cr.vkey(index[by_id[mid]]["version"]):
                by_id[mid] = p

    def add_native(d, natives):
        nj = cr.native_jar(libs.get(d) or cr.LANG_NATIVES[d], ndir) if (d in libs or d in cr.LANG_NATIVES) else None
        if not nj:
            return False
        if nj not in natives:
            natives[nj] = 1
            for nd in sorted(cr.native_deps(nj)):
                add_native(nd, natives)
        return True

    def closure(seed):
        jars, natives, todo = {}, {}, [seed]
        while todo:
            p = todo.pop()
            if p in jars:
                continue
            jars[p] = 1
            for d in index[p]["deps"]:
                if not add_native(d, natives) and d in by_id:
                    todo.append(by_id[d])
        return jars, natives

    seeds = [p for p in index if p.name in loads]
    if a.only:
        fr = [f.lower() for f in a.only.split(",")]
        seeds = [p for p in seeds if any(f in p.name.lower() for f in fr)]
    resfile = out / "client-results.json"
    results = json.loads(resfile.read_text(encoding="utf-8")) if resfile.exists() else {}
    if a.skip_done:
        seeds = [p for p in seeds if p.name not in results]
    print("client seeds: %d" % len(seeds), flush=True)

    penv = dict(os.environ)
    if cr.SHARED_CACHE[0]:
        penv["LEGACYCONNECTOR_SHARED_CACHE"] = cr.SHARED_CACHE[0]
    launch = prepare(penv)
    counter = [len(list((ROOT / "run-corpus1201-client").glob("c*-out.log")))] if (ROOT / "run-corpus1201-client").exists() else [0]

    def measure(batch):
        jars, natives = {}, {}
        for s in batch:
            j, n = closure(s)
            jars.update(j)
            natives.update(n)
        counter[0] += 1
        name = "c%d" % counter[0]
        rd = ROOT / "run-corpus1201-client" / name
        setup(rd, jars, natives)
        text, glog, secs = run_client(rd, launch, a.timeout)
        done = FINISHED in text
        for f, dst in ((rd / "logs/latest.log", out / "logs" / (name + ".log")), (rd / "logs/legacyconnector-report.txt", out / "logs" / (name + ".report.txt"))):
            if f.exists():
                shutil.copy2(f, dst)
        if (rd / "shots").exists():
            shutil.copytree(rd / "shots", out / "shots" / name, dirs_exist_ok=True)
        print("  client %s (%d seeds, %d jars, %ds): %s" % (name, len(batch), len(jars) + len(natives), secs, "finished" if done else "did not finish"), flush=True)
        if not done and len(batch) > 1:
            h = len(batch) // 2
            measure(batch[:h])
            measure(batch[h:])
            return
        probs = runtime_problems(rd / "logs/legacyconnector-report.txt")
        for s in batch:
            mods = {m: probs[m] for m in sorted(index[s]["ids"]) if m in probs}
            total = sum(v for m in mods.values() for k, v in m["counts"].items() if k != "total")
            if not done:
                r = {"status": "client-fails" if cr.crash_cause(text) else "client-stuck", "cause": cr.crash_cause(text) or cr.diagnose(text, glog) or "did not finish"}
            else:
                r = {"status": "client-problems" if total else "client-ok"}
            r.update(run=name, mods=mods)
            results[s.name] = r
        resfile.write_text(json.dumps(results, indent=1), encoding="utf-8")

    for i in range(0, len(seeds), a.batch):
        b = seeds[i:i + a.batch]
        print("batch %d-%d of %d" % (i + 1, i + len(b), len(seeds)), flush=True)
        measure(b)
    st = {}
    for r in results.values():
        st[r["status"]] = st.get(r["status"], 0) + 1
    print("done:", st)


if __name__ == "__main__":
    main()
