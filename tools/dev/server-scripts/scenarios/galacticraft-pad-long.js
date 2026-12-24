// #666 (long run): nine landing pads, ONE tier 1 rocket used on the pad centre, then left alone for 1200 ticks with a real player standing on the pad:
// report every 100 ticks whether the rocket still exists (what removes it?). Run with LIBS="lib-rotary rig lib".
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

if (typeof RK === "undefined") RK = [];
if (tick == 0) {
  L.platform(X0 - 3, Y0, Z0 - 3, 12, 12, 8);
  var lv = L.lvl();
  var pad = find("landing");
  for (var x = 0; x < 3; x++) for (var z = 0; z < 3; z++) {
    var p = L.fp(); var st = new L.IS(pad); p.setItemInHand(L.Hand.MAIN_HAND, st); p.teleportTo(lv, X0 + 1.5, Y0 + 1, Z0 + 5.5, 0, 0);
    p.gameMode.useItemOn(p, lv, st, L.Hand.MAIN_HAND, new L.BHR(new L.Vec3(X0 + x + 0.5, Y0, Z0 + z + 0.5), L.Dir.UP, new L.BP(X0 + x, Y0 - 1, Z0 + z), false));
  }
  L.R.ITEM.keySet().forEach(function (k) { var s = "" + k; if (/^galacticraft/.test(s) && /rocket|spaceship/i.test(s) && !/fin|engine|launcher|workbench|cargo|fuel/i.test(s)) RK.push(s); });
  L.say("rocket items " + RK.join(","));
  L.at(36, function () { STAND = 1; });
  L.at(40, function () {
    var it = L.R.ITEM.get(L.RL.parse("galacticraftcore:spaceship"));
    L.say("use " + use(it, X0 + 1, Y0, Z0 + 1, L.Dir.UP, X0 + 1.5, Y0 + 0.4, Z0 + 1.5) + " ents=" + ents());
  });
  for (var q = 1; q <= 12; q++) (function (q) {
    L.at(40 + q * 100, function () {
      var es = L.lvl().getEntities(null, new AB(X0 - 30, Y0 - 30, Z0 - 30, X0 + 30, Y0 + 400, Z0 + 30)), o = [];
      for (var i = 0; i < es.size(); i++) { var e = es.get(i); if (("" + e.getType()).indexOf("fake") < 0 && ("" + e.getType()).indexOf("player") < 0) o.push(L.R.ENTITY_TYPE.getKey(e.getType()) + "@" + e.getY().toFixed(2) + " removed=" + e.isRemoved()); }
      L.say("t+" + q * 100 + " ents=" + o.join(" ; "));
    });
  })(q);
}
L.run(tick);
