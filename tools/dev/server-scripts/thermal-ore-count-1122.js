// Thermal Foundation / CoFH World ores (1.12.2, #311 regression "ores no longer generate"): generates chunks ring by ring around the origin and
// counts ore blocks of the legacy mods (block path with an "ore" token, any namespace but minecraft) per block, over the overworld y range, and
// prints one "THERMALORE" line at the end. Zero for every thermalfoundation ore is the defect.
var R = 6;
// centre chunk: set TH_CX / TH_CZ before this script (e.g. -30 / -33 for block x -470, z -522)
var CX0 = typeof TH_CX === "undefined" ? 0 : TH_CX, CZ0 = typeof TH_CZ === "undefined" ? 0 : TH_CZ;
var T_ = function (n) { return Java.type(n); };
var level = server.overworld();
var BIR = T_("net.minecraft.core.registries.BuiltInRegistries");
var P = T_("net.minecraft.core.BlockPos");
if (typeof ring === "undefined") { ring = 0; counts = {}; done = false; }
if (ring <= R && tick % 2 == 0) {
  for (var cx = -ring; cx <= ring; cx++) for (var cz = -ring; cz <= ring; cz++) {
    if (Math.max(Math.abs(cx), Math.abs(cz)) != ring) continue;
    var chunk = level.getChunk(CX0 + cx, CZ0 + cz);
    for (var x = 0; x < 16; x++) for (var z = 0; z < 16; z++) for (var y = -64; y < 120; y++) {
      var st = chunk.getBlockState(new P((CX0 + cx) * 16 + x, y, (CZ0 + cz) * 16 + z));
      if (st.isAir()) continue;
      var id = "" + BIR.BLOCK.getKey(st.getBlock());
      if (id.indexOf("minecraft:") == 0 || id.indexOf("ore") < 0) continue;
      counts[id] = (counts[id] || 0) + 1;
    }
  }
  ring++;
}
if (ring == R + 1 && !done) { done = true; log.info("THERMALORE " + JSON.stringify(counts)); }
