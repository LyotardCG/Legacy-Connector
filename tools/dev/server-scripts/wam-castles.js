// Witches and more 1.6.4 (#325): generate chunks around the origin and count, per biome, the chunks that hold the mod's own blocks and the
// blocks vanilla castles use (enchanting table, brewing stand, bookshelf) so castle generation in hills/mountains/snowy biomes shows. Output lines start with WAM.
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BP = Java.type("net.minecraft.core.BlockPos");
function out(s) { log.info("WAM: " + s); }
if (tick == 30 && typeof done === 'undefined') {
  done = true;
  var lvl = server.overworld();
  var hist = {}, biomes = {}, castleChunks = {};
  var N = 14;
  for (var cx = -N; cx <= N; cx++) for (var cz = -N; cz <= N; cz++) {
    var ch = lvl.getChunk(cx, cz);
    var bp = new BP(cx * 16 + 8, 70, cz * 16 + 8);
    var bname = "" + lvl.getBiome(bp).unwrapKey().get().location();
    biomes[bname] = (biomes[bname] || 0) + 1;
    var hit = false;
    for (var x = 0; x < 16; x++) for (var z = 0; z < 16; z++) {
      var top = lvl.getHeight(Java.type("net.minecraft.world.level.levelgen.Heightmap$Types").WORLD_SURFACE, cx * 16 + x, cz * 16 + z);
      for (var y = Math.max(1, top - 40); y < top + 1; y++) {
        var st = ch.getBlockState(new BP(cx * 16 + x, y, cz * 16 + z));
        var id = "" + R.BLOCK.getKey(st.getBlock());
        if (id.indexOf("witchesandmore:") == 0) { hist[id] = (hist[id] || 0) + 1; hit = true; }
      }
    }
    if (hit) castleChunks[bname] = (castleChunks[bname] || 0) + 1;
  }
  out("BIOMES " + JSON.stringify(biomes));
  out("CHUNKS WITH MOD BLOCKS PER BIOME " + JSON.stringify(castleChunks));
  var top = []; for (var k in hist) top.push([k, hist[k]]); top.sort(function (a, b) { return b[1] - a[1]; });
  out("MOD BLOCKS " + JSON.stringify(top.slice(0, 40)));
}
