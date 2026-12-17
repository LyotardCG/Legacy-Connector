#!/usr/bin/env bash
# Chunk generation benchmark on a headless server (no window, no player): tools/dev/server-scripts/scenarios/chunkgen-bench.js loads a fresh
# square of chunks in each level and logs one "CHUNKBENCH" line per level (chunks per second, the server thread's mean and max tick while the
# workers generate). Use it before and after worldgen changes (docs/wiki/Performance.md, "Chunk generation").
#
# usage: tools/dev/chunkgen-bench.sh <run dir> [dims] [radius=6] [extra gradle args...]
#   run dir: a game directory with mods/ (e.g. run-wg); its world is deleted first, the translation cache is kept
#   dims: comma separated level ids, "" for the overworld and every legacy mod dimension, "none" for no generation phase
# WALK=<seconds> adds a phase where a player flies over fresh land (WALK_SPEED blocks/s, default 10; WALK_DIMS levels, default the
# overworld) and reports the server's tick times meanwhile; HOP=<ticks> teleports it 1000 blocks on every that many ticks (stress).
# TIMEOUT=<seconds per level> (default 240).
# JFR=<file.jfr> records the run with Java Flight Recorder (java tools/dev/perf/JfrLayer.java <file>; JfrWindow.java for one phase).
set -e
cd "$(dirname "$0")/../.."
if [ -z "$JAVA_HOME" ] || ! "$JAVA_HOME/bin/java" -version 2>&1 | grep -q '"21'; then
  for j in "C:/Program Files/Java/jdk-21" /usr/lib/jvm/java-21-openjdk*; do [ -x "$j/bin/java" ] && { export JAVA_HOME="$j"; break; }; done
fi
dir="$1"; dims="$2"; radius="${3:-6}"; shift 3 2>/dev/null || shift $#
[ -z "$dir" ] && { sed -n 2,10p "$0"; exit 1; }
rm -rf "$dir/world"
mkdir -p build/devtools "$dir/logs"
props="bench.radius=$radius;bench.timeout=${TIMEOUT:-240};bench.walk=${WALK:-0};bench.walkSpeed=${WALK_SPEED:-10};bench.walkDims=${WALK_DIMS:-minecraft:overworld};bench.hop=${HOP:-0}"
[ -n "$dims" ] && props="$props;bench.dims=$dims"
script="build/devtools/chunkgen-bench.js"
cat tools/dev/server-scripts/lib.js tools/dev/server-scripts/scenarios/chunkgen-bench.js > "$script"
extra=()
[ -n "$JFR" ] && extra+=("-Pjfr=$JFR")
./gradlew --max-workers=2 runServerSubTest "-PsubTestDir=$dir" -PselfTests=false -PautostopTicks=200000 -PserverTickScriptFrom=40 \
  "-PserverTickScript=$PWD/$script" "-PsysProps=$props" -PmsptLog=200 "${extra[@]}" "$@" \
  > "build/devtools/chunkgen-bench-run.log" 2>&1 || true
grep -h "CHUNKBENCH\|CHUNKWALK\|MSPT over" "$dir/logs/latest.log" | cut -c1-300
