// #132: every fiskheroes display stand item is placed through the item (both halves, as the mod does), broken at the bottom with a survival fake player,
// items counted 7 ticks later. usage: LIBS=lib tools/dev/run-server-script.sh fisk-stands 200 20   (jar in run-subtest/mods/1.7.10)
if (typeof FS === "undefined") FS = { names: [] };
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BP = Java.type("net.minecraft.core.BlockPos");
var AABB = Java.type("net.minecraft.world.phys.AABB");
var RLc = Java.type("net.minecraft.resources.ResourceLocation");
var GM = Java.type("net.minecraft.world.level.GameType");
function at(i) { return new BP((i % 12) * 4 - 20, 120, 40 + Math.floor(i / 12) * 4); }
if (tick == 10) {
  R.ITEM.keySet().forEach(function (k) { if (("" + k).indexOf("fiskheroes:") == 0 && ("" + k).indexOf("stand") >= 0) FS.names.push("" + k); });
  var lv = server.overworld();
  FS.names.forEach(function (n, i) { var p = at(i); lv.getChunk(p); lv.setBlock(p.below(), R.BLOCK.get(RLc.parse("minecraft:stone")).defaultBlockState(), 3); });
  log.info("FS items " + FS.names.length);
}
if (tick == 20) {
  var lv = server.overworld();
  var Fake = Java.type("net.neoforged.neoforge.common.util.FakePlayerFactory");
  var UOC = Java.type("net.minecraft.world.item.context.UseOnContext");
  var BHR = Java.type("net.minecraft.world.phys.BlockHitResult");
  var Dir = Java.type("net.minecraft.core.Direction");
  var Hand = Java.type("net.minecraft.world.InteractionHand");
  var V3 = Java.type("net.minecraft.world.phys.Vec3");
  var IS = Java.type("net.minecraft.world.item.ItemStack");
  var p = Fake.getMinecraft(lv); p.setGameMode(GM.SURVIVAL);
  FS.names.forEach(function (n, i) {
    var pos = at(i);
    p.setPos(pos.getX() + 0.5, 122, pos.getZ() - 2.5);
    var st = new IS(R.ITEM.get(RLc.parse(n)), 1);
    p.setItemInHand(Hand.MAIN_HAND, st);
    var r = st.getItem().useOn(new UOC(lv, p, Hand.MAIN_HAND, st, new BHR(new V3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5), Dir.UP, pos.below(), false)));
    FS["place" + i] = "" + r + " " + lv.getBlockState(pos).getBlock() + " above:" + lv.getBlockState(pos.above()).getBlock();
  });
}
if (tick == 25) {
  var lv = server.overworld();
  var Fake = Java.type("net.neoforged.neoforge.common.util.FakePlayerFactory");
  var p = Fake.getMinecraft(lv);
  FS.names.forEach(function (n, i) { var pos = at(i); p.setPos(pos.getX() + 0.5, 122, pos.getZ() - 2.5); FS["ok" + i] = p.gameMode.destroyBlock(pos); });
}
if (tick == 32) {
  var lv = server.overworld();
  var l = lv.getEntities(null, new AABB(-30, 110, 30, 40, 130, 40 + 4 * 14)), by = {};
  for (var j = 0; j < l.size(); j++) {
    var e = l.get(j);
    if (("" + e.getClass().getSimpleName()).indexOf("ItemEntity") < 0) continue;
    var idx = Math.round((e.getZ() - 40) / 4) * 12 + Math.round((e.getX() + 20) / 4);
    (by[idx] = by[idx] || []).push("" + e.getItem());
  }
  FS.names.forEach(function (n, i) { log.info("FS " + n + " place=" + FS["place" + i] + " destroyed=" + FS["ok" + i] + " -> [" + (by[i] || []).join(",") + "]"); });
}
