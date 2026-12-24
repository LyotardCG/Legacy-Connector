// #546: CoralReef 2.5 (1.12.2, jar in run-subtest/mods/1.12.2): generate ocean chunks and list what the mod's coral and reef blocks stand on / next to.
// usage: LIBS=lib tools/dev/run-server-script.sh coral-reef 400 10
if (typeof CR === "undefined") CR = { stage: 0 };
var BP = Java.type("net.minecraft.core.BlockPos");
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
if (CR.stage == 0 && tick >= 10) {
  CR.stage = 1;
  var lv = server.overworld(), found = null;
  for (var r = 0; r < 12 && !found; r++) for (var a = 0; a < 16 && !found; a++) {
    var x = Math.round(Math.cos(a * Math.PI / 8) * r * 160), z = Math.round(Math.sin(a * Math.PI / 8) * r * 160);
    var b = lv.getUncachedNoiseBiome(x >> 2, 16, z >> 2).unwrapKey().get().location().getPath();
    if (b.indexOf("ocean") >= 0 && b.indexOf("deep") < 0) found = [x, z, b];
  }
  log.info("CR ocean " + found);
  if (found) {
    var cx = found[0] >> 4, cz = found[1] >> 4, n = 0, coral = {}, seagrassNear = 0, kelpNear = 0, below = {}, total = 0;
    for (var dx = -8; dx <= 8; dx++) for (var dz = -8; dz <= 8; dz++) {
      var ch = lv.getChunk(cx + dx, cz + dz); n++;
      for (var lx = 0; lx < 16; lx++) for (var lz = 0; lz < 16; lz++) for (var y = 40; y < 70; y++) {
        var p = new BP((cx + dx) * 16 + lx, y, (cz + dz) * 16 + lz), bl = ch.getBlockState(p).getBlock(), k = "" + R.BLOCK.getKey(bl);
        if (k.indexOf("coralreef:") != 0) continue;
        total++;
        var bn = "" + R.BLOCK.getKey(ch.getBlockState(p.below()).getBlock());
        below[k + " on " + bn] = (below[k + " on " + bn] || 0) + 1;
        var up = "" + R.BLOCK.getKey(ch.getBlockState(p.above()).getBlock());
        if (up.indexOf("seagrass") >= 0 || up.indexOf("kelp") >= 0) below[k + " under " + up] = (below[k + " under " + up] || 0) + 1;
      }
    }
    log.info("CR chunks " + n + " coralreef blocks " + total);
    for (var key in below) log.info("CR " + key + " x" + below[key]);
  }
}
