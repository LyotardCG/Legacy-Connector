// #666 Galacticraft 1.7.10: nine landing pads -> full pad + tile; tier 1 rocket used on centre/edge/side faces must spawn and dock.
var X0 = 1300, Y0 = 150, Z0 = 1300;
if (typeof RP === "undefined") { RP = realPlayer("Dev"); RP.setGameMode(T("net.minecraft.world.level.GameType").CREATIVE); STAND = 0; L.fp = function () { return RP; }; }
var AB = Java.type("net.minecraft.world.phys.AABB");
function find(sub) { var r = null; L.R.ITEM.keySet().forEach(function (k) { var s = ("" + k).toLowerCase(); if (r == null && s.indexOf("galacticraftcore:") == 0 && s.indexOf(sub) >= 0 && !/_\d+$/.test(s) && s.indexOf("full") < 0) r = L.R.ITEM.get(k); }); return r; }
function use(item, x, y, z, face, hx, hy, hz) {
  var p = L.fp(), lv = L.lvl();
  var st = new L.IS(item);
  if (STAND) p.teleportTo(lv, X0 + 1.5, Y0 + 0.2, Z0 + 1.5, 0, 60); else p.teleportTo(lv, X0 + 1.5, Y0 + 1, Z0 + 5.5, 0, 0);
  p.setItemInHand(L.Hand.MAIN_HAND, st);
  var hit = new L.BHR(new L.Vec3(hx, hy, hz), face, new L.BP(x, y, z), false);
  return "" + p.gameMode.useItemOn(p, lv, st, L.Hand.MAIN_HAND, hit) + " left=" + p.getMainHandItem().getCount();
}
function ents() { var es = L.lvl().getEntities(null, new AB(X0 - 3, Y0 - 2, Z0 - 3, X0 + 6, Y0 + 12, Z0 + 6)); var o = []; for (var i = 0; i < es.size(); i++) { var e = es.get(i); if (("" + e.getType()).indexOf("fake") < 0) o.push(L.R.ENTITY_TYPE.getKey(e.getType()) + "@" + e.position()); } return o.join(" "); }
function kill() { var es = L.lvl().getEntities(null, new AB(X0 - 3, Y0 - 2, Z0 - 3, X0 + 6, Y0 + 12, Z0 + 6)); for (var i = 0; i < es.size(); i++) { var e = es.get(i); if (("" + e.getType()).indexOf("rocket") >= 0 || ("" + e.getType()).indexOf("spaceship") >= 0) e.discard(); } }
if (tick == 0) {
  L.platform(X0 - 3, Y0, Z0 - 3, 12, 12, 8);
  var lv = L.lvl();
  var names = []; L.R.ITEM.keySet().forEach(function (k) { var s = "" + k; if (s.indexOf("galacticraftcore") == 0 && (/pad|rocket|spaceship/i).test(s)) names.push(s); });
  L.say("items " + names.join(","));
  var pad = find("landing");
  L.say("pad item " + pad);
  for (var x = 0; x < 3; x++) for (var z = 0; z < 3; z++) {
    var p = L.fp(); var st = new L.IS(pad); p.setItemInHand(L.Hand.MAIN_HAND, st); p.teleportTo(lv, X0 + 1.5, Y0 + 1, Z0 + 5.5, 0, 0);
    var r = p.gameMode.useItemOn(p, lv, st, L.Hand.MAIN_HAND, new L.BHR(new L.Vec3(X0 + x + 0.5, Y0, Z0 + z + 0.5), L.Dir.UP, new L.BP(X0 + x, Y0 - 1, Z0 + z), false));
    if (x == 0 && z == 0) L.say("pad place " + r);
  }
}
L.at(30, function () {
  var lv = L.lvl(); var o = [];
  for (var x = 0; x < 3; x++) for (var z = 0; z < 3; z++) {
    var bp = new L.BP(X0 + x, Y0, Z0 + z); var be = lv.getBlockEntity(bp);
    o.push(lv.getBlockState(bp).getBlock() + (be ? "[" + be.getClass().getName() + "]" : ""));
  }
  L.say("pads: " + o.join(" ; "));
});
if (typeof RK === "undefined") RK = [];
L.at(35, function () {
  L.R.ITEM.keySet().forEach(function (k) { var s = "" + k; if (/^galacticraft/.test(s) && /rocket|spaceship/i.test(s) && !/fin|engine|launcher|workbench|cargo|fuel/i.test(s)) RK.push(s); });
  L.say("rocket items " + RK.join(","));
});
L.at(32, function () {
  var lv = L.lvl(), CC = T("net.minecraft.world.level.ClipContext"), o = [];
  for (var x = 0; x < 3; x++) for (var z = 0; z < 3; z++) {
    var bp = new L.BP(X0 + x, Y0, Z0 + z), st = lv.getBlockState(bp);
    var sh = st.getShape(lv, bp), co = st.getCollisionShape(lv, bp);
    var h = lv.clip(new CC(new L.Vec3(X0 + x + 0.5, Y0 + 3, Z0 + z + 0.5), new L.Vec3(X0 + x + 0.5, Y0 - 2, Z0 + z + 0.5), CC.Block.OUTLINE, CC.Fluid.NONE, L.fp()));
    o.push(st.getBlock() + " outline=" + (sh.isEmpty() ? "EMPTY" : sh.max(L.Dir.Axis.Y)) + " coll=" + (co.isEmpty() ? "EMPTY" : co.max(L.Dir.Axis.Y)) + " clip=" + h.getType() + "@" + h.getBlockPos().getY());
  }
  L.say("shapes: " + o.join(" | "));
});
L.at(36, function () { STAND = 1; L.say("standing on pad"); });
for (var q = 0; q < 14; q++) (function (q) {
  L.at(40 + q * 6, function () {
    if (q >= RK.length) return;
    var it = L.R.ITEM.get(L.RL.parse(RK[q]));
    L.say(RK[q] + " centre: " + use(it, X0 + 1, Y0, Z0 + 1, L.Dir.UP, X0 + 1.5, Y0 + 0.4, Z0 + 1.5) + " ents=" + ents());
    kill();
  });
})(q);
L.run(tick);
