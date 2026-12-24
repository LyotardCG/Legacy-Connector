// Botania r1.10 (1.12.2, #470) flower check on a headless server: places Pollidisiac, Tiger's Eye, Agricarnation and Munchdew with mana set through
// the sub-tile's own NBT (subTileCmp.mana), puts their trigger nearby (two adult cows + dropped wheat, a lit creeper, wheat crops with a control
// field without a flower, cherry/oak leaves) and prints one BOTANIA line per check: "PASS"/"FAIL" with the numbers.
//   run (jars of Botania in run-subtest/mods/1.12.2):
//   ./gradlew runServerSubTest -PautostopTicks=700 -PserverTickScriptFrom=100 -PserverTickScript=<abs path of this file>
// then read the lines containing "BOTANIA:" in run-subtest/logs/latest.log. Each cell is 16 blocks apart (flower radii never overlap).
// The sky platform at y=200 sits in chunks 0..6 (forceloaded), so no terrain interferes.
var BP = Java.type("net.minecraft.core.BlockPos");
var BIR = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var AABB = Java.type("net.minecraft.world.phys.AABB");
function out(s) { log.info("BOTANIA: " + s); }
function cmd(c) {
  try { server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c); } catch (e) { out("cmd failed " + c + ": " + e); }
}
var lvl = server.overworld();
function fill(x1, y1, z1, x2, y2, z2, b, mode) { cmd("fill " + x1 + " " + y1 + " " + z1 + " " + x2 + " " + y2 + " " + z2 + " " + b + (mode ? " " + mode : "")); }
function be(x, y, z) { return lvl.getBlockEntity(new BP(x, y, z)); }
function subMana(x, y, z) {
  var t = be(x, y, z);
  if (t == null) return "no tile";
  var s = "" + t.saveWithFullMetadata(server.registryAccess());
  var m = /mana:\s*(-?\d+)/.exec(s);
  return m ? m[1] : "nomana[" + s.substring(0, 160) + "]";
}
function entities(typeId, x1, z1, x2, z2) {
  var res = [];
  lvl.getAllEntities().forEach(function (e) {
    if (("" + BIR.ENTITY_TYPE.getKey(e.getType())) == typeId && e.getX() >= x1 && e.getX() <= x2 && e.getZ() >= z1 && e.getZ() <= z2) res.push(e);
  });
  return res;
}
function flower(x, y, z, name, mana) {
  cmd("setblock " + x + " " + y + " " + z + " botania:specialflower{subTileName:\"" + name + "\",subTileCmp:{mana:" + mana + "}} replace");
  var t = be(x, y, z);
  out("placed " + name + " at " + x + " " + y + " " + z + ": tile=" + (t == null ? "null" : t.getClass().getName()) + " mana=" + subMana(x, y, z));
}
function cell(x0, withWalls) {
  fill(x0, 200, 0, x0 + 15, 200, 15, "minecraft:stone");
  fill(x0, 201, 0, x0 + 15, 205, 15, "minecraft:air");
  if (withWalls) fill(x0, 201, 0, x0 + 15, 203, 15, "minecraft:stone", "outline");
}
var X_POL = 0, X_TIG = 16, X_AGR = 32, X_AGC = 48, X_MUN = 64, X_TIC = 80;
if (tick == 1) {
  cmd("forceload add 0 0 111 15");
  cmd("gamerule randomTickSpeed 3");
  cmd("difficulty normal");
}
if (tick == 5) {
  [X_POL, X_TIG, X_AGR, X_AGC, X_MUN, X_TIC].forEach(function (x) { cell(x, true); });
  // Pollidisiac: two adult cows and wheat (aged past 60 ticks so the flower accepts it)
  flower(X_POL + 2, 201, 2, "pollidisiac", 120);
  cmd("summon minecraft:cow " + (X_POL + 6.5) + " 201 6.5 {Age:0}");
  cmd("summon minecraft:cow " + (X_POL + 7.5) + " 201 6.5 {Age:0}");
  cmd("summon minecraft:item " + (X_POL + 5.5) + " 201 5.5 {Age:100,Item:{id:\"minecraft:wheat\",count:6}}");
  // Tiger's Eye: a creeper with a lit fuse; the control creeper in a cell without the flower explodes
  flower(X_TIG + 2, 201, 2, "tigerseye", 500);
  cmd("summon minecraft:creeper " + (X_TIG + 6.5) + " 201 6.5 {Fuse:60,ignited:1b,ExplosionRadius:1b}");
  cmd("summon minecraft:creeper " + (X_TIC + 6.5) + " 201 6.5 {Fuse:60,ignited:1b,ExplosionRadius:1b}");
  // Munchdew: a 3x3 slab of cherry leaves (neighbours are air) and one oak leaf block as a legacy-known control
  flower(X_MUN + 1, 201, 1, "munchdew", 0);
  fill(X_MUN + 5, 202, 5, X_MUN + 7, 202, 7, "minecraft:cherry_leaves[persistent=true]");
  cmd("setblock " + (X_MUN + 8) + " 202 5 minecraft:oak_leaves[persistent=true]");
}
// crops go in later: the platform's light has to exist or the wheat breaks at once
if (tick == 60) {
  // Agricarnation (and the control field): 5x5 farmland around water, wheat age 0
  [X_AGR, X_AGC].forEach(function (x) {
    fill(x + 3, 200, 3, x + 7, 200, 7, "minecraft:farmland[moisture=7]");
    cmd("setblock " + (x + 5) + " 200 5 minecraft:water");
    for (var dx = 3; dx <= 7; dx++) for (var dz = 3; dz <= 7; dz++) if (!(dx == 5 && dz == 5)) cmd("setblock " + (x + dx) + " 201 " + dz + " minecraft:wheat[age=0]");
  });
  flower(X_AGR + 1, 201, 1, "agricarnation", 200);
}
function report(label) {
  out("---- " + label + " (tick " + tick + ")");
  var cows = entities("minecraft:cow", X_POL, 0, X_POL + 15, 15);
  var love = 0; cows.forEach(function (c) { if (c.isInLove()) love++; });
  var wheat = lvl.getAllEntities(), items = 0;
  entities("minecraft:item", X_POL, 0, X_POL + 15, 15).forEach(function (i) { items += i.getItem().getCount(); });
  out((love >= 2 || cows.length > 2 ? "PASS" : "FAIL") + " Pollidisiac: cows=" + cows.length + " inLove=" + love + " wheatLeft=" + items + " mana=" + subMana(X_POL + 2, 201, 2));
  var cr = entities("minecraft:creeper", X_TIG, 0, X_TIG + 15, 15).length, cc = entities("minecraft:creeper", X_TIC, 0, X_TIC + 15, 15).length;
  out((tick < 100 ? "----" : cr == 1 && cc == 0 ? "PASS" : "FAIL") + " Tiger's Eye: creeper next to the flower alive=" + cr + ", control creeper alive=" + cc + " mana=" + subMana(X_TIG + 2, 201, 2));
  function ages(x) {
    var n = 0, g = 0, mx = 0;
    for (var dx = 3; dx <= 7; dx++) for (var dz = 3; dz <= 7; dz++) {
      if (dx == 5 && dz == 5) continue;
      var st = lvl.getBlockState(new BP(x + dx, 201, dz));
      if (st.getBlock() != Java.type("net.minecraft.world.level.block.Blocks").WHEAT) { n++; continue; }
      var a = st.getValue(Java.type("net.minecraft.world.level.block.CropBlock").AGE);
      if (a > 0) g++; if (a > mx) mx = a;
    }
    return "grown=" + g + " maxAge=" + mx + " gone=" + n;
  }
  var a1 = ages(X_AGR), a2 = ages(X_AGC);
  out("Agricarnation: " + a1 + " mana=" + subMana(X_AGR + 1, 201, 1) + " | control field: " + a2);
  var cherry = 0, oak = 0;
  for (var dx = 5; dx <= 7; dx++) for (var dz = 5; dz <= 7; dz++) if (lvl.getBlockState(new BP(X_MUN + dx, 202, dz)).getBlock() == Java.type("net.minecraft.world.level.block.Blocks").CHERRY_LEAVES) cherry++;
  if (lvl.getBlockState(new BP(X_MUN + 8, 202, 5)).getBlock() == Java.type("net.minecraft.world.level.block.Blocks").OAK_LEAVES) oak++;
  out("Munchdew: cherryLeavesLeft=" + cherry + "/9 oakLeft=" + oak + "/1 mana=" + subMana(X_MUN + 1, 201, 1));
}
if (tick == 30 || tick == 100 || tick == 250 || tick == 450 || tick == 650) report("report");
