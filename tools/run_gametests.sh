#!/bin/bash
# Compile once, then run the GameTests in separate servers, two at a time.
# rtgc-*: RTGC's own biome pools, for the tests pinned to upstream layouts. modern-*: the pools players get.
# bop-*: modern pools with the mods found in build/gametest/bop-a/mods and bop-b/mods, if any.
cd "$(dirname "$0")/.." || exit 1
export GRADLE_USER_HOME='D:\document\dev\gradle\.gradle'
./gradlew --no-daemon --offline testClasses prepareGameTestServerRun > build/gametest-compile.log 2>&1 \
  || { grep -A3 -E 'error|错误|wrong' build/gametest-compile.log | head -60; exit 1; }
[ "$1" = --compile ] && exit 0
WORLD=$(sed -n 's/^level-name=//p' build/gametest/rtgm/server.properties | tr -d '\r')
[ -n "$WORLD" ] || { echo 'No level-name in build/gametest/rtgm/server.properties'; exit 1; }
code=0
pair() {
  local set=$1; shift
  # Chunks saved under other pools would be read back as wrong biomes.
  rm -rf "build/gametest/$set-a/$WORLD" "build/gametest/$set-b/$WORLD"
  bash tools/run_gametest_server.sh "$set-a" rtgm "$@" & local a=$!
  bash tools/run_gametest_server.sh "$set-b" rtgm_b,rtgm_biomes "$@" & local b=$!
  wait $a || code=1; wait $b || code=1
}
# auto: an unknown mod's biomes (src/test/autopack), alone and beside Biomes O' Plenty without its written landscapes.
# The third run opens the first world again after the pack was removed.
auto() {
  local dir=$1; shift
  rm -rf "build/gametest/$dir/$WORLD"; mkdir -p "build/gametest/$dir/$WORLD/datapacks"
  cp -r src/test/autopack "build/gametest/$dir/$WORLD/datapacks/wilds"
  bash tools/run_gametest_server.sh "$dir" rtgm_auto "$@"
}
autos() {
  local bop=
  auto auto-a & local a=$!
  if ls build/gametest/bop-a/mods/*.jar > /dev/null 2>&1; then
    mkdir -p build/gametest/auto-bop/mods; cp build/gametest/bop-a/mods/*.jar build/gametest/auto-bop/mods/
    auto auto-bop -Drtgm.genericBop=true & bop=$!
  fi
  wait $a || code=1
  rm -rf "build/gametest/auto-a/$WORLD/datapacks/wilds/data/wilds" "build/gametest/auto-a/$WORLD/datapacks/wilds/data/forge" \
    "build/gametest/auto-a/$WORLD/datapacks/wilds/data/minecraft/tags"
  bash tools/run_gametest_server.sh auto-a rtgm_auto -Drtgm.packRemoved=true || code=1
  [ -z "$bop" ] || wait $bop || code=1
}
[ "$1" = --auto ] && { autos; exit $code; }
echo "== rtgc"; pair rtgc -Drtgm.rtgcPalette=true
echo "== modern"; pair modern
ls build/gametest/bop-a/mods/*.jar > /dev/null 2>&1 && { echo "== bop"; pair bop; }
echo "== auto"; autos
exit $code
