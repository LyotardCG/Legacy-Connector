if (typeof G === "undefined") G = {};
if (!G.done && tick >= 5) {
  G.done = true;
  var BR = Java.type("net.minecraft.core.registries.BuiltInRegistries");
  var BlockPos = Java.type("net.minecraft.core.BlockPos");
  var Direction = Java.type("net.minecraft.core.Direction");
  var Explosion = Java.type("net.minecraft.world.level.Explosion");
  var BI = Java.type("net.minecraft.world.level.Explosion.BlockInteraction");
  var MB = Java.type("net.minecraft.world.level.block.Blocks");
  var Wire = Java.type("net.minecraft.world.level.block.RedStoneWireBlock");
  var level = server.overworld();
  function P(l, f) { try { f(); } catch (e) { log.info("P12: " + l + " EXC " + e); } }
  var x = 6, y = 100, z = 6, pos = new BlockPos(x, y, z);
  var ex = new Explosion(level, null, x + .5, y + .5, z + .5, 4.0, false, BI.KEEP);
  function flag(core, name) { var f = core.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(core); }
  var it = BR.BLOCK.iterator(); var conn = [], nodrop = [], noconn = [], n = 0;
  while (it.hasNext()) {
    var b = it.next(); var core = null;
    try { core = b.mcc$core(); } catch (e) { continue; }
    if (core == null || String(core.getClass().getName()).indexOf("1122") < 0) continue;
    n++;
    P("flags", function () {
      if (flag(core, "redstoneConnect")) conn.push(b);
      if (flag(core, "explosionDrops")) nodrop.push(b);
    });
  }
  log.info("P12: 1.12.2 adapters=" + n + " overridingConnect=" + conn.length + " overridingExplosionDrops=" + nodrop.length);
  function dust(b, key) {
    level.setBlock(new BlockPos(x + 1, y - 1, z), MB.STONE.defaultBlockState(), 3);
    level.setBlock(new BlockPos(x + 1, y, z), MB.REDSTONE_WIRE.defaultBlockState(), 3);
    level.setBlock(pos, b.defaultBlockState(), 3);
    var w = level.getBlockState(new BlockPos(x + 1, y, z));
    var st = level.getBlockState(pos);
    var ans = [];
    var ds = [Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, null];
    for (var i = 0; i < 5; i++) ans.push((ds[i] ? ds[i].getName() : "diag") + "=" + st.canRedstoneConnectTo(level, pos, ds[i]));
    log.info("P12: connect " + key + " answers " + ans.join(" ") + "; dust at +x west=" + w.getValue(Wire.WEST));
    level.setBlock(new BlockPos(x + 1, y, z), MB.AIR.defaultBlockState(), 3);
    level.setBlock(pos, MB.AIR.defaultBlockState(), 3);
  }
  for (var i = 0; i < conn.length; i++) {
    var b = conn[i], key = BR.BLOCK.getKey(b).toString();
    P(key, function () {
      level.setBlock(pos, b.defaultBlockState(), 3);
      var st = level.getBlockState(pos);
      log.info("P12: vertical " + key + " up=" + st.canRedstoneConnectTo(level, pos, Direction.UP) + " down=" + st.canRedstoneConnectTo(level, pos, Direction.DOWN) + " east=" + st.canRedstoneConnectTo(level, pos, Direction.EAST));
      level.setBlock(pos, MB.AIR.defaultBlockState(), 3);
    });
  }
  var yes = 0, no = 0;
  for (var i = 0; i < conn.length && i < 400; i++) {
    var b = conn[i], key = BR.BLOCK.getKey(b).toString();
    P(key, function () {
      level.setBlock(pos, b.defaultBlockState(), 3);
      var st = level.getBlockState(pos);
      var any = st.canRedstoneConnectTo(level, pos, Direction.EAST) || st.canRedstoneConnectTo(level, pos, Direction.NORTH);
      level.setBlock(pos, MB.AIR.defaultBlockState(), 3);
      if (any && yes < 2) { yes++; dust(b, key); } else if (!any && no < 2) { no++; dust(b, key); }
    });
  }
  for (var i = 0; i < nodrop.length && i < 12; i++) {
    var b = nodrop[i], key = BR.BLOCK.getKey(b).toString();
    P(key, function () {
      level.setBlock(pos, b.defaultBlockState(), 3);
      var st = level.getBlockState(pos);
      log.info("P12: canDropFromExplosion " + key + " = " + st.canDropFromExplosion(level, pos, ex));
      level.setBlock(pos, MB.AIR.defaultBlockState(), 3);
    });
  }
  log.info("P12: control stone canDrop=" + MB.STONE.defaultBlockState().canDropFromExplosion(level, pos, ex));
  log.info("P12: done");
}
