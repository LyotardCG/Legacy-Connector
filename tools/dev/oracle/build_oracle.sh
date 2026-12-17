#!/bin/sh
# Builds build/devtools/oracle/vanilla-oracle-1710.jar from the 1.7.10 client jar and the MCP joined.srg (tools/fetch_devtools.sh puts
# them in build/devtools/mcp). See BuildOracle.java; the jar goes into a server self test's mods/1.7.10 (OracleSelfTest, -PselfTestParts=oracle).
set -e
cd "$(dirname "$0")/../../.."
D=${DEVTOOLS:-build/devtools}
CP=""
for n in asm asm-tree asm-analysis asm-commons; do
  J=$(find ~/.gradle/caches/modules-2 -name "$n-9.*.jar" 2>/dev/null | grep -v sources | sort | tail -1)
  command -v cygpath >/dev/null 2>&1 && J=$(cygpath -w "$J")
  CP="$CP${CP:+;}$J"
done
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) ;; *) CP=$(echo "$CP" | tr ';' ':') ;; esac
TMP=$(mktemp)
unzip -p "$D/mcp/srg1710.zip" joined.srg > "$TMP"
mkdir -p build/devtools/oracle
"${JAVA_HOME:-/usr}/bin/java" -cp "$CP" tools/dev/oracle/BuildOracle.java "$D/mcp/client1710.jar" "$TMP" build/devtools/oracle/vanilla-oracle-1710.jar
rm -f "$TMP"
