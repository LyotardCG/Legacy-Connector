// Do explosions break blocks with the layer loaded? Modern Level.explode (TNT/BLOCK/MOB/NONE), /summon tnt, legacy createExplosion on a stone cube, at y 64.
var __p = String(java.lang.System.getProperty("legacyconnector.serverTickScript")).split("\\").join("/");
load(__p.substring(0, __p.lastIndexOf("/") + 1) + "lib-reika.js");
var EI = Java.type("net.minecraft.world.level.Level$ExplosionInteraction");
var X = 600, Z = 600, Y = 64;
function cube2(cx, cy, cz) { var n = 0; for (var a = -3; a <= 3; a++) for (var b = -3; b <= 3; b++) for (var c = -3; c <= 3; c++) if (!lvl().getBlockState(bp(cx + a, cy + c, cz + b)).isAir()) n++; return n; }
function fill(bx) { for (var a = 0; a < 7; a++) for (var b = 0; b < 7; b++) for (var c = 0; c < 7; c++) lvl().setBlock(bp(bx + a, Y - 3 + c, Z + b), Blocks.DIRT.defaultBlockState(), 2); return bx + 3; }
var NF = Java.type("net.neoforged.neoforge.common.NeoForge");
var EP = Java.type("net.neoforged.bus.api.EventPriority");
var EVS = Java.type("net.neoforged.neoforge.event.level.ExplosionEvent$Start");
var EVD = Java.type("net.neoforged.neoforge.event.level.ExplosionEvent$Detonate");
if (tick == 0) {
  EVLOG = [];
  var C = Java.type("java.util.function.Consumer");
  NF.EVENT_BUS.addListener(EP.LOWEST, true, EVS.class, new C({ accept: function (e) { EVLOG.push("Start canceled=" + e.isCanceled()); } }));
  NF.EVENT_BUS.addListener(EP.LOWEST, true, EVD.class, new C({ accept: function (e) { EVLOG.push("Detonate blocks=" + e.getAffectedBlocks().size() + " entities=" + e.getAffectedEntities().size()); } }));
}
if (tick == 2) {
  cmd("gamerule mobGriefing true");
  CASES = [];
  var out = ["gamerule mobGriefing true; mods: " + server.getPlayerList().getPlayerCount()];
  var k = 0;
  ["TNT", "BLOCK", "MOB", "NONE"].forEach(function (name) {
    var cx = fill(X + 10 * k++);
    var ex = lvl().explode(null, cx + 0.5, Y + 0.5, Z + 3.5, 4.0, EI[name]);
    out.push("explode " + name + ": toBlow=" + ex.getToBlow().size() + " cube " + cube2(cx, Y, Z + 3));
  });
  var cx2 = fill(X + 10 * k++);
  cmd("summon minecraft:tnt " + (cx2 + 0.5) + " " + (Y + 0.5) + " " + (Z + 3.5) + " {fuse:1}");
  CASES.push(["/summon tnt", cx2, cube2(cx2, Y, Z + 3)]);
  var cx3 = fill(X + 10 * k++);
  var LW = Java.type("legacyconnector.v1_7_10.net.minecraft.world.World");
  try { var w = LW.mcc$wrap(lvl()); w.createExplosion(null, cx3 + 0.5, Y + 0.5, Z + 3.5, 4.0, true); out.push("legacy createExplosion smoke=true: cube " + cube2(cx3, Y, Z + 3)); } catch (ex) { out.push("legacy createExplosion: skipped " + ex); }
  out.push("events: " + EVLOG.join(" | "));
  out.join("\n");
} else if (tick == 30) {
  CASES.map(function (c) { return c[0] + ": cube " + c[2] + " -> " + cube2(c[1], Y, Z + 3); }).join("\n");
}
