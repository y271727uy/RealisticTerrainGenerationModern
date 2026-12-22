#!/bin/bash
# Launch one GameTest server from compiled classes. Usage: run_gametest_server.sh DIR NAMESPACE [JVM args...]
# Mods placed in build/gametest/DIR/mods are loaded; the class path entry supplies the SRG names their transformers use.
cd "$(dirname "$0")/.." || exit 1
B="$(pwd -W 2>/dev/null || pwd)/build"; dir=build/gametest/$1; ns=$2; shift 2
JAVA=${RTGM_JAVA17:-$(cat build/gametest-java.txt 2>/dev/null)}
[ -x "$JAVA" ] || { echo "Set RTGM_JAVA17 to a Java 17 executable"; exit 1; }
export MOD_CLASSES="rtgm%%$B/classes/java/main;rtgm%%$B/resources/main;rtgm%%$B/classes/java/test;rtgm%%$B/resources/test"
mkdir -p "$dir"; rm -f "$dir/logs/latest.log"; cp build/gametest/rtgm/server.properties "$dir/"
cd "$dir" || exit 1
"$JAVA" -Xmx1500m "@$B/moddev/gameTestServerRunVmArgs.txt" "-Dforge.enabledGameTestNamespaces=$ns" "$@" \
  -cp "$B/moddev/artifacts/intermediateToNamed.zip" \
  "@$B/moddev/gameTestServerRunProgramArgs.txt" > console.log 2>&1
grep -aE 'required tests|failed!|RTGM exact|FATAL' logs/latest.log | cut -c1-330
grep -qaE 'All [1-9][0-9]* required tests passed' logs/latest.log || { tail -5 console.log | cut -c1-300; exit 1; }
