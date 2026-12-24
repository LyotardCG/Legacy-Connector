// #339: the NATURAL terrain height (chunk generator base height, buildings and trees excluded) under the ApocalypseCraft city biome columns, against the fixed
// y the mod builds at (BuildingGridGen/CityBuildingSpawn use 62..67), the biomes around the city, and how many of the mod's blocks sit below the natural surface.
// Run: tools/dev/run-server-script.sh <abs path of this file> 600 0   (jar in run-subtest/mods/1.12.2; world kept, delete it for a fresh seed)
if (typeof G === "undefined") G = {};
if (tick == 3) {
  try {
    var lvl = server.overworld();
    var RK = Java.type("net.minecraft.resources.ResourceKey"), RL = Java.type("net.minecraft.resources.ResourceLocation"), Reg = Java.type("net.minecraft.core.registries.Registries"), BP = Java.type("net.minecraft.core.BlockPos");
    var key = RK.create(Reg.BIOME, RL.parse("apocalypse_craft:city"));
    var pred = new java.util.function.Predicate({ test: function (h) { return h.is(key); } });
    var found = lvl.findClosestBiome3d(pred, new BP(0, 64, 0), 6400, 32, 64);
    log.info("APOCH found=" + (found != null) + (found != null ? " at=" + found.getFirst().toShortString() : ""));
    if (found != null) {
      G.c = found.getFirst();
      for (var cx = -4; cx <= 4; cx++) for (var cz = -4; cz <= 4; cz++) lvl.setChunkForced((G.c.getX() >> 4) + cx, (G.c.getZ() >> 4) + cz, true);
    }
  } catch (e) { log.info("APOCH find failed " + e); }
}
if (G.c && tick == 400) {
  try {
    var lvl = server.overworld(), BP = Java.type("net.minecraft.core.BlockPos"), HM = Java.type("net.minecraft.world.level.levelgen.Heightmap"), R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
    var RK = Java.type("net.minecraft.resources.ResourceKey"), RL = Java.type("net.minecraft.resources.ResourceLocation"), Reg = Java.type("net.minecraft.core.registries.Registries");
    var key = RK.create(Reg.BIOME, RL.parse("apocalypse_craft:city"));
    var gen = lvl.getChunkSource().getGenerator(), rs = lvl.getChunkSource().randomState();
    var hist = {}, lo = 999, hi = -999, n = 0, buried = 0, mod = 0, bury = {};
    for (var x = G.c.getX() - 64; x < G.c.getX() + 64; x += 2) for (var z = G.c.getZ() - 64; z < G.c.getZ() + 64; z += 2) {
      if (!lvl.hasChunkAt(new BP(x, 0, z))) continue;
      var base = gen.getBaseHeight(x, z, HM.Types.OCEAN_FLOOR_WG, lvl, rs);
      if (!lvl.getBiome(new BP(x, base, z)).is(key)) continue;
      n++; lo = Math.min(lo, base); hi = Math.max(hi, base); var b = "" + (base >> 2) * 4; hist[b] = (hist[b] || 0) + 1;
      // the mod's blocks of this column below the natural surface (in the ground) and above
      for (var y = 40; y < 100; y++) {
        var k = "" + R.BLOCK.getKey(lvl.getBlockState(new BP(x, y, z)).getBlock());
        if (k.indexOf("apocalypse_craft") == 0) { mod++; if (y < base - 1) buried++; }
      }
    }
    log.info("APOCH natural surface in city columns n=" + n + " y " + lo + ".." + hi + " hist=" + JSON.stringify(hist) + " mod blocks (y40..99) " + mod + ", below the natural surface " + buried);
    var nb = {};
    for (var a = 0; a < 360; a += 15) for (var r = 80; r <= 240; r += 80) {
      var px = G.c.getX() + Math.round(r * Math.cos(a * Math.PI / 180)), pz = G.c.getZ() + Math.round(r * Math.sin(a * Math.PI / 180));
      var k2 = "" + lvl.getBiome(new BP(px, 70, pz)).unwrapKey().get().location(); nb[k2] = (nb[k2] || 0) + 1;
    }
    log.info("APOCH biomes around the city (24 directions x 3 radii): " + JSON.stringify(nb));
  } catch (e) { log.info("APOCH height failed " + e); }
}
