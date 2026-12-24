#!/usr/bin/env bash
# Unattended regression runner for the headless server self test. See docs/wiki/Development.md ("Regression suites").
# usage: tools/dev/verify.sh [--update] [--list] [--resume <run-id>] [suite ...]      (no suite = all of tools/dev/verify/suites/*.txt)
# Every run has an id (printed first, with the git revision). Each suite's result is written to build/devtools/verify-<suite>-result.json the moment it finishes, so a run
# that dies midway loses nothing: `--resume <run-id> [same suites]` skips suites that already finished in that run at the same revision (SETUP, SKIP and timed-out suites run
# again) and prints the full table at the end. `python tools/dev/verify/verify.py report --run <id>` rebuilds the table of a run (also a dead one) without running anything.
# Test hooks: VERIFY_FAKE=<dir> reads <dir>/<suite>.log instead of resolving jars and starting a server; VERIFY_FAKE_DIE_AFTER=<n> exits abruptly after n suites run.
# --list: dry run, only prints which jar each suite line resolves to (status ok|missing|setup, see tools/dev/verify/picker.py); starts nothing.
# Speed: one Gradle run (writeServerSubTestLaunch) builds the game and writes the server's java command; each suite then starts that command
# itself instead of a Gradle run of its own (~35 s each). The ticks left after the self tests run at full speed (-PautostopSprint).
# VERIFY_GRADLE=1: a Gradle run per suite as before; VERIFY_SPRINT=0: no sprint. 1.2.5 suites (-Pmappings125) always run through Gradle.
# Env: VERIFY_COPY (folders copied into each run folder, e.g. a pack's kubejs/), GRADLE_EXTRA (extra Gradle arguments, e.g. "-Pjfr=C:/tmp/a.jfr -PmsptLog=600 -PmemoryLog"), JAR_ROOT (main checkout holding the gitignored jar folders), AUTOSTOP (ticks, default 700), SUITE_TIMEOUT (seconds, default 900).
# VERIFY_JOBS (suites at once, default 1; each takes one of the machine's server slots: use 3 only where there is memory for three servers).
set -u
cd "$(dirname "$0")/../.."
ROOT="$PWD"
export JAVA_HOME="${JAVA_HOME:-C:/Program Files/Java/jdk-21}"
# the gitignored jar folders live in the MAIN checkout: the parent of the shared .git directory (also from inside a worktree); JAR_ROOT overrides
if [ -z "${JAR_ROOT:-}" ]; then
  JAR_ROOT="$(cd "$(git rev-parse --git-common-dir 2>/dev/null)/.." 2>/dev/null && pwd)" || JAR_ROOT="$ROOT"
