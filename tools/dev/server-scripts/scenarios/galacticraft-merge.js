// #336/#666: how many ticks after the ninth landing pad is placed does the 3x3 merge into the full pad (player standing beside it from tick 0)?
var X0 = 1300, Y0 = 150, Z0 = 1300;
if (typeof RP === "undefined") { RP = realPlayer("Dev"); RP.setGameMode(T("net.minecraft.world.level.GameType").CREATIVE); MERGED = -1; PLACED = -1; L.fp = function () { return RP; }; }
function findPad() { var r = null; L.R.ITEM.keySet().forEach(function (k) { var s = ("" + k).toLowerCase(); if (r == null && s.indexOf("galacticraftcore:") == 0 && s.indexOf("landing") >= 0 && s.indexOf("full") < 0 && !/_\d+$/.test(s)) r = L.R.ITEM.get(k); }); return r; }
if (tick == 0) {
  L.platform(X0 - 3, Y0, Z0 - 3, 12, 12, 8);
  var lv = L.lvl();
  RP.teleportTo(lv, X0 + 1.5, Y0 + 1, Z0 + 5.5, 0, 30);
}
if (tick == 20) {
  var lv = L.lvl(), pad = findPad();
  L.say("pad item " + pad + " chunk entity-ticking=" + lv.isPositionEntityTicking(new L.BP(X0, Y0, Z0)));
  for (var x = 0; x < 3; x++) for (var z = 0; z < 3; z++) {
    var st = new L.IS(pad); RP.setItemInHand(L.Hand.MAIN_HAND, st);
    RP.gameMode.useItemOn(RP, lv, st, L.Hand.MAIN_HAND, new L.BHR(new L.Vec3(X0 + x + 0.5, Y0, Z0 + z + 0.5), L.Dir.UP, new L.BP(X0 + x, Y0 - 1, Z0 + z), false));
  }
  PLACED = tick;
}
if (PLACED >= 0 && MERGED < 0 && tick > PLACED) {
  var lv = L.lvl(), n = 0;
  for (var x = 0; x < 3; x++) for (var z = 0; z < 3; z++) { var b = "" + lv.getBlockState(new L.BP(X0 + x, Y0, Z0 + z)).getBlock(); if (b.indexOf("landing_pad}") < 0 && b.indexOf("landingpad}") < 0) n++; }
  if (n >= 9) { MERGED = tick; L.say("merged after " + (tick - PLACED) + " ticks; centre " + lv.getBlockState(new L.BP(X0 + 1, Y0, Z0 + 1)).getBlock()); }
}
if (tick == PLACED + 5 && PLACED >= 0) L.say("5 ticks after: " + lv_state());
function lv_state() { var lv = L.lvl(), o = []; for (var x = 0; x < 3; x++) for (var z = 0; z < 3; z++) o.push(("" + lv.getBlockState(new L.BP(X0 + x, Y0, Z0 + z)).getBlock()).replace("Block{galacticraftcore:", "").replace("}", "")); return o.join(","); }
L.run(tick);
