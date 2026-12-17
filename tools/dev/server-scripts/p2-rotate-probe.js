if (typeof G === "undefined") G = {};
if (!G.done && tick >= 5) {
  G.done = true;
  var BR = Java.type("net.minecraft.core.registries.BuiltInRegistries");
  var BlockPos = Java.type("net.minecraft.core.BlockPos");
  var Rotation = Java.type("net.minecraft.world.level.block.Rotation");
  var MB = Java.type("net.minecraft.world.level.block.Blocks");
  var level = server.overworld();
  var World = Java.type("legacyconnector.v1_7_10.net.minecraft.world.World");
  var LB = Java.type("legacyconnector.v1_7_10.net.minecraft.init.Blocks");
  var FD = Java.type("legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection");
  var world = World.mcc$wrap(level);
  function P(l, f) { try { f(); } catch (e) { log.info("P2R: " + l + " EXC " + e); } }
  function nbt(p) { var be = level.getBlockEntity(p); return be == null ? "noBE" : String(be.saveWithFullMetadata(level.registryAccess())).substring(0, 160); }
  var x = 6, y = 100, z = 6, pos = new BlockPos(x, y, z);
  // mod blocks whose rotateBlock is overridden
  var it = BR.BLOCK.iterator();
  var want = ["BlockIronChest", "BlockBookstand", "BlockDetector", "BlockMotor"];
  var got = {};
  while (it.hasNext()) {
    var b = it.next(); var lg = null;
    try { lg = b.legacy(); } catch (e) { continue; }
    var cn = String(lg.getClass().getName());
    for (var w = 0; w < want.length; w++) if (cn.indexOf(want[w]) >= 0 && !got[cn]) got[cn] = [b, lg];
  }
  for (var cn in got) {
    var b = got[cn][0], lg = got[cn][1];
    P(cn, function () {
      level.setBlock(pos, b.defaultBlockState(), 3);
      var st = level.getBlockState(pos);
      log.info("P2R: " + cn + " before state=" + st + " meta=" + world.getBlockMetadata(x, y, z) + " nbt=" + nbt(pos));
      // direct legacy call, the old wrench path
      var r = lg.rotateBlock(world, x, y, z, FD.UP);
      log.info("P2R: " + cn + " legacy rotateBlock(UP) -> " + r + " state=" + level.getBlockState(pos) + " meta=" + world.getBlockMetadata(x, y, z) + " nbt=" + nbt(pos));
      level.setBlock(pos, b.defaultBlockState(), 3);
      var s0 = level.getBlockState(pos);
      var rs = s0.rotate(level, pos, Rotation.CLOCKWISE_90);
      log.info("P2R: " + cn + " modern rotate CW90 real level -> returned=" + rs + " world now=" + level.getBlockState(pos) + " nbt=" + nbt(pos));
      // a state that is not at pos: pure
      var other = b.stateForMeta(3);
      var before = String(level.getBlockState(pos)) + nbt(pos);
      var ro = other.rotate(level, pos, Rotation.CLOCKWISE_90);
      log.info("P2R: " + cn + " query with foreign state -> " + ro + " world untouched=" + (before == String(level.getBlockState(pos)) + nbt(pos)));
      level.setBlock(pos, MB.AIR.defaultBlockState(), 3);
    });
  }
  function vanilla(name, mod, lg) {
    P(name, function () {
      level.setBlock(pos, mod, 3);
      var before = level.getBlockState(pos);
      var out = [];
      for (var i = 0; i < 4; i++) {
        var r = lg.rotateBlock(world, x, y, z, FD.UP);
        out.push(r + ":" + level.getBlockState(pos));
      }
      var r2 = lg.rotateBlock(world, x, y, z, FD.NORTH);
      out.push("axisN " + r2 + ":" + level.getBlockState(pos));
      log.info("P2R: vanilla " + name + " start=" + before + " -> " + out.join(" | "));
      level.setBlock(pos, MB.AIR.defaultBlockState(), 3);
    });
  }
  vanilla("furnace", MB.FURNACE.defaultBlockState(), LB.furnace);
  vanilla("piston", MB.PISTON.defaultBlockState(), LB.piston);
  vanilla("dispenser", MB.DISPENSER.defaultBlockState(), LB.dispenser);
  vanilla("stairs", MB.OAK_STAIRS.defaultBlockState(), LB.oak_stairs);
  vanilla("log", MB.OAK_LOG.defaultBlockState(), LB.log);
  vanilla("stone", MB.STONE.defaultBlockState(), LB.stone);
  vanilla("chest", MB.CHEST.defaultBlockState(), LB.chest);
  log.info("P2R: done mods=" + Object.keys(got).join(","));
}