fi
PY="${PYTHON:-python}"
# Linux/macOS runners have no cygpath: paths are already native there, so it passes its path arguments through unchanged
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) WINHOST=1 ;; *) WINHOST=0 ;; esac
if [ "$WINHOST" = 0 ] && ! command -v cygpath >/dev/null 2>&1; then cygpath() { local a; for a in "$@"; do case "$a" in -*) ;; *) printf '%s\n' "$a" ;; esac; done; }; fi
SUITES_DIR=tools/dev/verify/suites
BASELINE=tools/dev/verify/baseline.json
TIMEOUT="${SUITE_TIMEOUT:-900}"
AUTOSTOP="${AUTOSTOP:-700}"
SEARCH="${SEARCH_EXTRA:-} test-mods-172 test-mods-1102 test-mods-194 test-mods-189 test-mods-audit/1.7.10 test-mods-audit/1.12.2 test-mods-audit/1.6.4 test-mods-audit/1.5.2 test-mods-audit/1.4.7 test-mods-audit/1.2.5 test-mods-audit/b1.7.3 test-mods-1201 test-mods-1201-corpus test-mods-1165 run-servertest/mods test-mods-issues/344 test-mods-issues/298 test-mods-issues test-mods test-mods2 test-mods3 test-mods-1122 test-mods-1112 test-mods-147 test-mods-152 test-mods-164 test-mods-1710-extra test-mods-1201-a test-mods-1201-terramity test-mods-b173 run-subtest/mods run-subtest/mods.aside-20261113 run-screenshots/mods run-screenshots/mods.aside-20261113 test-mods-mcarchive/b1.7.3 test-mods-mcarchive/1.2.5"
# read-only jar folders outside the checkout (absolute): ATM 9 holds the 1.20.1 mods, ATM 10 the native 1.21.1 libraries a 1.20.1 mod needs (suite lines `lib <fragment>`)
# (on a machine without them the 1.20.1 corpus folder of the main checkout is used; a suite whose jars are absent reports MISSING per jar)
ATM9_SET="${ATM9_MODS:-}"; ATM10_SET="${ATM10_MODS:-}"
ATM9_MODS="${ATM9_MODS:-X:/Modded games/Prism Launcher/instances/ATM 9 20026/minecraft/mods}"
ATM10_MODS="${ATM10_MODS:-X:/Modded games/Prism Launcher/instances/ATM10 2026/minecraft/mods}"
[ -d "$ATM9_MODS" ] || ATM9_MODS="$JAR_ROOT/test-mods-1201-corpus"
# Jar folders outside the checkout. SEARCH_EXTRA entries (searched first; separated by ';', or one folder when the whole value is a folder, so
# paths with spaces work, else by spaces as before) and SEARCH entries may be absolute (/x, C:/x, C:\x):
# those are used as they are, relative ones lie under $JAR_ROOT. VERIFY_JAR_DIRS (separated by newlines or ';', so spaces in names work) and
# the gitignored tools/dev/verify/jar-dirs.local (one folder per line, '#' comments; `lib=<dir>` / `atm9=<dir>` set the lib and ATM 9 folders
# unless ATM10_MODS / ATM9_MODS are set) add absolute folders searched after SEARCH. Example: tools/dev/verify/jar-dirs.example.
is_abs_dir() { case "$1" in /*|[A-Za-z]:[\\/]*|[\\/][\\/]*) return 0;; esac; return 1; }
EXTRA_DIRS=()
add_dir_lines() { # add_dir_lines <is-local-file>: reads folder lines on stdin
  local d
  while IFS= read -r d || [ -n "$d" ]; do
    d="${d%$'\r'}"; d="${d#"${d%%[![:space:]]*}"}"; d="${d%"${d##*[![:space:]]}"}"
    case "$d" in ''|'#'*) continue;; esac
    if [ "$1" = 1 ]; then
      case "$d" in
        lib=*) [ -z "${ATM10_SET:-}" ] && ATM10_MODS="${d#lib=}"; continue;;
        atm9=*) [ -z "${ATM9_SET:-}" ] && ATM9_MODS="${d#atm9=}"; continue;;
      esac
    fi
    EXTRA_DIRS+=("$d")
  done
}
JAR_DIRS_LOCAL="$ROOT/tools/dev/verify/jar-dirs.local"; [ -f "$JAR_DIRS_LOCAL" ] || JAR_DIRS_LOCAL="$JAR_ROOT/tools/dev/verify/jar-dirs.local"  # a worktree uses the main checkout's file
[ -n "${VERIFY_JAR_DIRS:-}" ] && add_dir_lines 0 < <(printf '%s\n' "$VERIFY_JAR_DIRS" | tr ';' '\n')
[ -f "$JAR_DIRS_LOCAL" ] && add_dir_lines 1 < "$JAR_DIRS_LOCAL"

update=""; listonly=""; names=(); resume=""; expect_run=""
for a in "$@"; do
  if [ -n "$expect_run" ]; then resume="$a"; expect_run=""; continue; fi
  case "$a" in --update) update="--update";; --list) listonly=1;; --resume) expect_run=1;; --resume=*) resume="${a#--resume=}";; *) names+=("$a");; esac
done
if [ -n "$expect_run" ]; then echo "--resume needs a run id" >&2; exit 2; fi
if [ ${#names[@]} -eq 0 ]; then for f in $SUITES_DIR/*.txt; do names+=("$(basename "$f" .txt)"); done; fi

mkdir -p build/devtools run-verify
RESULTS=build/devtools/verify-results.json
RDIR=build/devtools
REV="$(git rev-parse HEAD 2>/dev/null || echo unknown)"
RUN_ID="${resume:-$(date +%Y%m%d-%H%M%S)}"
ran=0

# resolve_suites <suite file ...>: TSV `suite status ver fragment path note`, one line per suite line. The picker (tools/dev/verify/picker.py)
# prefers jars from a folder or file name of the line's Minecraft version, never picks a jar labelled with another version, and reports
# `setup` when a pick is ambiguous (see its docstring).
resolve_suites() {
  local search=() d extra=()
  if [[ "${SEARCH_EXTRA:-}" == *";"* ]]; then IFS=';' read -r -a extra <<< "$SEARCH_EXTRA"
  elif [ -n "${SEARCH_EXTRA:-}" ] && { [ -d "$SEARCH_EXTRA" ] || [ -d "$JAR_ROOT/$SEARCH_EXTRA" ]; }; then extra=("$SEARCH_EXTRA")
  else read -r -a extra <<< "${SEARCH_EXTRA:-}"; fi
  for d in ${extra[@]+"${extra[@]}"}; do [ -n "$d" ] || continue; if is_abs_dir "$d"; then search+=("$d"); else search+=("$JAR_ROOT/$d"); fi; done
  for d in $SEARCH; do if is_abs_dir "$d"; then search+=("$d"); else search+=("$JAR_ROOT/$d"); fi; done
  search+=(${EXTRA_DIRS[@]+"${EXTRA_DIRS[@]}"})
  "$PY" tools/dev/verify/picker.py resolve --search "${search[@]}" --big "$JAR_ROOT/1.12.2 test mods" --atm9 "$ATM9_MODS" --lib "$ATM10_MODS" -- "$@"
}

# kill only the server java of THIS worktree (its program-args file lives under this checkout's build directory)
kill_server() {
  if [ "$WINHOST" = 0 ]; then "$PY" "$ROOT/tools/dev/verify/kill_java.py" server "$ROOT" >&2 2>/dev/null; return 0; fi  # Linux/macOS
  powershell -NoProfile -ExecutionPolicy Bypass -File "$(cygpath -w "$ROOT/tools/dev/verify/kill-server.ps1")" -Root "$(cygpath -w "$ROOT")" >&2 2>/dev/null
}

# server slots shared by all workers on the machine (at most three headless servers at once): take one before a server start, always release it
SLOTS="${VERIFY_SLOTS:-/tmp/legacyconnector-server.lock /tmp/legacyconnector-server.lock.2 /tmp/legacyconnector-server.lock.3}"
MYSLOT=""
take_slot() { local sl; while :; do for sl in $SLOTS; do if mkdir "$sl" 2>/dev/null; then MYSLOT="$sl"; return; fi; done; sleep 5; done; }
drop_slot() { [ -n "$MYSLOT" ] && rmdir "$MYSLOT" 2>/dev/null; MYSLOT=""; }
trap 'drop_slot' EXIT

emit() { # emit <suite> <json object>: the suite's result file is written right away (resumable runs)
  printf '%s' "$2" | "$PY" tools/dev/verify/verify.py result-write "$RDIR" "$1" "$RUN_ID" "$REV"
}

if [ -n "$listonly" ]; then
  files=(); for s in "${names[@]}"; do if [ -f "$SUITES_DIR/$s.txt" ]; then files+=("$SUITES_DIR/$s.txt"); else echo "unknown suite $s" >&2; fi; done
  [ ${#files[@]} -gt 0 ] && resolve_suites "${files[@]}" | tr -d '\r' | awk -F'\t' '{printf "%-18s %-8s %-7s %-34s %s%s\n", $1, $2, $3, $4, $5, ($6==""?"":"   NOTE: " $6)}'
  exit 0
fi

echo "verify run $RUN_ID at $REV${resume:+ (resumed)}: ${names[*]}" >&2
sprint=(-PautostopSprint); [ "${VERIFY_SPRINT:-1}" = 0 ] && sprint=()
LAUNCH=build/moddev/serverSubTestLaunch.txt; direct=""
if [ -z "${VERIFY_FAKE:-}" ] && [ "${VERIFY_GRADLE:-}" != 1 ]; then
  mkdir -p build/devtools
  if ./gradlew writeServerSubTestLaunch "-PautostopTicks=$AUTOSTOP" ${sprint[@]+"${sprint[@]}"} ${GRADLE_EXTRA:-} > build/devtools/verify-launch-gradle.log 2>&1 && [ -s "$LAUNCH" ]; then
    direct=1
  else
    echo "writeServerSubTestLaunch failed (build/devtools/verify-launch-gradle.log): one Gradle run per suite" >&2
  fi
fi
# one suite's server run and result (after its jars are picked): run_suite <suite> <index> <suite file> <chosen-jars file> <parallel|alone>
run_suite() {
  local s="$1" idx="$2" file="$3" chosen="$4" mode="$5" D glog gpid start timedout note lt c e ver j kv
  D="run-verify/$s"
  rm -rf "$D/mods" "$D/world" "$D/config" "$D/crash-reports" "$D/logs" "$D/.legacyconnector/cache"
  mkdir -p "$D/mods" "$D/logs"
  cp -f "$chosen" "$D/logs/verify-jars.txt"
  for e in "${jars[@]}"; do
    ver="${e%%|*}"; j="${e#*|}"
    if [ "$ver" = "lib" ]; then cp -f "$j" "$D/mods/"; else mkdir -p "$D/mods/$ver"; cp -f "$j" "$D/mods/$ver/"; fi
  done
  # VERIFY_COPY: folders copied into the run folder as they are (a pack's kubejs/ or config/), so the pack's own files are never edited
  for c in ${VERIFY_COPY:-}; do [ -d "$c" ] && { rm -rf "$D/$(basename "$c")"; cp -r "$c" "$D/"; }; done
  [ -f "$JAR_ROOT/run-subtest/eula.txt" ] && cp -f "$JAR_ROOT/run-subtest/eula.txt" "$D/eula.txt" || echo "eula=true" > "$D/eula.txt"
  if [ -f "$JAR_ROOT/run-subtest/server.properties" ]; then
    sed -e "s/^server-port=.*/server-port=$((${VERIFY_PORT_BASE:-25570}+idx))/" -e "s/^query.port=.*/query.port=$((${VERIFY_PORT_BASE:-25570}+idx))/" -e "s/^rcon.port=.*/rcon.port=$((${VERIFY_PORT_BASE:-25570}+100+idx))/" \
        -e "s/^level-seed=.*/level-seed=1710/" "$JAR_ROOT/run-subtest/server.properties" > "$D/server.properties"
  else
    printf 'server-port=%s\nlevel-seed=1710\nonline-mode=false\n' $((${VERIFY_PORT_BASE:-25570}+idx)) > "$D/server.properties"
  fi
  # a suite file may name the world type of its world: a line `# level-type: <preset id>` (world type suites, tools/dev/agent-tasks/world-types.md)
  lt="$(grep -m1 -E '^# level-type:' "$file" | sed -e 's/^# level-type:[[:space:]]*//' -e 's/[[:space:]]*$//' | tr -d '\r')"
  if [ -n "$lt" ]; then sed -i '/^level-type=/d' "$D/server.properties"; echo "level-type=${lt//:/\\:}" >> "$D/server.properties"; fi
  # the dimension self test of big packs blocks the main thread for longer than the 60 s watchdog: never let it kill the test run
  sed -i '/^max-tick-time=/d' "$D/server.properties"; echo "max-tick-time=-1" >> "$D/server.properties"

  glog="build/devtools/verify-$s-gradle.log"
  [ -n "${VERIFY_NOLOCK:-}" ] || take_slot
  if [ -n "${LEGACYCONNECTOR_SHARED_CACHE:-}" ]; then echo "shared translation cache: $LEGACYCONNECTOR_SHARED_CACHE"; fi  # passed to the game as -Dlegacyconnector.sharedCache by build.gradle
  if [ -n "$direct" ] && [ ${#extra[@]} -eq 0 ]; then
    # the game directory is the working directory (the program arguments say --gameDir .); MSYS must not rewrite the Windows arguments
    mapfile -t cmd < <(tr -d '\r' < "$LAUNCH")
    cmd[0]="$(cygpath -u "${cmd[0]}")"
    ( cd "$D" && while IFS= read -r kv; do [ -n "$kv" ] && export "$kv"; done < <(tr -d '\r' < "$ROOT/build/moddev/serverSubTestLaunchEnv.txt" 2>/dev/null)
      MSYS2_ARG_CONV_EXCL='*' exec "${cmd[@]}" ) > "$glog" 2>&1 < /dev/null &
  else
    ./gradlew runServerSubTest "-PsubTestDir=$D" "-PautostopTicks=$AUTOSTOP" ${sprint[@]+"${sprint[@]}"} ${extra[@]+"${extra[@]}"} ${GRADLE_EXTRA:-} > "$glog" 2>&1 &
  fi
  gpid=$!
  start=$SECONDS; timedout=""
  while kill -0 $gpid 2>/dev/null; do
    if [ $((SECONDS-start)) -ge "$TIMEOUT" ]; then timedout="timed out after ${TIMEOUT}s"; break; fi
    sleep 5
  done
  if [ -n "$timedout" ]; then if [ "$mode" = parallel ]; then kill $gpid 2>/dev/null; else kill_server; sleep 5; kill $gpid 2>/dev/null; fi; fi
  wait $gpid 2>/dev/null
  [ "$mode" = parallel ] || kill_server
  drop_slot

  # latest.log rotates at midnight; the per-launch capture retains every startup and self-test line.
  "$PY" tools/dev/verify/verify.py parse "$glog" "$D/crash-reports" "$D/logs/legacyconnector-degraded.txt" > "build/devtools/verify-$s-metrics.json"
  note=""; [ -n "$timedout" ] && note="$timedout"
  "$PY" - "$s" "build/devtools/verify-$s-metrics.json" "$note" > "$RESULTS.$s.tmp" <<'PYEOF'
import json, sys
print(json.dumps({"suite": sys.argv[1], "metrics": json.load(open(sys.argv[2])), **({"note": sys.argv[3]} if sys.argv[3] else {})}))
PYEOF
  emit "$s" "$(cat "$RESULTS.$s.tmp")"; rm -f "$RESULTS.$s.tmp"
}

JOBS="${VERIFY_JOBS:-1}"
idx=0
for s in "${names[@]}"; do
  idx=$((idx+1))
  file="$SUITES_DIR/$s.txt"
  if [ ! -f "$file" ]; then echo "unknown suite $s" >&2; emit "$s" "{\"suite\":\"$s\",\"skipped\":\"suite file\"}"; continue; fi
  if [ -n "$resume" ] && "$PY" tools/dev/verify/verify.py resume-check "$RDIR" "$s" "$RUN_ID" "$REV"; then echo "=== suite $s (already finished in run $RUN_ID, skipped)" >&2; continue; fi
  if [ -n "${VERIFY_FAKE_DIE_AFTER:-}" ] && [ "$ran" -ge "$VERIFY_FAKE_DIE_AFTER" ]; then echo "VERIFY_FAKE_DIE_AFTER: dying after $ran suites" >&2; exit 137; fi
  ran=$((ran+1))
  echo "=== suite $s" >&2
  if [ -n "${VERIFY_FAKE:-}" ]; then
    D="run-verify/$s"; mkdir -p "$D/logs" "$D/crash-reports"
    if [ -f "$VERIFY_FAKE/$s.log" ]; then cp -f "$VERIFY_FAKE/$s.log" "$D/logs/latest.log"; else : > "$D/logs/latest.log"; fi
    "$PY" tools/dev/verify/verify.py parse "$D/logs/latest.log" "$D/crash-reports" > "build/devtools/verify-$s-metrics.json"
    emit "$s" "$("$PY" -c 'import json,sys; print(json.dumps({"suite": sys.argv[1], "metrics": json.load(open(sys.argv[2]))}))' "$s" "build/devtools/verify-$s-metrics.json")"
    continue
  fi
  jars=(); missing=""; setup=""
  chosen="build/devtools/verify-$s-jars.txt"; : > "$chosen"
  while IFS=$'\t' read -r _ status ver frag j note; do
    j="${j%$'\r'}"; note="${note%$'\r'}"
    echo "  jar [$status] $ver $frag -> ${j:-<none>}${note:+   NOTE: $note}" | tee -a "$chosen" >&2
    case "$status" in
      missing) missing="$missing $frag";;
      setup) setup="$setup $frag";;
      *) jars+=("$ver|$j");;
    esac
  done < <(resolve_suites "$file")
  if [ -n "$setup" ]; then echo "  SETUP: ambiguous jar pick, or a pinned jar absent while another build of it is there, for:$setup (see the NOTE lines above; fix the suite file or the jar folders)" >&2; emit "$s" "{\"suite\":\"$s\",\"setup\":\"${setup# }\"}"; continue; fi
  if [ -n "$missing" ]; then echo "  skipped, missing:$missing" >&2; emit "$s" "{\"suite\":\"$s\",\"skipped\":\"${missing# }\"}"; continue; fi

  # Minecraft 1.2.5 is on by default; a dev build has no join table unless -Pmappings125 puts it on the classpath
  extra=(); for e in "${jars[@]}"; do [ "${e%%|*}" = "1.2.5" ] && extra=("-Pmappings125"); done
  # VERIFY_JOBS=N: up to N suites at once, each with its own server slot and port (only where there is memory for N servers).
  # A suite that needs a Gradle run of its own (1.2.5) runs alone: stopping a Gradle-started server stops every server of this checkout.
  if [ "$JOBS" -gt 1 ] && [ -n "$direct" ] && [ ${#extra[@]} -eq 0 ]; then
    while [ "$(jobs -rp | wc -l)" -ge "$JOBS" ]; do wait -n 2>/dev/null || sleep 1; done
    run_suite "$s" "$idx" "$file" "$chosen" parallel &
  else
    wait
    run_suite "$s" "$idx" "$file" "$chosen" alone
  fi
done
wait

# the table covers every named suite, those finished earlier in a resumed run included
"$PY" tools/dev/verify/verify.py collect "$RDIR" "$RUN_ID" "${names[@]}" > "$RESULTS"
echo "verify run $RUN_ID done (rebuild this table later: python tools/dev/verify/verify.py report --run $RUN_ID)" >&2
"$PY" tools/dev/verify/verify.py report "$BASELINE" "$RESULTS" $update | tee build/devtools/verify-report.txt
rc=${PIPESTATUS[0]}
mkdir -p build/devtools
exit $rc
