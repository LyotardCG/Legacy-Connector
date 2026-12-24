// Issues 655 (Gadomancy in the Thaumonomicon), 654 (Thaumic Tinkerer Levitational Locomotive), 567 (Advanced Lightsabers force powers / double saber NBT).
// Mods in run-subtest/mods/1.7.10: Thaumcraft 4.2.3.5, Baubles, ThaumicTinkerer 164, gadomancy 1.0.7.3, AdvancedLightsabers 1.2.2.
// Run: cat tools/dev/server-scripts/lib.js tools/dev/server-scripts/queue-655-654-567.js > run-subtest/probe-run.js
//      ./gradlew runServerSubTest -PserverTickScript=<abs path of probe-run.js> -PserverTickScriptFrom=0 -PautostopTicks=2300
// Output lines start with Q:
function q(s) { log.info("Q: " + s); }
function L(label, fn) { var r = P(label, fn); q(r.replace(/\n$/, "")); }
var LNBT = T("legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound");
var LStack = T("legacyconnector.v1_7_10.net.minecraft.item.ItemStack");
var BlockPosC = T("net.minecraft.core.BlockPos");
var MBlocks = T("net.minecraft.world.level.block.Blocks");
if (typeof level === "undefined") { var level = null, sp = null, lp = null, lw = null; var powers = [], powerIdx = 0, mob = null, zombie = null; }

function setupWorld() {
  level = server.overworld();
  level.setChunkForced(0, 0, true);
  level.setChunkForced(1, 0, true);
  for (var x = -2; x < 20; x++) for (var z = -2; z < 20; z++) {
    for (var y = 200; y < 215; y++) level.setBlock(BlockPosC.containing(x, y, z), MBlocks.AIR.defaultBlockState(), 2);
    level.setBlock(BlockPosC.containing(x, 199, z), MBlocks.STONE.defaultBlockState(), 2);
  }
  sp = realPlayer("QPlayer");
  sp.setGameMode(T("net.minecraft.world.level.GameType").SURVIVAL);
  server.getConnection().getConnections().add(sp.connection.getConnection()); // the player only ticks when its connection ticks
  sp.teleportTo(level, 8.5, 200, 10.5, -90, 0);
  lw = lworld(level);
  lp = legacy(sp);
}

function lightsaberItems() {
  L("double saber nbt", function () {
    var AI = T("com.fiskmods.lightsabers.common.item.ModItems");
    var LItem = T("legacyconnector.v1_7_10.net.minecraft.item.Item");
    var dbl = AI.doubleLightsaber;
    var single = AI.lightsaber;
    var s = "items dbl=" + dbl + " single=" + single;
    var list = T("java.util.ArrayList"); var l = new list();
    dbl.getSubItems(dbl, null, l);
    s += " subitems=" + l.size();
    var st = l.get(0);
    s += "\n  created: " + st.getTagCompound();
    var data = T("com.fiskmods.lightsabers.common.item.ItemDoubleLightsaber").get(st);
    s += "\n  data: " + data[0].getHilt()[0] + "/" + data[0].getColor() + " | " + data[1].getHilt()[0] + "/" + data[1].getColor();
    var modern = LStack.mcc$toModern(st);
    var back = LStack.mcc$wrap(modern);
    s += "\n  modern: " + modern + " comps=" + modern.getComponents();
    s += "\n  back: " + back.getTagCompound();
    var data2 = T("com.fiskmods.lightsabers.common.item.ItemDoubleLightsaber").get(back);
    s += "\n  data2: " + data2[0].getHilt()[0] + "/" + data2[0].getColor() + " | " + data2[1].getHilt()[0] + "/" + data2[1].getColor();
    // into an inventory slot and out again
    sp.getInventory().setItem(0, modern.copy());
    var inInv = LStack.mcc$wrap(sp.getInventory().getItem(0));
    var data3 = T("com.fiskmods.lightsabers.common.item.ItemDoubleLightsaber").get(inInv);
    s += "\n  inventory: " + inInv.getTagCompound() + " -> " + data3[0].getHilt()[0] + "/" + data3[0].getColor();
    // crafting of two lightsabers
    var sl = new list(); single.getSubItems(single, null, sl);
    var a = sl.get(3 % sl.size()), b = sl.get(5 % sl.size());
    var made = T("com.fiskmods.lightsabers.common.item.ItemDoubleLightsaber").create(a, b);
    var d4 = T("com.fiskmods.lightsabers.common.item.ItemDoubleLightsaber").get(made);
    s += "\n  create(" + T("com.fiskmods.lightsabers.common.lightsaber.LightsaberData").get(a).getHilt() + "," + T("com.fiskmods.lightsabers.common.lightsaber.LightsaberData").get(b).getHilt() + ") -> " + d4[0].getHilt()[0] + "/" + d4[0].getColor() + " + " + d4[1].getHilt()[0] + "/" + d4[1].getColor();
    return s;
  });
}

