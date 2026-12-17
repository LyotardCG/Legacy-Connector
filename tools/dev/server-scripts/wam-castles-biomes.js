// Witches and more 1.6.4 (#325): find the nearest hills / mountain / snowy biomes, generate 11x11 chunks around each and count the castle
// markers (knight and golem spawners, the blocks a castle always has) per biome type. Output lines start with WAMB.
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BP = Java.type("net.minecraft.core.BlockPos");
var HM = Java.type("net.minecraft.world.level.levelgen.Heightmap$Types");
function out(s) { log.info("WAMB: " + s); }
if (tick == 30 && typeof done === 'undefined') {
  done = true;
  var lvl = server.overworld();
  var wanted = ["windswept_hills", "windswept_gravelly_hills", "windswept_forest", "stony_peaks", "jagged_peaks", "frozen_peaks", "snowy_slopes", "snowy_plains", "snowy_taiga", "grove", "ice_spikes", "taiga", "old_growth_pine_taiga", "desert", "badlands"];
  wanted.forEach(function (name) {
    try {
      var found = lvl.findClosestBiome3d(function (h) { var k = h.unwrapKey(); return k.isPresent() && ("" + k.get().location()) == "minecraft:" + name; }, new BP(0, 80, 0), 6400, 32, 64);
      if (found == null) { out(name + " not found within 6400"); return; }
      var c = found.getFirst();
      var cx0 = c.getX() >> 4, cz0 = c.getZ() >> 4, castle = 0, chunks = 0, blocks = 0, hist = {};
      for (var dx = -5; dx <= 5; dx++) for (var dz = -5; dz <= 5; dz++) {
        var ch = lvl.getChunk(cx0 + dx, cz0 + dz); chunks++;
        for (var x = 0; x < 16; x++) for (var z = 0; z < 16; z++) {
          var top = lvl.getHeight(HM.WORLD_SURFACE, (cx0 + dx) * 16 + x, (cz0 + dz) * 16 + z);
          for (var y = Math.max(1, top - 60); y < top + 1; y++) {
            var id = "" + R.BLOCK.getKey(ch.getBlockState(new BP((cx0 + dx) * 16 + x, y, (cz0 + dz) * 16 + z)).getBlock());
            if (id.indexOf("witchesandmore:") == 0) { blocks++; if (id.indexOf("spawner") > 0) { castle++; hist[id] = (hist[id] || 0) + 1; } }
          }
        }
      }
      out(name + " at " + c.getX() + "," + c.getZ() + ": chunks " + chunks + " mod blocks " + blocks + " spawner blocks " + castle + " " + JSON.stringify(hist));
    } catch (err) { out(name + " failed " + err); }
  });
}
