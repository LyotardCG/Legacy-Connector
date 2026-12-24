// #403 / #567 Advanced Lightsabers 1.2.2: stealth with ONLY the stealth chain unlocked (the older probe unlocked every power, and the mod's player tick then
// replaces the selected power by its deepest unlocked child), and upgrade levels: the same power at level 1 against level 1+2+3 unlocked (drain, lightning).
// Mods in run-subtest/mods/1.7.10: AL-1.2.2.jar. Run: cat lib.js al-stealth-upgrade-403.js > run.js; -PserverTickScript=<abs run.js> -PserverTickScriptFrom=0 -PautostopTicks=900. Lines "ALS:".
function q(s) { log.info("ALS: " + s); }
function L(label, fn) { var r = P(label, fn); q(r.replace(/\n$/, "")); }
var BPc = T("net.minecraft.core.BlockPos"), MB = T("net.minecraft.world.level.block.Blocks");
if (typeof S === "undefined") { S = { level: null, sp: null, lp: null, zombie: null, phase: -1, t0: 0 }; }
var AD = T("com.fiskmods.lightsabers.common.data.ALData"), PM = T("com.fiskmods.lightsabers.common.force.PowerManager"), Power = T("com.fiskmods.lightsabers.common.force.Power");
function byName(n) { var all = Power.POWERS; for (var i = 0; i < all.size(); i++) if (all.get(i).name == n) return all.get(i); return null; }
function lockAll() { var all = Power.POWERS; for (var i = 0; i < all.size(); i++) { try { PM.getPowerData(S.lp, all.get(i)).setUnlocked(S.lp, false); } catch (e) {} } }
function unlockChain(p) { for (var c = p; c != null; c = c.parent) { try { PM.getPowerData(S.lp, c).setUnlocked(S.lp, true); } catch (e) { q("unlock fail " + c + " " + e); } } }
function statuses(e) {
  var SE = T("com.fiskmods.lightsabers.common.data.effect.StatusEffect"), l = SE.get(e), r = [];
  for (var i = 0; i < l.size(); i++) { var x = l.get(i); r.push(x.effect + "x" + x.amplifier + "/" + x.duration); }
  return "[" + r.join(",") + "]";
}
function zombie() {
  var z = T("net.minecraft.world.entity.EntityType").ZOMBIE.create(S.level);
  z.moveTo(11.5, 200, 10.5, 90, 0); z.setNoAi(true); S.level.addFreshEntity(z); return z;
}
// phases: [label, powers to unlock (chains), power to select]
var PH = [
  ["stealth only", ["stealth"], "stealth"],
  ["drain1 only", ["drain1"], "drain1"],
  ["drain1+2+3 unlocked, drain1 selected", ["drain3"], "drain1"],
  ["lightning1 only", ["lightning1"], "lightning1"],
  ["lightning1..3 unlocked, lightning1 selected", ["lightning3"], "lightning1"]
];
var LEN = 100;
if (tick == 0) {
  L("setup", function () {
    S.level = server.overworld(); S.level.setChunkForced(0, 0, true); S.level.setChunkForced(1, 0, true);
    for (var x = -2; x < 20; x++) for (var z = -2; z < 20; z++) {
      for (var y = 200; y < 215; y++) S.level.setBlock(BPc.containing(x, y, z), MB.AIR.defaultBlockState(), 2);
      S.level.setBlock(BPc.containing(x, 199, z), MB.STONE.defaultBlockState(), 2);
    }
    S.sp = realPlayer("ALPlayer");
    S.sp.setGameMode(T("net.minecraft.world.level.GameType").SURVIVAL);
    server.getConnection().getConnections().add(S.sp.connection.getConnection());
    S.sp.teleportTo(S.level, 8.5, 200, 10.5, -90, 0);
    S.lp = legacy(S.sp);
  });
}
if (tick >= 20) {
  var ph = Math.floor((tick - 20) / LEN), rl = (tick - 20) % LEN;
  if (ph < PH.length) L("p" + tick, function () {
    var cfg = PH[ph];
    if (rl == 0) {
      lockAll();
      PM.getPowerData(S.lp, Power.FORCE_SENSITIVITY).setUnlocked(S.lp, true);
      cfg[1].forEach(function (n) { var p = byName(n); if (p == null) q("no power " + n); else unlockChain(p); });
      AD.FORCE_XP.set(S.lp, 5000.0);
      if (S.zombie == null || !S.zombie.isAlive()) S.zombie = zombie();
      S.zombie.setHealth(S.zombie.getMaxHealth());
      S.sp.setHealth(8.0);
      var sel = byName(cfg[2]), list = new (T("java.util.ArrayList"))(); list.add(sel);
      AD.SELECTED_POWERS.set(S.lp, list); AD.SELECTED_POWER.set(S.lp, T("java.lang.Byte").valueOf(0));
      AD.USE_POWER_COOLDOWN.set(S.lp, T("java.lang.Integer").valueOf(0));
      AD.FORCE_POWER.set(S.lp, T("java.lang.Float").valueOf(375));
      AD.USING_POWER.set(S.lp, T("java.lang.Boolean").valueOf(true));
      q("PHASE " + cfg[0] + ": unlocked now " + (function () { var r = [], all = Power.POWERS; for (var i = 0; i < all.size(); i++) if (PM.hasPowerUnlocked(S.lp, all.get(i))) r.push(all.get(i).name); return r.join(","); })());
    } else if (rl == 10 || rl == 40 || rl == 80) {
      var sel2 = PM.getSelectedPower(S.lp);
      q("  +" + rl + " selected=" + sel2 + " force=" + AD.FORCE_POWER.get(S.lp) + " invisible=" + S.sp.isInvisible() + " status=" + statuses(S.lp) + " zombieHp=" + S.zombie.getHealth() + " hp=" + S.sp.getHealth());
    } else if (rl == 90) {
      AD.USING_POWER.set(S.lp, T("java.lang.Boolean").valueOf(false));
    }
  });
}
if (tick == 700) q("DONE");
