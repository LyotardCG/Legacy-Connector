// #105 Traincraft train station in a village on a world whose surface is below y 0 (flat world: top block y -61). Finds villages around the spawn,
// generates their chunks and prints, per legacy village piece of a mod that mentions `piece` below, the box, the count of mod and total solid
// blocks, and every rail and torch state in the box. Run with -PselfTests=false and a flat level (see server.properties of run-subtest).
// Output lines start with VSF105.
if (typeof G === "undefined") G = { done: false };
function vl(s) { log.info("VSF105 " + s); }
if (tick == 5 && !G.done) {
  G.done = true;
  vl(P("villages", function () {
    var level = server.overworld(), ST = T("net.minecraft.tags.StructureTags"), BP = T("net.minecraft.core.BlockPos");
    var CP = T("net.minecraft.world.level.ChunkPos"), R = T("net.minecraft.core.registries.BuiltInRegistries");
    var structures = level.registryAccess().registryOrThrow(T("net.minecraft.core.registries.Registries").STRUCTURE);
    var out = "";
    var seen = {};
    var origins = [[0, 0], [3000, 0], [0, 3000], [-3000, 0], [0, -3000], [3000, 3000], [-3000, -3000]];
    for (var oi = 0; oi < origins.length; oi++) {
      var at = level.findNearestMapStructure(ST.VILLAGE, new BP(origins[oi][0], 0, origins[oi][1]), 60, false);
      if (at == null) { out += "\n no village near origin " + oi; continue; }
      var key = (at.getX() >> 4) + "," + (at.getZ() >> 4);
      if (seen[key]) continue; seen[key] = true;
      var cx = at.getX() >> 4, cz = at.getZ() >> 4;
      for (var x = cx - 6; x <= cx + 6; x++) for (var z = cz - 6; z <= cz + 6; z++) level.getChunk(x, z);
      var start = null;
      for (var x = cx - 8; x <= cx + 8 && start == null; x++) for (var z = cz - 8; z <= cz + 8 && start == null; z++) {
        var starts = level.structureManager().startsForStructure(new CP(x, z), function (st) { return structures.wrapAsHolder(st).is(ST.VILLAGE); });
        for (var i = 0; i < starts.size(); i++) { var s = starts.get(i); if (s.isValid() && s.getBoundingBox().isInside(at.getX(), s.getBoundingBox().minY(), at.getZ())) { start = s; break; } }
      }
      if (start == null) { out += "\n village at " + at + ": no start"; continue; }
      out += "\n village at " + at.getX() + "," + at.getZ() + " box " + start.getBoundingBox() + " pieces " + start.getPieces().size();
      var pcs = start.getPieces();
      for (var i = 0; i < pcs.size(); i++) {
        var p = pcs.get(i), el = ("" + (p.getElement ? p.getElement() : p.getClass().getSimpleName()));
        if (el.indexOf("LegacyVillage") != 0) continue;
        var b = p.getBoundingBox(), solid = 0, mod = 0, rails = [], torches = [], census = {};
        for (var x = b.minX(); x <= b.maxX(); x++) for (var y = b.minY(); y <= b.maxY(); y++) for (var z = b.minZ(); z <= b.maxZ(); z++) {
          var st2 = level.getBlockState(new BP(x, y, z));
          if (st2.isAir()) continue;
          solid++;
          var k = "" + R.BLOCK.getKey(st2.getBlock());
          if (k.indexOf("minecraft:") != 0) mod++;
          var path = k.substring(k.indexOf(":") + 1); census[k] = (census[k] || 0) + 1;
          if (path.indexOf("rail") >= 0 || path.indexOf("track") >= 0) { if (rails.length < 24) rails.push(x + "," + y + "," + z + " " + st2); }
          if (path.indexOf("torch") >= 0 || path.indexOf("lantern") >= 0) { if (torches.length < 24) torches.push(x + "," + y + "," + z + " " + st2); }
        }
        out += "\n   " + el + " rot " + p.getRotation() + " box " + b.minX() + "," + b.minY() + "," + b.minZ() + " to " + b.maxX() + "," + b.maxY() + "," + b.maxZ() + ": solid " + solid + ", mod " + mod
          + "\n      rails " + rails.join(" | ") + "\n      torches " + torches.join(" | ") + "\n      census " + JSON.stringify(census);
      }
    }
    return out;
  }));
}
