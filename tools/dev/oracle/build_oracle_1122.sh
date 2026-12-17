#!/bin/sh
# Builds build/devtools/oracle/vanilla-oracle-1122.jar from the 1.12.2 client jar (build/devtools/mojang/client-1.12.2.jar) and MCP's
# joined.tsrg (build/devtools/mcp/srg1122.zip, mcp_config-1.12.2). See BuildOracle1122.java; the jar goes into a server self test's
# mods/1.12.2 (OracleSelfTest1122, -PselfTestParts=oracle). The jar holds Mojang's code: never commit or ship it.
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
unzip -p "$D/mcp/srg1122.zip" config/joined.tsrg > "$TMP"
mkdir -p build/devtools/oracle
"${JAVA_HOME:-/usr}/bin/java" -cp "$CP" tools/dev/oracle/BuildOracle1122.java "$D/mojang/client-1.12.2.jar" "$TMP" build/devtools/oracle/vanilla-oracle-1122.jar
rm -f "$TMP"
