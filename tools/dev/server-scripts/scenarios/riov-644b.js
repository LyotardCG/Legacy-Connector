// #644 / #491 The Mists of RioV (1.6.4), server checks of the open points (jar in run-subtest/mods/1.6.4; LIBS=lib):
//  - what a modern natural spawner sees in each RioV dimension (biome list, generator list, final potential spawns, every category), and the mobs that
//    exist there after a stay at night (vanilla mobs among them?)
//  - BonemealEvent reaches the 1.6.4 handler (the mod grows a sapling itself), PlayerChangedDimensionEvent/RespawnEvent do not throw
// Output lines start with RIOV644B.
if (typeof G === "undefined") G = { phase: 0, dims: [], idx: 0, start: 0 };
function rl(s) { log.info("RIOV644B " + s); }
function dimLevels() {
  var r = [];
  server.getAllLevels().forEach(function (l) { var k = "" + l.dimension().location(); if (k.indexOf("minecraft:") != 0) r.push(l); });
  return r;
}
function census(l) {
  var R = T("net.minecraft.core.registries.BuiltInRegistries");
  var n = {};
  l.getAllEntities().forEach(function (e) { var k = "" + R.ENTITY_TYPE.getKey(e.getType()); if (k != "minecraft:player") n[k] = (n[k] || 0) + 1; });
  return JSON.stringify(n);
}
function spawnLists(l) {
  var MC = T("net.minecraft.world.entity.MobCategory"), BP = T("net.minecraft.core.BlockPos"), HM = T("net.minecraft.world.level.levelgen.Heightmap$Types");
  var EH = T("net.neoforged.neoforge.event.EventHooks"), R = T("net.minecraft.core.registries.BuiltInRegistries");
  var out = [];
  l.getChunk(0, 0);
  var y = l.getHeight(HM.MOTION_BLOCKING, 8, 8);
  var pos = new BP(8, y, 8);
  var biome = l.getBiome(pos);
  var key = biome.unwrapKey().map(function (x) { return "" + x.location(); }).orElse("?");
  var cats = MC.values();
  for (var i = 0; i < cats.length; i++) {
    var c = cats[i];
    var own = []; biome.value().getMobSettings().getMobs(c).unwrap().forEach(function (d) { own.push("" + R.ENTITY_TYPE.getKey(d.type)); });
    var base = l.getChunkSource().getGenerator().getMobsAt(biome, l.structureManager(), c, pos);
    var fin = []; EH.getPotentialSpawns(l, c, pos, base).unwrap().forEach(function (d) { fin.push("" + R.ENTITY_TYPE.getKey(d.type) + "x" + d.getWeight().asInt()); });
    out.push(c + " biome=[" + own.join(",") + "] final=[" + fin.join(",") + "]");
  }
  return l.dimension().location() + " y=" + y + " biome=" + key + "\n    " + out.join("\n    ");
}
if (tick == 3) {
  G.sp = realPlayer("rivtester");
  var Diff = T("net.minecraft.world.Difficulty");
  server.setDifficulty(Diff.HARD, true);
  var names = []; dimLevels().forEach(function (l) { names.push("" + l.dimension().location()); G.dims.push(l); });
  rl("levels " + names.join(" "));
}
if (tick == 6) {
  rl(P("spawn lists", function () { var s = ""; G.dims.forEach(function (l) { s += "\n  " + spawnLists(l); }); return s; }));
}
// bone meal in the overworld: a RioV sapling grown by the mod's own BonemealEvent handler (1.6.4 BonemealEvent.x/y/z/world)
if (tick == 10) {
  rl(P("bonemeal", function () {
    var R = T("net.minecraft.core.registries.BuiltInRegistries"), BP = T("net.minecraft.core.BlockPos"), RL = T("net.minecraft.resources.ResourceLocation");
    var sap = null; R.BLOCK.keySet().forEach(function (k) { if (("" + k).indexOf("glimmerwood") >= 0 && ("" + k).indexOf("sapling") >= 0) sap = k; });
    if (sap == null) return "no glimmerwood sapling block registered";
    var lvl = server.overworld();
    var pos = new BP(40, 120, 40);
    lvl.getChunk(2, 2);
    for (var dx = -4; dx <= 4; dx++) for (var dz = -4; dz <= 4; dz++) for (var dy = 0; dy < 14; dy++) lvl.setBlock(pos.offset(dx, dy, dz), T("net.minecraft.world.level.block.Blocks").AIR.defaultBlockState(), 3);
    lvl.setBlock(pos.below(), T("net.minecraft.world.level.block.Blocks").DIRT.defaultBlockState(), 3);
    lvl.setBlock(pos, R.BLOCK.get(sap).defaultBlockState(), 3);
    G.sapPos = pos; G.sapKey = "" + sap;
    var stack = new (T("net.minecraft.world.item.ItemStack"))(T("net.minecraft.world.item.Items").BONE_MEAL, 64);
    var res = T("net.minecraft.world.item.BoneMealItem").applyBonemeal(stack, lvl, pos, G.sp);
    G.bmRes = res;
    return sap + " applyBonemeal=" + res + " block now " + R.BLOCK.getKey(lvl.getBlockState(pos).getBlock());
  }));
}
if (tick == 14) {
  rl(P("bonemeal after", function () {
    var R = T("net.minecraft.core.registries.BuiltInRegistries"), lvl = server.overworld(), n = 0, kinds = {};
    for (var dx = -6; dx <= 6; dx++) for (var dz = -6; dz <= 6; dz++) for (var dy = 0; dy < 16; dy++) {
      var b = R.BLOCK.getKey(lvl.getBlockState(G.sapPos.offset(dx, dy, dz)).getBlock()); var s = "" + b;
      if (s.indexOf("minecraft:") != 0) { n++; kinds[s] = (kinds[s] || 0) + 1; }
    }
    return "mod blocks within the 13x13x16 box: " + n + " " + JSON.stringify(kinds);
  }));
}
// dimension stays: teleport the player, night, wait, count
var STAY = 500, FROM = 40;
if (tick >= FROM) {
  var i = Math.floor((tick - FROM) / STAY), t = (tick - FROM) % STAY;
  if (i < G.dims.length) {
    var l = G.dims[i];
    if (t == 0) {
      rl(P("tp " + l.dimension().location(), function () {
        var HM = T("net.minecraft.world.level.levelgen.Heightmap$Types");
        for (var cx = -3; cx <= 3; cx++) for (var cz = -3; cz <= 3; cz++) l.getChunk(cx, cz);
        var y = l.getHeight(HM.MOTION_BLOCKING, 8, 8);
        G.sp.teleportTo(l, 8.5, y + 1, 8.5, 0, 0);
        l.setDayTime(13000);
        return "y=" + y + " census at arrival " + census(l);
      }));
    }
    if (t == 250) l.setDayTime(18000);
    if (t == STAY - 1) {
      rl("after stay in " + l.dimension().location() + ": " + census(l));
    }
  } else if (G.phase == 0) {
    G.phase = 1;
    rl(P("respawn", function () {
      // back to the overworld, then the same path a death takes
      var lvl = server.overworld();
      G.sp.teleportTo(lvl, 0.5, 120, 0.5, 0, 0);
      return "teleported back to " + G.sp.level().dimension().location();
    }));
  }
}
