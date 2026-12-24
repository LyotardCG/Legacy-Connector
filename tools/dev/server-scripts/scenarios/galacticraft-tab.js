// #666/#336: rockets taken from the creative tab (stacks with their NBT: pre-fueled, storage subtypes) used on a merged pad. Needs the pad to merge first.
var X0 = 1300, Y0 = 150, Z0 = 1300;
var AB = Java.type("net.minecraft.world.phys.AABB");
if (typeof RP === "undefined") { RP = realPlayer("Dev"); RP.setGameMode(T("net.minecraft.world.level.GameType").CREATIVE); STACKS = null; L.fp = function () { return RP; }; }
function findPad() { var r = null; L.R.ITEM.keySet().forEach(function (k) { var s = ("" + k).toLowerCase(); if (r == null && s.indexOf("galacticraftcore:") == 0 && s.indexOf("landing") >= 0 && s.indexOf("full") < 0 && !/_\d+$/.test(s)) r = L.R.ITEM.get(k); }); return r; }
function ents() { var es = L.lvl().getEntities(null, new AB(X0 - 3, Y0 - 2, Z0 - 3, X0 + 6, Y0 + 12, Z0 + 6)); var o = []; for (var i = 0; i < es.size(); i++) { var e = es.get(i); if (("" + e.getType()).indexOf("player") < 0) o.push("" + L.R.ENTITY_TYPE.getKey(e.getType())); } return o.join(" "); }
function clear() { var es = L.lvl().getEntities(null, new AB(X0 - 3, Y0 - 2, Z0 - 3, X0 + 6, Y0 + 12, Z0 + 6)); for (var i = 0; i < es.size(); i++) { var e = es.get(i); if (("" + e.getType()).indexOf("player") < 0) e.discard(); } }
if (tick == 0) { L.platform(X0 - 3, Y0, Z0 - 3, 12, 12, 8); RP.teleportTo(L.lvl(), X0 + 1.5, Y0 + 1, Z0 + 5.5, 0, 30); }
if (tick == 20) {
  var lv = L.lvl(), pad = findPad();
  for (var x = 0; x < 3; x++) for (var z = 0; z < 3; z++) {
    var st = new L.IS(pad); RP.setItemInHand(L.Hand.MAIN_HAND, st);
    RP.gameMode.useItemOn(RP, lv, st, L.Hand.MAIN_HAND, new L.BHR(new L.Vec3(X0 + x + 0.5, Y0, Z0 + z + 0.5), L.Dir.UP, new L.BP(X0 + x, Y0 - 1, Z0 + z), false));
  }
  var CMT = T("net.minecraft.world.item.CreativeModeTabs");
  CMT.tryRebuildTabContents(server.getWorldData().enabledFeatures(), true, server.registryAccess());
  STACKS = [];
  L.R.CREATIVE_MODE_TAB.forEach(function (tab) {
    tab.getDisplayItems().forEach(function (s) { var id = "" + L.R.ITEM.getKey(s.getItem()); if (/^galacticraft/.test(id) && /rocket|spaceship/i.test(id) && !/fin|engine|workbench|launcher/i.test(id)) STACKS.push(s.copy()); });
  });
  L.say("tab rocket stacks: " + STACKS.length + " " + STACKS.map(function (s) { return L.R.ITEM.getKey(s.getItem()) + "{" + s.getComponentsPatch() + "}"; }).join(" ; "));
}
for (var q = 0; q < 16; q++) (function (q) {
  L.at(150 + q * 25, function () {
    if (!STACKS || q >= STACKS.length) return;
    var lv = L.lvl(), st = STACKS[q].copy(); clear();
    RP.teleportTo(lv, X0 + 1.5, Y0 + 1, Z0 + 5.5, 0, 30);
    RP.setItemInHand(L.Hand.MAIN_HAND, st);
    var r = RP.gameMode.useItemOn(RP, lv, st, L.Hand.MAIN_HAND, new L.BHR(new L.Vec3(X0 + 1.5, Y0 + 0.2, Z0 + 1.5), L.Dir.UP, new L.BP(X0 + 1, Y0, Z0 + 1), false));
    L.say("TAB " + q + " " + L.R.ITEM.getKey(st.getItem()) + " -> " + r + " ents=" + ents());
  });
})(q);
L.run(tick);
