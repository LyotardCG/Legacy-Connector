// Issue 268 (MineFactory Reloaded energy cable). Jars in run-subtest/mods/1.7.10: CoFHCore, CoFHLib, MineFactoryReloaded 2.8.1.
// Run: LIBS=lib bash tools/dev/run-server-script.sh <abs path of this file> 700 0 --fresh ; output lines start with Q:
function q(s) { log.info("Q: " + s); }
function L(label, fn) { var r = P(label, fn); q(r.replace(/\n$/, "")); }
var BlockPosC = T("net.minecraft.core.BlockPos");
var MBlocks = T("net.minecraft.world.level.block.Blocks");
var Caps = T("net.neoforged.neoforge.capabilities.Capabilities");
var Dir = T("net.minecraft.core.Direction");
if (typeof level === "undefined") { var level = null, sp = null, lp = null, lw = null, cableBlock = null, sink = null; }
var Y = 200;
function setupWorld() {
  level = server.overworld();
  level.setChunkForced(0, 0, true);
  for (var x = -2; x < 20; x++) for (var z = -2; z < 20; z++) {
    for (var y = 200; y < 215; y++) level.setBlock(BlockPosC.containing(x, y, z), MBlocks.AIR.defaultBlockState(), 2);
    level.setBlock(BlockPosC.containing(x, 199, z), MBlocks.STONE.defaultBlockState(), 2);
  }
  sp = realPlayer("QPlayer");
  sp.setGameMode(T("net.minecraft.world.level.GameType").CREATIVE);
  server.getConnection().getConnections().add(sp.connection.getConnection());
  sp.teleportTo(level, 8.5, 200, 14.5, 0, 0);
  lw = lworld(level); lp = legacy(sp);
  var it = T("net.minecraft.core.registries.BuiltInRegistries").BLOCK.keySet().iterator(), names = [];
  while (it.hasNext()) { var k = String(it.next()); if (k.indexOf("minefactory") >= 0 && (k.indexOf("cable") >= 0 || k.indexOf("rednet") >= 0 || k.indexOf("harvester") >= 0)) names.push(k); }
  return names.join(",");
}
function bs(n) { return T("net.minecraft.core.registries.BuiltInRegistries").BLOCK.get(T("net.minecraft.resources.ResourceLocation").parse(n)); }
function cap(x, d) { var c = level.getCapability(Caps.EnergyStorage.BLOCK, BlockPosC.containing(x, Y, 5), d); return c ? (c.getEnergyStored() + "/" + c.getMaxEnergyStored() + " r=" + c.canReceive() + " e=" + c.canExtract()) : "none"; }
function placeCables() {
  var b = bs("minefactoryreloaded:red_net_energy_cable");
  if (b == null) return "no cable block";
  for (var x = 4; x <= 8; x++) level.setBlock(BlockPosC.containing(x, Y, 5), b.defaultBlockState(), 3);
  var be = level.getBlockEntity(BlockPosC.containing(6, Y, 5));
  var te = lw.getTileEntity(6, Y, 5);
  return "state=" + level.getBlockState(BlockPosC.containing(6, Y, 5)) + " be=" + be + " legacyTe=" + (te ? te.getClass().getName() : null);
}
if (tick == 0) { L("setup", setupWorld); }
if (tick == 5) L("place", placeCables);
if (tick == 20) L("caps before", function () { return "x4 up:" + cap(4, Dir.UP) + " x6 up:" + cap(6, Dir.UP) + " x8 up:" + cap(8, Dir.UP) + " x6 west:" + cap(6, Dir.WEST); });
if (tick == 21) L("push into x4", function () {
  var c = level.getCapability(Caps.EnergyStorage.BLOCK, BlockPosC.containing(4, Y, 5), Dir.UP);
  return c ? "accepted " + c.receiveEnergy(10000, false) : "no cap";
});
if (tick == 40 || tick == 100 || tick == 200) L("t" + tick, function () { return "x4:" + cap(4, Dir.UP) + " x6:" + cap(6, Dir.UP) + " x8:" + cap(8, Dir.UP); });
if (tick == 201) L("pull from x8", function () {
  var c = level.getCapability(Caps.EnergyStorage.BLOCK, BlockPosC.containing(8, Y, 5), Dir.UP);
  return c ? "extracted " + c.extractEnergy(5000, false) : "no cap";
});
if (tick == 260) L("t260", function () { return "x4:" + cap(4, Dir.UP) + " x6:" + cap(6, Dir.UP) + " x8:" + cap(8, Dir.UP); });

