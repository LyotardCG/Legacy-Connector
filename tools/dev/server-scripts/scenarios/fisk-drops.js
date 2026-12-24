// #132: Fisk's Superheroes blocks: place each fiskheroes block near the spawn (loaded chunks), break it with a survival fake player
// (ServerPlayerGameMode.destroyBlock = the real player path: loot + the block's breakBlock hook), count item entities a few ticks later.
// usage: LIBS=lib tools/dev/run-server-script.sh fisk-drops 200 20   (jar in run-subtest/mods/1.7.10)
if (typeof FD === "undefined") FD = { names: [], pos: [] };
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BP = Java.type("net.minecraft.core.BlockPos");
var AABB = Java.type("net.minecraft.world.phys.AABB");
var RLc = Java.type("net.minecraft.resources.ResourceLocation");
function at(i) { return new BP((i % 12) * 4 - 20, 120, 40 + Math.floor(i / 12) * 4); }
if (tick == 10) {
  var lv = server.overworld();
  R.BLOCK.keySet().forEach(function (k) { if (("" + k).indexOf("fiskheroes:") == 0) FD.names.push("" + k); });
  FD.names.forEach(function (n, i) {
    var p = at(i);
    lv.getChunk(p);
    lv.setBlock(p.below(), R.BLOCK.get(RLc.parse("minecraft:stone")).defaultBlockState(), 3);
    lv.setBlock(p, R.BLOCK.get(RLc.parse(n)).defaultBlockState(), 3);
  });
  log.info("FD blocks " + FD.names.length);
}
if (tick == 25) {
  var lv = server.overworld();
  var Fake = Java.type("net.neoforged.neoforge.common.util.FakePlayerFactory");
  var GM = Java.type("net.minecraft.world.level.GameType");
  var p = Fake.getMinecraft(lv);
  p.setGameMode(GM.SURVIVAL);
  FD.names.forEach(function (n, i) {
    var pos = at(i);
    p.setPos(pos.getX() + 0.5, 121, pos.getZ() + 0.5);
    var ok; try { ok = p.gameMode.destroyBlock(pos); } catch (e) { ok = "ERR " + e; }
    FD["ok" + i] = ok;
  });
}
if (tick == 32) {
  var lv = server.overworld();
  var l = lv.getEntities(null, new AABB(-30, 110, 30, 40, 130, 40 + 4 * 14));
  var by = {};
  for (var j = 0; j < l.size(); j++) {
    var e = l.get(j);
    if (("" + e.getClass().getSimpleName()).indexOf("ItemEntity") < 0) continue;
    var idx = Math.round((e.getZ() - 40) / 4) * 12 + Math.round((e.getX() + 20) / 4);
    (by[idx] = by[idx] || []).push("" + e.getItem());
  }
  var none = [];
  FD.names.forEach(function (n, i) { var d = by[i] || []; log.info("FD " + n + " destroyed=" + FD["ok" + i] + " -> [" + d.join(",") + "]"); if (!d.length) none.push(n); });
  log.info("FD NONE " + none.length + ": " + none.join(" "));
}
