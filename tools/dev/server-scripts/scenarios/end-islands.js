// A legacy mod's End structures (docs/wiki/Mod-Dimensions.md, "A replaced End"): asks the mod's own End chunk provider where its
// map-gen structures start (every MapGenStructure field of the provider, e.g. Hardcore Ender Expansion's biome islands and towers),
// generates the chunks around the first starts past the main island and counts the mod's blocks there. Prepend lib.js.
// One block of lines: ENDISLANDS ...
if (typeof EI === "undefined") EI = { tick: 0 };
(function () {
  EI.tick++;
  if (EI.tick != 20) return;
  var out = [];
  try {
    var Level = T("net.minecraft.world.level.Level");
    var BR = T("net.minecraft.core.registries.BuiltInRegistries");
    var HM = T("net.minecraft.world.level.levelgen.Heightmap$Types");
    var end = server.getLevel(Level.END);
    var gen = end.getChunkSource().getGenerator();
    out.push("generator " + gen.getClass().getName() + ", biome source " + gen.getBiomeSource().getClass().getName());
    function field(o, name) {
      for (var c = o.getClass(); c != null; c = c.getSuperclass()) {
        try { var f = c.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (e) {}
      }
      return null;
    }
    function method(o, names, types) {
      for (var c = o.getClass(); c != null; c = c.getSuperclass()) {
        for (var i = 0; i < names.length; i++) {
          try { var m = c.getDeclaredMethod(names[i], types); m.setAccessible(true); return m; } catch (e) {}
        }
      }
      return null;
    }
    var legacyGen = field(gen, "legacy");
    var provider = legacyGen == null ? null : method(legacyGen, ["legacy"], []).invoke(legacyGen);
    if (provider == null) { out.push("no legacy End chunk provider"); throw "stop"; }
    var W1710 = T("legacyconnector.v1_7_10.net.minecraft.world.World");
    var world = field(provider, "world") || field(provider, "endWorld") || field(provider, "field_73230_p");
    out.push("provider " + provider.getClass().getName() + (world == null ? "" : ", its world's provider " + W1710.mcc$get$provider(world).getClass().getName() + " dimensionId " + W1710.mcc$get$provider(world).dimensionId));
    var Int = T("java.lang.Integer");
    var MGS = T("legacyconnector.v1_7_10.net.minecraft.world.gen.structure.MapGenStructure");
    var gens = [];
    for (var c = provider.getClass(); c != null; c = c.getSuperclass()) {
      var fs = c.getDeclaredFields();
      for (var i = 0; i < fs.length; i++) {
        fs[i].setAccessible(true);
        var v = T("java.lang.reflect.Modifier").isStatic(fs[i].getModifiers()) ? null : fs[i].get(provider);
        if (v != null && MGS.class.isInstance(v)) gens.push([fs[i].getName(), v]);
      }
    }
    var checked = {};
    for (var g = 0; g < gens.length; g++) {
      var name = gens[g][0], mg = gens[g][1];
      var can = method(mg, ["canSpawnStructureAtCoords", "func_75047_a"], [Int.TYPE, Int.TYPE]);
      if (can == null) { out.push(name + ": no canSpawnStructureAtCoords"); continue; }
      // the map gen's world is set by its first generate call; the placement test seeds its random from it
      for (var c = mg.getClass(); c != null && world != null; c = c.getSuperclass()) {
        try { var wf = c.getDeclaredField("worldObj"); wf.setAccessible(true); if (wf.get(mg) == null) wf.set(mg, world); } catch (e) {}
      }
      var starts = [];
      for (var r = 100; r < 400 && starts.length < 2; r += 1) {
        for (var a = 0; a < 64 && starts.length < 2; a++) {
          var cx = Math.round(r * Math.cos(a * Math.PI / 32)), cz = Math.round(r * Math.sin(a * Math.PI / 32));
          if (checked[name + cx + "," + cz]) continue;
          checked[name + cx + "," + cz] = 1;
          if (can.invoke(mg, Int.valueOf(cx), Int.valueOf(cz))) starts.push([cx, cz]);
        }
      }
      for (var s = 0; s < starts.length; s++) {
        var sx = starts[s][0], sz = starts[s][1], counts = {}, columns = 0, t0 = java.lang.System.nanoTime();
        for (var dx = -6; dx <= 6; dx++) for (var dz = -6; dz <= 6; dz++) end.getChunk(sx + dx, sz + dz);
        for (var dx = -6; dx <= 6; dx++) for (var dz = -6; dz <= 6; dz++) {
          for (var bx = 0; bx < 16; bx += 2) for (var bz = 0; bz < 16; bz += 2) {
            var x = ((sx + dx) << 4) + bx, z = ((sz + dz) << 4) + bz;
            var top = end.getHeight(HM.WORLD_SURFACE, x, z);
            if (top <= end.getMinBuildHeight()) continue;
            columns++;
            var id = BR.BLOCK.getKey(end.getBlockState(new (T("net.minecraft.core.BlockPos"))(x, top - 1, z)).getBlock()).toString();
            counts[id] = (counts[id] || 0) + 1;
          }
        }
        var top5 = Object.keys(counts).sort(function (p, q) { return counts[q] - counts[p]; }).slice(0, 6).map(function (k) { return k + "=" + counts[k]; }).join(" ");
        out.push(name + " start chunk " + sx + "," + sz + " (" + Math.round(Math.sqrt(sx * sx + sz * sz) * 16) + " blocks out): " + columns
            + " solid columns of 1352 sampled, tops " + top5 + " (" + Math.round((java.lang.System.nanoTime() - t0) / 1e6) + " ms)");
      }
      if (starts.length == 0) out.push(name + ": no start found 1600-6400 blocks out");
    }
  } catch (e) {
    if (e != "stop") out.push("threw " + e + (e.getStackTrace ? " at " + e.getStackTrace()[0] : ""));
  }
  log.info("ENDISLANDS\n" + out.join("\n"));
  server.halt(false);
})();
