// P2 block hooks probe: runs once at tick 5 on the overworld
if (typeof G === "undefined") G = {};
if (!G.done && tick >= 5) {
  G.done = true;
  var BR = Java.type("net.minecraft.core.registries.BuiltInRegistries");
  var BlockPos = Java.type("net.minecraft.core.BlockPos");
  var Direction = Java.type("net.minecraft.core.Direction");
  var Rotation = Java.type("net.minecraft.world.level.block.Rotation");
  var Explosion = Java.type("net.minecraft.world.level.Explosion");
  var BI = Java.type("net.minecraft.world.level.Explosion.BlockInteraction");
  var ItemStack = Java.type("net.minecraft.world.item.ItemStack");
  var Blocks = Java.type("net.minecraft.world.level.block.Blocks");
  var level = server.overworld();
  var LevelClass = Java.type("legacyconnector.v1_7_10.net.minecraft.world.World");
  var world = LevelClass.mcc$wrap(level);
  function P(label, fn) { try { fn(); } catch (e) { log.info("P2: " + label + " EXC " + e); } }
  var it = BR.BLOCK.iterator();
  var found = {};
  while (it.hasNext()) {
    var b = it.next();
    var lg = null;
    try { if (b.getClass().getName().indexOf("LegacyConnector") < 0 && b.getClass().getName().indexOf("legacyconnector") < 0) continue; lg = b.legacy(); } catch (e) { continue; }
    var cn = String(lg.getClass().getName());
    var key = BR.BLOCK.getKey(b).toString();
    if (cn.indexOf("BlockRubyOre") >= 0 || cn.indexOf("BlockStoneOre") >= 0 || cn.indexOf("BlockLamp") >= 0 || cn.indexOf("BlockCobblestoneCompressed") >= 0 || cn.indexOf("BlockBUD") >= 0 || cn.indexOf("BlockIgniter") >= 0 || cn.indexOf("BlockPortal") >= 0 || cn.indexOf("BlockBedrockium") >= 0) found[cn] = [b, lg, key];
  }
  var x = 4, y = 100, z = 4;
  var pos = new BlockPos(x, y, z);
  var ex = new Explosion(level, null, x + 0.5, y + 0.5, z + 0.5, 4.0, false, BI.KEEP);
  for (var cn in found) {
    var b = found[cn][0], lg = found[cn][1], key = found[cn][2];
    log.info("P2: block " + key + " " + cn);
    P("expl " + key, function () {
      for (var meta = 0; meta < 3; meta++) {
        var st = b.defaultBlockState();
        try { st = b.stateForMeta(meta); } catch (e) {}
        level.setBlock(pos, st, 3);
        var viaState = level.getBlockState(pos).getExplosionResistance(level, pos, ex);
        var direct = lg.getExplosionResistance(null, world, x, y, z, x + 0.5, y + 0.5, z + 0.5);
        var stat = b.getExplosionResistance();
        log.info("P2: " + key + " meta " + meta + " resistance(state)=" + viaState + " legacy8=" + direct + " static=" + stat);
      }
    });
    P("drop " + key, function () {
      var st = level.getBlockState(pos);
      var legacyEx = new (Java.type("legacyconnector.v1_7_10.net.minecraft.world.Explosion"))(world, null, x + 0.5, y + 0.5, z + 0.5, 4.0);
      log.info("P2: " + key + " canDropFromExplosion(state)=" + st.canDropFromExplosion(level, pos, ex) + " legacy=" + lg.canDropFromExplosion(legacyEx));
    });
    P("xp " + key, function () {
      var st = level.getBlockState(pos);
      var tot = 0;
      for (var i = 0; i < 20; i++) tot += st.getExpDrop(level, pos, null, null, ItemStack.EMPTY);
      log.info("P2: " + key + " getExpDrop x20 sum=" + tot + " (legacy direct sample=" + lg.getExpDrop(world, 0, 0) + ")");
    });
    P("redstone " + key, function () {
      var st = level.getBlockState(pos);
      var dirs = [Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST, null];
      var out = "";
      for (var d = 0; d < 5; d++) {
        var side = d < 4 ? d : -1;
        out += (dirs[d] ? dirs[d].getName() : "diag") + ": state=" + st.canRedstoneConnectTo(level, pos, dirs[d]) + " legacy(" + side + ")=" + lg.canConnectRedstone(world, x, y, z, side) + "  ";
      }
      log.info("P2: " + key + " " + out);
    });
    P("rotate " + key, function () {
      var st = level.getBlockState(pos);
      var r = st.rotate(level, pos, Rotation.CLOCKWISE_90);
      log.info("P2: " + key + " rotate before=" + st + " after=" + level.getBlockState(pos) + " returned=" + r);
    });
    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
  }
  // dust shape next to the first block that answers differently at runtime
  P("dust", function () {
    for (var cn in found) {
      var b = found[cn][0], key = found[cn][2];
      level.setBlock(new BlockPos(x + 1, y - 1, z), Blocks.STONE.defaultBlockState(), 3);
      level.setBlock(new BlockPos(x, y - 1, z + 1), Blocks.STONE.defaultBlockState(), 3);
      level.setBlock(new BlockPos(x + 1, y, z), Blocks.REDSTONE_WIRE.defaultBlockState(), 3);
      level.setBlock(new BlockPos(x, y, z + 1), Blocks.REDSTONE_WIRE.defaultBlockState(), 3);
      level.setBlock(pos, b.defaultBlockState(), 3);
      var w = level.getBlockState(new BlockPos(x + 1, y, z));
      var w2 = level.getBlockState(new BlockPos(x, y, z + 1));
      log.info("P2: dust beside " + key + ": wire at +x west=" + w.getValue(Java.type("net.minecraft.world.level.block.RedStoneWireBlock").WEST) + "; wire at +z north=" + w2.getValue(Java.type("net.minecraft.world.level.block.RedStoneWireBlock").NORTH));
      level.setBlock(new BlockPos(x + 1, y, z), Blocks.AIR.defaultBlockState(), 3);
      level.setBlock(new BlockPos(x, y, z + 1), Blocks.AIR.defaultBlockState(), 3);
      level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }
  });
  log.info("P2: done, found " + Object.keys(found).length);
}