// ---- Witchery (issue 107): a coven witch must take damage and die; ids of its attack path
if (typeof witch === "undefined") { var witch = null, mob = null, hero = null; }
function spawnLegacy(cls, x, y, z) {
  var C = T(cls); var e = new C(lw); e.setPosition(x, y, z); lw.spawnEntityInWorld(e); return e;
}
if (tick == 30) L("witch spawn", function () { witch = spawnLegacy("com.emoniph.witchery.entity.EntityCovenWitch", 12.5, 200, 8.5); return witch + " hp=" + witch.getHealth() + "/" + witch.getMaxHealth(); });
if (tick == 40) L("witch hit generic", function () { var DS = T("legacyconnector.v1_7_10.net.minecraft.util.DamageSource"); var before = witch.getHealth(); var r = witch.attackEntityFrom(DS.generic, 6.0); return "ret=" + r + " " + before + " -> " + witch.getHealth(); });
if (tick == 70) L("witch hit player", function () { var DS = T("legacyconnector.v1_7_10.net.minecraft.util.DamageSource"); var before = witch.getHealth(); var r = witch.attackEntityFrom(DS.causePlayerDamage(legacy(sp)), 6.0); return "ret=" + r + " " + before + " -> " + witch.getHealth() + " dead=" + witch.isDead; });
if (tick == 120) L("witch later", function () { return "hp=" + witch.getHealth() + " dead=" + witch.isDead + " alive(modern)=" + level.getEntity(witch.getEntityId()); });
if (tick == 121) L("witch kill 100", function () { var DS = T("legacyconnector.v1_7_10.net.minecraft.util.DamageSource"); witch.attackEntityFrom(DS.causePlayerDamage(legacy(sp)), 100.0); return "hp=" + witch.getHealth() + " dead=" + witch.isDead; });

// ---- Fisk (issue 151): wear a suit, grab a mob with telekinesis
function suitHero() {
  var Hero = T("com.fiskmods.heroes.common.hero.Hero");
  var names = ["fiskheroes:the_monitor", "the_monitor", "fiskheroes:obsidian", "obsidian"];
  for (var i = 0; i < names.length; i++) { var h = Hero.getHeroFromName(names[i]); if (h != null) return h; }
  return null;
}

if (tick == 150) L("fisk suit", function () {
  hero = suitHero(); if (hero == null) return "no hero";
  var LS = T("legacyconnector.v1_7_10.net.minecraft.item.ItemStack"), out = [];
  for (var slot = 0; slot < 4; slot++) { var it = hero.getItem(slot); if (it != null) { lp.setCurrentItemOrArmor(4 - slot, T("com.fiskmods.heroes.common.hero.ItemHeroArmor").create(it, hero, false)); out.push(slot + ":" + it); } }
  var Tr = T("com.fiskmods.heroes.common.hero.HeroTracker");
  mob = spawnLegacy("legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie", 8.5, 200, 17.5);
  return hero.getName() + " suit " + out.join(",") + " tracked=" + Tr.getHeroFromArmor(lp, 3) + " core=" + Tr.getHeroCore(lp) + " mods=" + hero.getModifiers();
});
if (tick == 160) L("fisk telekinesis on", function () {
  var Vars = T("com.fiskmods.heroes.common.data.var.Vars");
  Vars.TELEKINESIS.set(lp, T("java.lang.Boolean").valueOf(true));
  Vars.GRAB_ID.set(lp, T("java.lang.Integer").valueOf(mob.getEntityId()));
  return "tele=" + Vars.TELEKINESIS.get(lp) + " grab=" + Vars.GRAB_ID.get(lp) + " mobId=" + mob.getEntityId();
});
if (tick == 162 || tick == 200 || tick == 260) L("fisk mob t" + tick, function () {
  var Vars = T("com.fiskmods.heroes.common.data.var.Vars");
  var m = level.getEntity(mob.getEntityId());
  return "tele=" + Vars.TELEKINESIS.get(lp) + " grab=" + Vars.GRAB_ID.get(lp) + " mob=(" + m.getX().toFixed(2) + "," + m.getY().toFixed(2) + "," + m.getZ().toFixed(2) + ") dist=" + m.distanceTo(sp).toFixed(2) + " vel=" + m.getDeltaMovement();
});

if (tick == 22) L("sink place", function () { var h = bs("minefactoryreloaded:harvester"); level.setBlock(BlockPosC.containing(9, Y, 5), h.defaultBlockState(), 3); return "state=" + level.getBlockState(BlockPosC.containing(9, Y, 5)) + " cap=" + cap(9, Dir.WEST); });
if (tick == 120 || tick == 250) L("sink t" + tick, function () { return "sink west:" + cap(9, Dir.WEST) + " x8:" + cap(8, Dir.UP); });
if (tick == 290) q("DONE");
