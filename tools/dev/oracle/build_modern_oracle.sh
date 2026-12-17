#!/bin/sh
# Modern vanilla oracle for 1.16.5 to 1.21.1 (wiki Development, "Modern vanilla oracle"): fetches Mojang's server jar and official
# mappings of each version (fetch_modern.py, SHA-1 checked), remaps the jar to Mojang names (RemapMojang.java) and boots it headless to
# write what its vanilla objects answer (ModernOracle.java) to build/devtools/oracle/modern-<version>.tsv. About 10 s per version once
# fetched. The jars and the answers are Mojang's game and data: they stay in build/devtools, never committed, never shipped.
#   sh tools/dev/oracle/build_modern_oracle.sh [version ...]      (default: 1.16.5 1.18.2 1.19.2 1.20.1 1.21.1)
set -e
cd "$(dirname "$0")/../../.."
ROOT=$(pwd)
VERSIONS=${*:-"1.16.5 1.18.2 1.19.2 1.20.1 1.21.1"}
JAVA=${JAVA_HOME:+$JAVA_HOME/bin/}java
SEP=":"
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) SEP=";" ;; esac
CP=""
for n in asm asm-tree asm-commons; do
  J=$(find ~/.gradle/caches/modules-2 -name "$n-9.*.jar" 2>/dev/null | grep -v sources | sort | tail -1)
  command -v cygpath >/dev/null 2>&1 && J=$(cygpath -w "$J")
  CP="$CP${CP:+$SEP}$J"
done
python3 -I tools/dev/oracle/fetch_modern.py $VERSIONS 2>/dev/null || python -I tools/dev/oracle/fetch_modern.py $VERSIONS
mkdir -p build/devtools/oracle
for v in $VERSIONS; do
  D=build/devtools/mojang/$v
  [ -f "$D/server-mojang.jar" ] || "$JAVA" -Xmx2G -cp "$CP" tools/dev/oracle/RemapMojang.java "$D/server.jar" "$D/server.txt" "$D/server-mojang.jar"
  # run inside the version folder: the game writes logs/ there, not into the checkout
  (cd "$D" && "$JAVA" -Xmx2G -Djava.awt.headless=true -cp "server-mojang.jar${SEP}libraries/*" "$ROOT/tools/dev/oracle/ModernOracle.java" "$v" \
      "$ROOT/build/devtools/oracle/modern-$v.tsv" 2>&1 | grep "oracle $v" || true)
done
