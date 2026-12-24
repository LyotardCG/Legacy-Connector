// #694/#674: explosions through the legacy World API and a primed TNT at y 64, -50 and -60 (cube of stone), and the sound a placed legacy door emits.
// run: ./gradlew runServerSubTest -PsubTestDir=<dir> -PautostopTicks=120 -PserverTickScriptFrom=100 -PserverTickScript=<abs path>   (flat world)
var __p = String(java.lang.System.getProperty("legacyconnector.serverTickScript")).split("\\").join("/");
load(__p.substring(0, __p.lastIndexOf("/") + 1) + "lib-reika.js");
var WBR = { wrap: function (l) { return Java.type("legacyconnector.v1_7_10.net.minecraft.world.World").mcc$wrap(l); } };
var LB = Java.type("legacyconnector.v1_7_10.net.minecraft.init.Blocks");
var X = 800, Z = 800;
var NF = Java.type("net.neoforged.neoforge.common.NeoForge");
var EP = Java.type("net.neoforged.bus.api.EventPriority");
var PSE = Java.type("net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition");
if (typeof SOUNDS === "undefined") SOUNDS = [];
if (tick == 0) {
  NF.EVENT_BUS.addListener(EP.NORMAL, false, PSE.class, new (Java.type("java.util.function.Consumer"))({ accept: function (e) { try { SOUNDS.push(String(e.getSound().value().getLocation()) + "@" + Math.floor(e.getPosition().y)); } catch (x) { SOUNDS.push("?" + x); } } }));
  "listener";
} else if (tick == 2) {
  var w = WBR.wrap(lvl()), out = [];
  cmd("gamerule mobGriefing true");
  cmd("gamerule tntExplosionDropDecay false");
  var ys = [64, -50, -60], k = 0;
  function cube(cx, cy, cz) { var n = 0; for (var a = -3; a <= 3; a++) for (var b = -3; b <= 3; b++) for (var c = -3; c <= 3; c++) if (!lvl().getBlockState(bp(cx + a, cy + c, cz + b)).isAir()) n++; return n; }
  function fill(bx, by, bz) { for (var a = 0; a < 7; a++) for (var b = 0; b < 7; b++) for (var c = 0; c < 7; c++) lvl().setBlock(bp(bx + a, by - 3 + c, bz + b), Blocks.DIRT.defaultBlockState(), 2); }
  EXPL = [];
  ys.forEach(function (Y) {
    ["modern", "legacy createExplosion", "legacy newExplosion"].forEach(function (kind) {
      var bx = X + 10 * (k++), cx = bx + 3, cz = Z + 3;
      fill(bx, Y, Z);
      var before = cube(cx, Y, cz);
      try {
        if (kind == "modern") lvl().explode(null, cx + 0.5, Y + 0.5, cz + 0.5, 4.0, Java.type("net.minecraft.world.level.Level$ExplosionInteraction").TNT);
        else if (kind == "legacy createExplosion") w.createExplosion(null, cx + 0.5, Y + 0.5, cz + 0.5, 4.0, true);
        else w.newExplosion(null, cx + 0.5, Y + 0.5, cz + 0.5, 4.0, false, true);
      } catch (ex) { out.push("threw " + ex); }
      EXPL.push([Y + " " + kind, cx, Y, cz]);
      out.push("y " + Y + " " + kind + ": " + before + " -> " + cube(cx, Y, cz));
    });
  });
  // primed TNT, modern entity, fuse 5 ticks, at the three heights (cube placed below it)
  cmd("forceload add " + X + " " + Z + " " + (X + 200) + " " + (Z + 15)); // far chunks do not tick entities without a player or a ticket
  TNTS = [];
  ys.forEach(function (Y) {
    var bx = X + 10 * (k++), cx = bx + 3, cz = Z + 3;
    fill(bx, Y, Z);
    var t = Java.type("net.minecraft.world.entity.item.PrimedTnt");
    var e = new t(lvl(), cx + 0.5, Y + 0.5, cz + 0.5, null);
    e.setFuse(5);
    lvl().addFreshEntity(e);
    TNTS.push([Y, cx, cz, cube(cx, Y, cz), e]);
  });
  // a legacy EntityTNTPrimed (the shim class mods extend) spawned through the legacy world
  try {
    var LT = Java.type("legacyconnector.v1_7_10.net.minecraft.entity.item.EntityTNTPrimed");
    var bx2 = X + 10 * (k++), cx2 = bx2 + 3, cz2 = Z + 3;
    fill(bx2, -60, Z);
    var lt = new LT(w, cx2 + 0.5, -59.5, cz2 + 0.5, null);
    lt.fuse = 5;
    out.push("legacy tnt spawn=" + w.spawnEntityInWorld(lt));
    LTNT = [cx2, cz2, cube(cx2, -60, cz2), lt];
  } catch (ex) { out.push("legacy tnt: " + ex); }
  try {
    var GR = Java.type("net.minecraft.world.level.GameRules");
    out.push("gamerules: mobGriefing=" + lvl().getGameRules().getBoolean(GR.RULE_MOBGRIEFING) + " blockDecay=" + lvl().getGameRules().getBoolean(GR.RULE_BLOCK_EXPLOSION_DROP_DECAY));
    fill(X + 200, 100, Z);
    var ex = lvl().explode(null, X + 203.5, 100.5, Z + 3.5, 4.0, Java.type("net.minecraft.world.level.Level$ExplosionInteraction").TNT);
    out.push("explode returned " + ex + " class " + (ex == null ? "-" : ex.getClass().getName()) + " toBlow=" + (ex == null ? "-" : ex.getToBlow().size()) + " cube now " + cube(X + 203, 100, Z + 3) + " centre block " + lvl().getBlockState(bp(X + 203, 100, Z + 3)));
  } catch (ex2) { out.push("diag " + ex2); }
  var MH2 = Java.type("legacyconnector.v1_7_10.net.minecraft.util.MathHelper");
  out.push("MathHelper.floor_double(-60.5)=" + MH2.floor_double(-60.5) + " (1.7.10: -61) floor_float(-0.5)=" + MH2.floor_float(-0.5) + " (1.7.10: -1)");
  // a door through the legacy placement call
  var ID = Java.type("legacyconnector.v1_7_10.net.minecraft.item.ItemDoor");
  SOUNDS.length = 0;
  lvl().setBlock(bp(X, 63, Z + 40), Blocks.DIRT.defaultBlockState(), 2);
  ID.placeDoorBlock(w, X, 64, Z + 40, 0, LB.wooden_door);
  out.push("door placed: " + lvl().getBlockState(bp(X, 64, Z + 40)).getBlock() + " sounds=" + SOUNDS.join(","));
  out.join("\n");
} else if (tick == 40) {
  var o = [];
  EXPL.forEach(function (x) { o.push("after 38 ticks, y " + x[0] + ": cube now " + cube2(x[1], x[2], x[3])); });
  TNTS.forEach(function (t) { o.push("primed tnt y " + t[0] + ": removed=" + t[4].isRemoved() + " cube " + t[3] + " -> " + cube2(t[1], t[0], t[2])); });
  if (LTNT) o.push("legacy primed tnt y -60: cube " + LTNT[2] + " -> " + cube2(LTNT[0], -60, LTNT[1]));
  o.join("\n");
}
function cube2(cx, cy, cz) { var n = 0; for (var a = -3; a <= 3; a++) for (var b = -3; b <= 3; b++) for (var c = -3; c <= 3; c++) if (!lvl().getBlockState(bp(cx + a, cy + c, cz + b)).isAir()) n++; return n; }
