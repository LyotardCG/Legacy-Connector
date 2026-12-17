#!/bin/zsh
# One batch of 1.20.1 mods in a headless client (Docker, no window): title screen, world, first minute, screenshot, log.
#   LC_SESSION=b tools/dev/client-batch.sh <batch-name> <jar> [<jar> ...]
# Needs the jars (absolute paths or relative to the cwd). Results: build/devtools/client-batch/<batch>/{latest.log,shot.png,result.txt}
# result.txt: one line "reached=title|world|none ..." plus the loader's report and the first errors. Never opens a window.
cd "$(dirname "$0")/../.."
name=$1; shift
[ -z "$name" -o $# -eq 0 ] && { sed -n 2,6p "$0"; exit 1; }
export LC_SESSION=${LC_SESSION:-b}
out=build/devtools/client-batch/$name; rm -rf $out; mkdir -p $out
WORK="$HOME/.cache/legacyconnector-docker/work-$LC_SESSION"
rm -rf run/mods; mkdir -p run/mods
for j in "$@"; do cp -L "$j" run/mods/; done
rm -rf "$WORK/run-screenshots/.legacyconnector/cache" 2>/dev/null
docker volume rm legacyconnector-cache-$LC_SESSION >/dev/null 2>&1   # translation cache lives in this volume
export GRADLE_ARGS="${GRADLE_ARGS:--PshotHeap=3G}" RENDER=${RENDER:-4} WIDTH=${WIDTH:-854} HEIGHT=${HEIGHT:-480}
tools/dev/session.sh start .
t0=$(date +%s)
state=none
LOG="$WORK/run-screenshots/logs/latest.log"
for i in $(seq 1 ${WAIT:-180}); do
  sleep 5
  grep -q "BUILD FAILED" build/devtools/session-$LC_SESSION.log "$WORK/build/devtools/screenshottest.log" 2>/dev/null && { state=buildfail; break; }
  [ -f "$LOG" ] || continue
  grep -q "Caught error loading resourcepacks\|Failed to start\|Minecraft Crash Report\|crash-reports" "$LOG" && { state=crash; break; }
  r=$(TIMEOUT=3 tools/dev/session.sh send info 2>/dev/null | head -c 300)
  [[ $r == *player* || $r == *world* || $r == *pos* ]] && { state=world; break; }
done
if [[ $state == world ]]; then
  TIMEOUT=60 tools/dev/session.sh send wait 1200 >/dev/null 2>&1   # about a minute in the world
  TIMEOUT=60 tools/dev/session.sh shot batch >/dev/null 2>&1
  cp "$WORK/run-screenshots/control/out/batch.png" $out/shot.png 2>/dev/null
fi
cp "$LOG" $out/latest.log 2>/dev/null
cp "$WORK/run-screenshots/logs/"*.txt $out/ 2>/dev/null
tools/dev/session.sh stop >/dev/null 2>&1
sleep 5; docker ps -q --filter ancestor=legacyconnector-headless | head -0
echo "batch=$name mods=$# state=$state seconds=$(( $(date +%s) - t0 ))" | tee $out/result.txt
grep -c "ERROR" $out/latest.log 2>/dev/null | sed 's/^/errors in log: /' | tee -a $out/result.txt
