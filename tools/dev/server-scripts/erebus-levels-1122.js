// Erebus (1.12.2, #526): lists the levels of the Erebus dimension (named key and numeric alias on an upgraded save) and sends a player into each,
// counting loaded chunks 200 ticks later: a freeze (generator reading another level from a worker thread) shows as no tick lines after the teleport.
//   cat tools/dev/server-scripts/lib.js tools/dev/server-scripts/erebus-levels-1122.js > run.js  (Erebus in mods/1.12.2)
if (typeof ebIdx === "undefined") { ebIdx = 0; ebLevels = null; }
function ebOut(s) { log.info("EREBUS: " + s); }
if (tick == 20) {
  ebLevels = [];
  server.getAllLevels().forEach(function (l) {
    var k = "" + l.dimension().location();
    ebOut("level " + k + " gen=" + l.getChunkSource().getGenerator().getClass().getSimpleName());
    if (k.indexOf("erebus") >= 0 || k.indexOf("dim_") >= 0) ebLevels.push(l);
  });
  ebOut("candidate levels: " + ebLevels.length);
}
if (tick >= 40 && ebLevels && ebIdx < ebLevels.length && (tick - 40) % 300 == 0) {
  var p = realPlayer("ebwatch"), l = ebLevels[ebIdx++];
  p.teleportTo(l, 0.5, 100, 0.5, 0.0, 0.0);
  ebOut("sent to " + l.dimension().location());
}
if (tick >= 40 && (tick - 40) % 100 == 99 && ebLevels) ebOut("tick " + tick + " heap " + (Java.type("java.lang.Runtime").getRuntime().totalMemory() >> 20) + " MB");
