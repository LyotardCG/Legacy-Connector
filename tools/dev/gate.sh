#!/bin/bash
# The merge gate with quiet output: compileJava (incremental), generateShimIndex, check. Prints one line for the run and, on failure, only the
# compiler errors / failed tests (the full log stays in build/devtools/gate.log). Made for agents: the raw Gradle output is hundreds of
# warning lines per run.   usage: tools/dev/gate.sh [compile|index|check ...]   (default: all three)
# The steps run in ONE Gradle invocation with --continue, so one run reports every failing task; the failed stage is read from the task that failed.
# The LAST line is always `gate: ok` or `gate: FAILED (<stage>)` and the exit code is non-zero on failure. A pipe hides the exit code:
# `bash tools/dev/gate.sh | tail -3 && next` runs `next` even when the gate failed. Check the last line, do not chain after a pipe
# (or run `set -o pipefail` first, or `bash tools/dev/gate.sh > out.txt; tail -1 out.txt`).
# JDK: $JAVA_HOME_21, else a $JAVA_HOME that is a JDK 21, else the usual install folders.
cd "$(dirname "$0")/../.." || exit 1
is21() { [ -n "$1" ] && { [ -x "$1/bin/java" ] || [ -x "$1/bin/java.exe" ]; } && "$1/bin/java" -version 2>&1 | grep -q 'version "21'; }
if [ -n "$JAVA_HOME_21" ]; then export JAVA_HOME="$JAVA_HOME_21"
elif ! is21 "$JAVA_HOME"; then
  for j in "C:/Program Files/Java/jdk-21" "$(/usr/libexec/java_home -v 21 2>/dev/null)" "C:/scoop/apps/gradle"/*/jdks/*21* "$HOME"/scoop/apps/gradle/*/jdks/*21*; do
    if is21 "$j"; then export JAVA_HOME="$j"; break; fi
  done
fi
mkdir -p build/devtools; LOG=build/devtools/gate.log; : > "$LOG"
steps=("$@"); [ ${#steps[@]} -eq 0 ] && steps=(compile index check)
tasks=()
for s in "${steps[@]}"; do
  case "$s" in compile) tasks+=(compileJava);; index) tasks+=(generateShimIndex);; check) tasks+=(check);; *) echo "unknown step $s"; echo "gate: FAILED (unknown step $s)"; exit 2;; esac
done
start=$(date +%s)
# --no-build-cache: the loader tests read ../build/classes without declaring it (a cached result could be stale), and the shared cache's lock is
# held by whichever other worktree's Gradle uses it, which failed gates that had nothing wrong
if ./gradlew "${tasks[@]}" --continue -q --no-build-cache >> "$LOG" 2>&1; then
  echo "gate ${steps[*]}: ok ($(( $(date +%s) - start )) s)"
  echo "gate: ok"
  exit 0
fi
# --continue runs the remaining independent tasks past a failure, so one run reports every failure; name the earliest stage that failed
failed=check
if grep -qE "task ':(loader:)?compileJava'|Compilation failed" "$LOG"; then failed=compile
elif grep -qE "task ':generateShimIndex'|phantom field" "$LOG"; then failed=index; fi
echo "gate ${steps[*]}: FAILED ($(( $(date +%s) - start )) s)"
grep -E "error:|FAILED|What went wrong|phantom field|mod-specific|AssertionFailedError|expected:" -A4 "$LOG" | grep -v -E "^\s*$|warning:" | head -60
echo "gate: FAILED ($failed)"
exit 1