function powersSetup() {
  var AD = T("com.fiskmods.lightsabers.common.data.ALData");
  var PM = T("com.fiskmods.lightsabers.common.force.PowerManager");
  var Power = T("com.fiskmods.lightsabers.common.force.Power");
  L("powers setup", function () {
    var all = Power.POWERS; var s = all.size() + " powers; ";
    for (var i = 0; i < all.size(); i++) {
      var p = all.get(i);
      try { PM.getPowerData(lp, p).setUnlocked(lp, true); } catch (e) { s += "unlock fail " + p + " " + e + "; "; }
    }
    AD.FORCE_XP.set(lp, 5000.0);
    s += "max=" + T("com.fiskmods.lightsabers.helper.ALHelper").getForcePowerMax(lp);
    return s;
  });
  powers = [];
  var all = Power.POWERS;
  for (var i = 0; i < all.size(); i++) { var p = all.get(i); if (p.powerEffect != null && p.powerStats.useCost > 0) powers.push(p); }
  q("usable powers: " + powers.length + " " + powers.map(function (p) { return p + ":" + p.powerStats.useCost + ":" + p.powerStats.powerType; }).join(" "));
}

function spawnZombie() {
  var EntityType = T("net.minecraft.world.entity.EntityType");
  var z = EntityType.ZOMBIE.create(level);
  z.moveTo(11.5, 200, 10.5, 90, 0);
  z.setNoAi(true);
  level.addFreshEntity(z);
  return z;
}

var PHASE = 120;
var TEST = ["heal1", "drain1", "drain3", "lightning1", "lightning3", "throw1", "sight1", "stealth"];
function powerByName(n) { for (var i = 0; i < powers.length; i++) if (powers[i].name == n || String(powers[i]).indexOf("\"" + n + "\"") > 0) return powers[i]; return null; }
function statuses(e) {
  var SE = T("com.fiskmods.lightsabers.common.data.effect.StatusEffect");
  var l = SE.get(e), r = [];
  for (var i = 0; i < l.size(); i++) { var x = l.get(i); r.push(x.effect + "x" + x.amplifier + "/" + x.duration); }
  return "[" + r.join(",") + "]";
}
function powerPhase(rel, idx) {
  var AD = T("com.fiskmods.lightsabers.common.data.ALData");
  var Side = T("legacyconnector.v1_7_10.cpw.mods.fml.relauncher.Side");
  var KP = T("com.fiskmods.lightsabers.common.interaction.key.KeyPressForceUse");
  var p = powerByName(TEST[idx]);
  if (p == null) { if (rel == 0) q("no power " + TEST[idx]); return; }
  var hold = String(p.powerStats.powerType) == "PER_SECOND";
  if (rel == 0) {
    if (zombie == null || !zombie.isAlive()) zombie = spawnZombie();
    zombie.setHealth(zombie.getMaxHealth());
    sp.setHealth(8.0);
    sp.teleportTo(level, 8.5, 200, 10.5, -90, 0);
    var list = new (T("java.util.ArrayList"))(); list.add(p);
    AD.SELECTED_POWERS.set(lp, list); AD.SELECTED_POWER.set(lp, T("java.lang.Byte").valueOf(0));
    AD.USE_POWER_COOLDOWN.set(lp, T("java.lang.Integer").valueOf(0));
    AD.FORCE_POWER.set(lp, T("java.lang.Float").valueOf(375));
    var ok = hold ? "hold" : new KP().execute(lp, Side.SERVER);
    if (hold) AD.USING_POWER.set(lp, T("java.lang.Boolean").valueOf(true));
    q("PHASE " + p + " cost=" + p.powerStats.useCost + " " + p.powerStats.powerType + " start: " + ok + " force=" + AD.FORCE_POWER.get(lp));
  } else if (rel == 10 || rel == 30 || rel == 60) {
    q("  +" + rel + " " + p + " force=" + AD.FORCE_POWER.get(lp) + " using=" + AD.USING_POWER.get(lp) + " hp=" + sp.getHealth() + " zombieHp=" + zombie.getHealth() + " zombieVel=" + zombie.getDeltaMovement() + " absorb=" + sp.getAbsorptionAmount() + " effects=" + sp.getActiveEffects().size() + " zombieEffects=" + zombie.getActiveEffects().size() + " playerStatus=" + statuses(lp) + " zombieStatus=" + statuses(legacy(zombie)) + " lightningTarget=" + T("com.fiskmods.lightsabers.helper.ALHelper").getForceLightningTarget(lp) + " max=" + T("com.fiskmods.lightsabers.helper.ALHelper").getForcePowerMax(lp) + " nearby=" + level.getEntities(null, sp.getBoundingBox().inflate(12)).size() + " eyeY=" + sp.getEyeY() + " feetY=" + sp.getY() + " lpPosY=" + lp.posY + " eye=" + lp.getEyeHeight());
  } else if (rel == 70 && hold) {
    AD.USING_POWER.set(lp, T("java.lang.Boolean").valueOf(false));
    q("  +70 released hold");
  } else if (rel == 90 && hold) {
    q("  +90 after release " + p + " force=" + AD.FORCE_POWER.get(lp) + " using=" + AD.USING_POWER.get(lp) + " hp=" + sp.getHealth() + " playerStatus=" + statuses(lp));
  }
}

if (tick == 0) { L("setup", setupWorld); }
if (tick == 6) lightsaberItems();
if (tick == 9) powersSetup();
if (tick >= 40) { var ph = Math.floor((tick - 40) / PHASE), rl = (tick - 40) % PHASE; if (ph < TEST.length) { var rr = P("p" + tick, function () { return powerPhase(rl, ph); }); if (rr.indexOf("EXC") >= 0) q(rr); } }
if (tick == 1100) { q("DONE"); }
