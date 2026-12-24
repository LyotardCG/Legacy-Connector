// Erebus (1.12.2, #526): a spawner's "max nearby entities" cap must count only entities of the spawned type. Every legacy monster is one host class, so the
// modern BaseSpawner (counts the exact Java class) saw unrelated legacy monsters in range and stayed shut.
//   cat tools/dev/server-scripts/lib.js tools/dev/server-scripts/erebus-spawner-cap-1122.js > run.js  (Erebus in mods/1.12.2)
//   ./gradlew runServerSubTest -PserverTickScript=<abs run.js> -PserverTickScriptFrom=100 -PautostopTicks=700
// Builds a dark stone box with a spawner (cap 3) and 4 immobile monsters of ANOTHER Erebus type with the same host class; prints per 40 ticks how many
// the exact-class count (what vanilla's BaseSpawner asked) and the per-type count see and how many mobs of the spawner's type exist ("EBSPAWN:" lines).
if (typeof eb === "undefined") { eb = { step: 0, crowd: null, mine: null, sp: null, pos: null }; }
function ebOut(s) { log.info("EBSPAWN: " + s); }
var BR = T("net.minecraft.core.registries.BuiltInRegistries"), BP = T("net.minecraft.core.BlockPos");
var level = server.overworld();
if (tick == 20) {
  ebOut(P("setup", function () {
    var byClass = {};
    BR.ENTITY_TYPE.keySet().forEach(function (k) {
      if (("" + k).indexOf("erebus:") != 0) return;
      var type = BR.ENTITY_TYPE.get(k);
      var cat = "" + type.getCategory();
      if (cat != "MONSTER") return;
      var e = null;
      try { e = type.create(level); } catch (x) { return; }
      if (e == null) return;
      var cn = "" + e.getClass().getName();
      (byClass[cn] = byClass[cn] || []).push("" + k);
      e.discard();
    });
    var best = null;
    for (var c in byClass) if (byClass[c].length >= 2 && (best == null || byClass[c].length > byClass[best].length)) best = c;
    ebOut("monster classes: " + JSON.stringify(Object.keys(byClass).map(function (c) { return c + "=" + byClass[c].length; })));
    if (best == null) { ebOut("no two erebus monster types share a host class"); return; }
    var ids = byClass[best].sort();
    var RLc = T("net.minecraft.resources.ResourceLocation");
    var crowdId = "erebus:erebus.antlion";
    var mines = ids.filter(function (i) { return i != crowdId && i.indexOf("boss") < 0; }).slice(0, 4);
    eb.crowd = BR.ENTITY_TYPE.get(RLc.parse(crowdId));
    eb.mines = mines.map(function (i) { return BR.ENTITY_TYPE.get(RLc.parse(i)); });
    eb.mineIds = mines;
    ids = [crowdId, mines.join(",")];
    ebOut("host class " + best + ": crowd " + ids[0] + " (4 of them), spawner mob " + ids[1]);
    var S = T("net.minecraft.world.level.block.Blocks").STONE.defaultBlockState(), A = T("net.minecraft.world.level.block.Blocks").AIR.defaultBlockState();
    level.getChunk(new BP(8, 100, 8));
    for (var x = 3; x <= 13; x++) for (var z = 3; z <= 13; z++) for (var y = 98; y <= 104; y++) {
      var wall = x == 3 || x == 13 || z == 3 || z == 13 || y == 98 || y == 99 || y == 104 || y == 103;
      level.setBlock(new BP(x, y, z), wall ? S : A, 3);
    }
    eb.poss = [new BP(6, 100, 6), new BP(10, 100, 6), new BP(6, 100, 9), new BP(10, 100, 9)];
    eb.pos = new BP(8, 100, 8);
    var BS = T("net.minecraft.world.level.BaseSpawner").class;
    for (var q = 0; q < eb.mines.length; q++) {
      level.setBlock(eb.poss[q], T("net.minecraft.world.level.block.Blocks").SPAWNER.defaultBlockState(), 3);
      var be = level.getBlockEntity(eb.poss[q]);
      var sp = be.getSpawner();
      sp.setEntityId(eb.mines[q], level, level.getRandom(), eb.poss[q]);
      var setf = function (n, v) { var f = BS.getDeclaredField(n); f.setAccessible(true); f.setInt(sp, v); };
      setf("maxNearbyEntities", 3); setf("spawnDelay", 10); setf("minSpawnDelay", 20); setf("maxSpawnDelay", 40); setf("spawnCount", 2);
      be.setChanged();
    }
    level.getServer().setDifficulty(T("net.minecraft.world.Difficulty").NORMAL, true);
    for (var i = 0; i < 4; i++) {
      var m = eb.crowd.spawn(level, new BP(5 + i, 100, 11), T("net.minecraft.world.entity.MobSpawnType").COMMAND);
      if (m != null && m.setNoAi) { m.setNoAi(true); if (m.setPersistenceRequired) m.setPersistenceRequired(); }
    }
    var p = realPlayer("ebcap");
    p.setGameMode(T("net.minecraft.world.level.GameType").CREATIVE);
    p.teleportTo(level, 8.5, 100, 6.5, 0.0, 0.0);
    eb.step = 1;
  }));
}
if (eb.step == 1 && tick > 20 && tick % 40 == 0) {
  ebOut(P("report", function () {
    var AABB = T("net.minecraft.world.phys.AABB");
    var box = new AABB(eb.pos).inflate(6.0);
    var line = "tick " + tick + ": antlion crowd " + level.getEntities(eb.crowd, box, function (e) { return true; }).size();
    for (var q = 0; q < eb.mines.length; q++) line += ", " + eb.mineIds[q] + " " + level.getEntities(eb.mines[q], box, function (e) { return true; }).size();
    ebOut(line + " (cap 3 each)");
  }));
}
