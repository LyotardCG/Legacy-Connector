// Ocean census (Aquatic Abyss #520, OreSpawn #516): a real player stands over the nearest ocean with the area around forceloaded;
// logs the legacy in-water plants (seaweed: block state, fluid state, survival of a hand-placed one), then every 300 ticks counts the
// entities of the mods by namespace, split into those standing in water. Use with LIBS="lib".
if (typeof G === "undefined") G = {};
var RLc = T("net.minecraft.resources.ResourceLocation");
function censusOcean(lvl) {
  var counts = {}, inWater = {};
  var it = lvl.getAllEntities().iterator();
  while (it.hasNext()) {
    var e = it.next();
    var key = T("net.minecraft.core.registries.BuiltInRegistries").ENTITY_TYPE.getKey(e.getType());
    var ns = key.getNamespace();
    if (ns == "minecraft") continue;
    var k = key.toString();
    counts[k] = (counts[k] || 0) + 1;
    if (lvl.getFluidState(e.blockPosition()).is(T("net.minecraft.tags.FluidTags").WATER)) inWater[k] = (inWater[k] || 0) + 1;
  }
  var cats = {}, it3 = lvl.getAllEntities().iterator();
  while (it3.hasNext()) { var c = "" + it3.next().getType().getCategory(); cats[c] = (cats[c] || 0) + 1; }
  var st = lvl.getChunkSource().getLastSpawnState();
  var stateInfo = st == null ? "no spawn state" : ("spawnable chunks " + st.getSpawnableChunkCount() + " counts " + st.getMobCategoryCounts());
  var pl = G.sp ? (" player " + G.sp.position() + " alive " + G.sp.isAlive() + " spectator " + G.sp.isSpectator()) : "";
  return JSON.stringify(counts) + " inWater " + JSON.stringify(inWater) + " categories " + JSON.stringify(cats) + " " + stateInfo + pl;
}
if (tick == 1) {
  log.info("SERVERSCRIPT: " + P("start", function () {
    var lvl = server.overworld();
    var BT = T("net.minecraft.tags.BiomeTags");
    var found = lvl.findClosestBiome3d(function (h) { return h.is(BT.IS_OCEAN); }, bp(0, 63, 0), 6400, 32, 64);
    if (found == null) return "no ocean found";
    var pos = found.getFirst();
    G.cx = pos.getX(); G.cz = pos.getZ();
    for (var dx = -4; dx <= 4; dx++) for (var dz = -4; dz <= 4; dz++) lvl.setChunkForced((G.cx >> 4) + dx, (G.cz >> 4) + dz, true);
    G.sp = realPlayer("oceanwalker");
    G.sp.getAbilities().invulnerable = true;
    G.sp.teleportTo(lvl, G.cx + 0.5, 70, G.cz + 0.5, 0, 0);
    var ms = lvl.getBiome(pos).value().getMobSettings();
    var wl = ms.getMobs(T("net.minecraft.world.entity.MobCategory").WATER_CREATURE).unwrap();
    var names = [];
    for (var i = 0; i < wl.size(); i++) names.push(T("net.minecraft.core.registries.BuiltInRegistries").ENTITY_TYPE.getKey(wl.get(i).type) + "x" + wl.get(i).getWeight());
    G.waterList = names.join(",");
    return "water list " + G.waterList + "; ocean at " + G.cx + "," + G.cz + " biome " + lvl.getBiome(pos).unwrapKey().get().location();
  }));
}
if (tick == 250) {
  log.info("SERVERSCRIPT: " + P("seaweed", function () {
    var lvl = server.overworld();
    var reg = T("net.minecraft.core.registries.BuiltInRegistries").BLOCK;
    var weed = reg.get(RLc.parse("aquaticabyss:tile.seaweed"));
    var found = 0, water = 0, sample = "", placed = "none";
    var Heightmap = T("net.minecraft.world.level.levelgen.Heightmap");
    for (var x = G.cx - 48; x <= G.cx + 48; x++) for (var z = G.cz - 48; z <= G.cz + 48; z++) {
      if (!lvl.hasChunkAt(bp(x, 64, z))) continue;
      for (var y = 40; y < 64; y++) {
        var st = lvl.getBlockState(bp(x, y, z));
        if (st.is(weed)) {
          found++;
          if (st.getFluidState().is(T("net.minecraft.tags.FluidTags").WATER)) water++;
          if (found == 1) sample = x + "," + y + "," + z + " " + st;
        }
      }
    }
    // hand-placed: the first sea-floor cell with water above it, nothing else around; the legacy place check wants water there
    for (var x = G.cx - 8; x <= G.cx + 8 && placed == "none"; x++) for (var z = G.cz - 8; z <= G.cz + 8 && placed == "none"; z++) {
      var top = lvl.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
      var p = bp(x, top, z);
      if (lvl.getBlockState(p).isAir() || lvl.getFluidState(p).is(T("net.minecraft.tags.FluidTags").WATER)) {
        if (lvl.getFluidState(p.above()).is(T("net.minecraft.tags.FluidTags").WATER)) {
          lvl.setBlock(p, weed.defaultBlockState(), 3);
          G.placed = p; placed = p.toString() + " " + lvl.getBlockState(p);
        }
      }
    }
    return "seaweed blocks in 97x97: " + found + " (in water fluid: " + water + ") first " + sample + "; hand placed " + placed;
  }));
}
if (tick == 400) {
  log.info("SERVERSCRIPT: " + P("rules", function () {
    var lvl = server.overworld();
    var Heightmap = T("net.minecraft.world.level.levelgen.Heightmap");
    var top = lvl.getHeight(Heightmap.Types.OCEAN_FLOOR, G.cx, G.cz);
    var pos = bp(G.cx, top + 6, G.cz);
    var out = "pos " + pos + " fluid " + lvl.getFluidState(pos) + " floor " + top + "\n";
    var SP = T("net.minecraft.world.entity.SpawnPlacements"), MST = T("net.minecraft.world.entity.MobSpawnType");
    var BR = T("net.minecraft.core.registries.BuiltInRegistries");
    var ids = ["aquaticabyss:fish", "aquaticabyss:clownfish", "aquaticabyss:seahorse", "orespawn:hydrolisc"];
    for (var i = 0; i < ids.length; i++) {
      var type = BR.ENTITY_TYPE.get(RLc.parse(ids[i]));
      var line = ids[i] + " cat " + type.getCategory() + " posOk " + SP.isSpawnPositionOk(type, lvl, pos) + " rules " + SP.checkSpawnRules(type, lvl, MST.NATURAL, pos, lvl.random);
      try {
        var e = type.create(lvl); e.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        line += " mobRules " + e.checkSpawnRules(lvl, MST.NATURAL) + " obstruction " + e.checkSpawnObstruction(lvl);
        e.discard();
      } catch (x) { line += " EXC " + x; }
      out += line + "\n";
    }
    return out;
  }));
}
if (tick == 450) {
  log.info("SERVERSCRIPT: " + P("direct spawner", function () {
    var lvl = server.overworld();
    var NS = T("net.minecraft.world.level.NaturalSpawner");
    var cat = T("net.minecraft.world.entity.MobCategory").WATER_CREATURE;
    var BR = T("net.minecraft.core.registries.BuiltInRegistries");
    var spawned = {}, total = 0;
    for (var dx = -4; dx <= 4; dx++) for (var dz = -4; dz <= 4; dz++) {
      var chunk = lvl.getChunk((G.cx >> 4) + dx, (G.cz >> 4) + dz);
      for (var k = 0; k < 25; k++) {
        NS.spawnCategoryForChunk(cat, lvl, chunk, function (type, pos, c) { return true; },
          function (entity, c) { var n = "" + BR.ENTITY_TYPE.getKey(entity.getType()); spawned[n] = (spawned[n] || 0) + 1; total++; });
      }
    }
    return total + " " + JSON.stringify(spawned);
  }));
}
if (tick == 500 || tick == 800) {
  log.info("SERVERSCRIPT: " + P("placed t" + tick, function () {
    if (!G.placed) return "no placed";
    var lvl = server.overworld();
    var drops = 0, it = lvl.getAllEntities().iterator();
    while (it.hasNext()) if (it.next() instanceof T("net.minecraft.world.entity.item.ItemEntity")) drops++;
    var itemCounts = {}, it2 = lvl.getAllEntities().iterator();
    while (it2.hasNext()) { var en = it2.next(); if (en instanceof T("net.minecraft.world.entity.item.ItemEntity")) { var nm = "" + en.getItem().getItem(); itemCounts[nm] = (itemCounts[nm] || 0) + 1; } }
    var weedNow = 0, wb = T("net.minecraft.core.registries.BuiltInRegistries").BLOCK.get(RLc.parse("aquaticabyss:tile.seaweed"));
    for (var x = G.cx - 48; x <= G.cx + 48; x++) for (var z = G.cz - 48; z <= G.cz + 48; z++) for (var y = 40; y < 64; y++) if (lvl.getBlockState(bp(x, y, z)).is(wb)) weedNow++;
    return "seaweed now " + weedNow + " items " + JSON.stringify(itemCounts).substring(0, 200) + " " + G.placed + " now " + lvl.getBlockState(G.placed) + " fluid " + lvl.getFluidState(G.placed) + " item entities " + drops;
  }));
}
if (tick > 300 && tick % 300 == 0) {
  log.info("SERVERSCRIPT: " + P("census t" + tick, function () { return censusOcean(server.overworld()); }));
}
