// OreSpawn Firefly Plant crash probe (#516): a legacy crop's random tick first (it initialises CoremodSitesPlants through the Plant enum), then a vanilla mushroom's.
// run: ./gradlew runServerSubTest -PsubTestDir=run-oc -PautostopTicks=200 -PserverTickScriptFrom=100 -PserverTickScript=<abs path>
var __p = String(java.lang.System.getProperty("legacyconnector.serverTickScript")).split("\\").join("/");
load(__p.substring(0, __p.lastIndexOf("/") + 1) + "lib-reika.js");
var X = 100, Y = 60, Z = 100;
function tickAll(blockId, x0, z0, n) {
  var out = 0, err = "";
  for (var i = 0; i < n; i++) {
    var pos = bp(x0 + (i % 4), Y, z0 + Math.floor(i / 4) % 4);
    try {
      var st = lvl().getBlockState(pos);
      st.randomTick(lvl(), pos, lvl().getRandom());
      out++;
    } catch (ex) { err = "" + ex; }
  }
  return blockId + ": " + out + " ticks" + (err ? " ERROR " + err : "");
}
if (tick == 0) {
  flat(X - 6, Y, Z - 6, 30, 30, 8);
  "flat";
} else if (tick == 3) {
  for (var x = 0; x < 4; x++) for (var z = 0; z < 4; z++) {
    setBlock(X + x, Y - 1, Z + z, Blocks.FARMLAND);
    lvl().setBlock(bp(X + x, Y, Z + z), R.BLOCK.get(RL.parse("orespawn:orespawn_fireflyplant")).defaultBlockState(), 2);
    setBlock(X + 10 + x, Y - 1, Z + z, Blocks.MYCELIUM);
    setBlock(X + 10 + x, Y, Z + z, Blocks.RED_MUSHROOM);
  }
  "placed";
} else if (tick == 6) {
  var o = [];
  o.push(tickAll("firefly", X, Z, 16));
  o.push(tickAll("mushroom", X + 10, Z, 16));
  o.push(tickAll("firefly again", X, Z, 16));
  o.join("\n");
}
