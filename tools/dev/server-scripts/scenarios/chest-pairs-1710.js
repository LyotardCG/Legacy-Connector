// #516 two adjacent vanilla chests a 1.7.10 generator places (OreSpawn GenericDungeon.makeRubberDuckyPond: setBlock(x, y, z, Blocks.chest, 0, 2) twice)
// are ONE double chest in 1.7.10. Calls the generator inside one chunk and across a chunk border and reads both block states, the container size
// from each side (expect 54) and the legacy metadata (the facing, 2..5). Run: LIBS=lib tools/dev/run-server-script.sh <this file> 400 60 --fresh,
// OreSpawn 1.7.10 jar in run-subtest/mods/1.7.10. Output lines start with CHEST516.
if (typeof G === "undefined") G = { done: false };
function cl(s) { log.info("CHEST516 " + s); }
function chestsIn(level, cx, cy, cz) {
  var BP = T("net.minecraft.core.BlockPos"), CB = T("net.minecraft.world.level.block.ChestBlock");
  var out = [];
  for (var dx = -3; dx <= 3; dx++) for (var dz = -3; dz <= 3; dz++) for (var dy = -2; dy <= 12; dy++) {
    var p = new BP(cx + dx, cy + dy, cz + dz), st = level.getBlockState(p);
    if (st.getBlock() instanceof CB) {
      var c = CB.getContainer(st.getBlock(), st, level, p, true);
      var lw = lworld(level);
      out.push(p.getX() + "," + p.getY() + "," + p.getZ() + " type=" + st.getValue(CB.TYPE) + " facing=" + st.getValue(CB.FACING) + " slots=" + (c == null ? "null" : c.getContainerSize())
        + " meta=" + lw.getBlockMetadata(p.getX(), p.getY(), p.getZ()));
    }
  }
  return out;
}
if (tick == 5 && !G.done) {
  G.done = true;
  var level = server.overworld();
  var GD = T("danger.orespawn.GenericDungeon");
  [[40, 0], [15, 0], [7, 0]].forEach(function (xz, i) {
    cl(P("pond " + xz, function () {
      var x = xz[0] + i * 64, z = 40 + i * 64;
      for (var cx = (x >> 4) - 2; cx <= (x >> 4) + 2; cx++) for (var cz = (z >> 4) - 2; cz <= (z >> 4) + 2; cz++) level.getChunk(cx, cz);
      var y = 100;
      new GD().makeRubberDuckyPond(lworld(level), x, y, z);
      var found = chestsIn(level, x, y + 5, z);
      return "x=" + x + " (chunk border at x&15=15: " + ((x & 15) == 15) + ") chests: " + found.join(" | ");
    }));
  });
}

// ---- buried Large Worm spawner (#516): 1.7.10's spawner made the mob and asked only its own getCanSpawnHere; 1.21.1 first refuses a candidate whose
// box collides. Flat dirt pad, grass on top, spawner at y=6 under it, delay 20, player 5 blocks away. Expect Large Worms near the spawner.
function wormType() {
  var R = T("net.minecraft.core.registries.BuiltInRegistries"), found = null, all = [];
  R.ENTITY_TYPE.keySet().forEach(function (k) {
    var s = "" + k;
    if (s.toLowerCase().replace(/_/g, "").indexOf("worm") >= 0) all.push(s);
    if (found == null && s.toLowerCase().replace(/_/g, "").indexOf("largeworm") >= 0) found = k;
    if (found == null && s.toLowerCase().replace(/_/g, "").indexOf("wormlarge") >= 0) found = k;
  });
  cl("worm types: " + all.join(","));
  return found;
}
function wormCount(level, x, z) {
  var AABB = T("net.minecraft.world.phys.AABB"), R = T("net.minecraft.core.registries.BuiltInRegistries"), out = [];
  level.getEntities(null, new AABB(x - 12, 0, z - 12, x + 12, 40, z + 12)).forEach(function (e) {
    var k = "" + R.ENTITY_TYPE.getKey(e.getType());
    if (k.toLowerCase().replace(/_/g, "").indexOf("worm") >= 0) out.push(k + "@" + Math.round(e.getY() * 10) / 10);
  });
  return out;
}
if (tick == 12) {
  cl(P("buried spawner setup", function () {
    var level = server.overworld(), BP = T("net.minecraft.core.BlockPos"), B = T("net.minecraft.world.level.block.Blocks");
    var x0 = 300, z0 = 300, sx = 309, sz = 309;
    for (var cx = (x0 >> 4) - 1; cx <= (x0 + 20 >> 4) + 1; cx++) for (var cz = (z0 >> 4) - 1; cz <= (z0 + 20 >> 4) + 1; cz++) level.getChunk(cx, cz);
    for (var x = x0; x < x0 + 19; x++) for (var z = z0; z < z0 + 19; z++) {
      for (var y = 0; y <= 6; y++) level.setBlock(new BP(x, y, z), B.DIRT.defaultBlockState(), 2);
      level.setBlock(new BP(x, 7, z), B.GRASS_BLOCK.defaultBlockState(), 2);
      for (var y2 = 8; y2 < 20; y2++) level.setBlock(new BP(x, y2, z), B.AIR.defaultBlockState(), 2);
    }
    var wt = wormType();
    if (wt == null) return "no large worm entity type registered";
    var sp = new BP(sx, 6, sz);
    level.setBlock(sp, B.SPAWNER.defaultBlockState(), 3);
    var be = level.getBlockEntity(sp), ra = level.registryAccess();
    be.setEntityId(T("net.minecraft.core.registries.BuiltInRegistries").ENTITY_TYPE.get(wt), level.getRandom());
    var tag = be.saveWithFullMetadata(ra);
    tag.putShort("Delay", 20);
    be.loadWithComponents(tag, ra);
    be.setChanged();
    G.worm = { level: level, x: sx, z: sz, t0: tick };
    if (!G.sp) G.sp = realPlayer("wormtester");
    G.sp.teleportTo(level, sx + 5.5, 8, sz + 0.5, 0, 0);
    return "spawner at " + sp + " type " + wt + " block " + level.getBlockState(sp).getBlock() + " player at 5 blocks";
  }));
}
if (G.worm && tick > 12 && (tick - 12) % 100 == 0) {
  cl("worms at tick +" + (tick - 12) + ": " + JSON.stringify(wormCount(G.worm.level, G.worm.x, G.worm.z)));
}
