// ExtraPlanets (#375): generate chunks of Kepler-22b on a headless server, count biomes and the mod's trees/ores. Tick script of run-server-script.sh (LIBS= empty prelude).
var DM = Java.type("legacyconnector.v1_12_2.net.minecraftforge.common.DimensionManager");
var BR = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BP = Java.type("net.minecraft.core.BlockPos");
function out375(s) { log.info("P375: " + s); }
if (tick == 150) {
  try {
    var ids = [];
    for (var d = -1600; d <= 5; d++) { try { if (DM.getProviderType(d) != null) ids.push(d); } catch (e) {} }
    var s = [];
    for (var i = 0; i < ids.length; i++) { var pt = DM.getProviderType(ids[i]); s.push(ids[i] + ":" + (pt == null ? "?" : pt.getName())); }
    out375("dims " + s.join(" "));
    var id = -1;
    for (var i = 0; i < ids.length; i++) { var pt = DM.getProviderType(ids[i]); if (pt != null && ("" + pt.getName()).toLowerCase().indexOf("kepler22b") >= 0 && ("" + pt.getName()).toLowerCase().indexOf("orbit") < 0) id = ids[i]; }
    out375("kepler id " + id);
    var level = DM.mcc$level(id);
    out375("level " + level.dimension().location());
    var counts = {}, biomes = {};
    var pos = new BP.MutableBlockPos();
    for (var cx = -3; cx <= 3; cx++) for (var cz = -3; cz <= 3; cz++) {
      var ch = level.getChunk(cx, cz);
      var bk = "" + level.getBiome(new BP(cx * 16 + 8, 70, cz * 16 + 8)).unwrapKey().map(function (k) { return k.location(); }).orElse("?");
      biomes[bk] = (biomes[bk] || 0) + 1;
      for (var x = 0; x < 16; x++) for (var z = 0; z < 16; z++) for (var y = 0; y < 256; y++) {
        var st = ch.getBlockState(pos.set(x | 0, y | 0, z | 0));
        if (st.isAir()) continue;
        var k = "" + BR.BLOCK.getKey(st.getBlock());
        counts[k] = (counts[k] || 0) + 1;
      }
    }
    out375("biomes " + JSON.stringify(biomes));
    out375("blocks " + JSON.stringify(counts));
  } catch (e) { out375("EXC " + e); }
}
