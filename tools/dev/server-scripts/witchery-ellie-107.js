// #107 Witchery (1.7.10): the four Ellie defects. Ellie = EntityFollower with follower type 0 (fire immune through the isImmuneToFire field); the goblet adds a lightning
// bolt (addWeatherEffect) and then the follower. Lines "ELLIE:". Mods in run-subtest/mods/1.7.10: witchery.
// 1 lightning on spawn: health of Ellie after the bolt (1.7.10: 20.0, she is fire immune and onStruckByLightning only deals fire damage).
// 2 lava: displacement per 20 ticks in a lava pool against stone ground.
// 3 piglin: target of a zombified piglin standing next to Ellie.
// 4 Lilith resize: width/height/bounding box and the WITCInitial* tag after the Resizing IV effect.
// Run: cat lib.js witchery-ellie-107.js > run.js; -PserverTickScript=<abs run.js> -PserverTickScriptFrom=0 -PautostopTicks=520.
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BPc = Java.type("net.minecraft.core.BlockPos");
var BL = Java.type("net.minecraft.world.level.block.Blocks");
function el(s) { log.info("ELLIE: " + s); }
function etype(frag) {
  var t = null;
  R.ENTITY_TYPE.entrySet().forEach(function (e) { var id = "" + e.getKey().location(); if (id.indexOf(frag) >= 0 && t == null) t = e.getValue(); });
  return t;
}
function rem(e) { return e ? "removed=" + e.getRemovalReason() + " alive=" + e.isAlive() : "null"; }
function f(v) { return Number(v).toFixed(2); }
if (typeof st === 'undefined') st = {};
var lvl = server.overworld();
if (tick == 10) {
  for (var cx = -3; cx <= 3; cx++) for (var cz = -3; cz <= 3; cz++) { lvl.getChunk(cx, cz); lvl.setChunkForced(cx, cz, true); }
  for (var x = -40; x <= 40; x++) for (var z = -20; z <= 20; z++) {
    lvl.setBlock(new BPc(x, 199, z), BL.STONE.defaultBlockState(), 2);
    lvl.setBlock(new BPc(x, 200, z), BL.STONE.defaultBlockState(), 2);
    for (var y = 201; y <= 206; y++) lvl.setBlock(new BPc(x, y, z), BL.AIR.defaultBlockState(), 2);
  }
  // lava pool 7x7 at x 20..26, z -3..3 (surface at y 200, depth 2)
  for (var x = 20; x <= 26; x++) for (var z = -3; z <= 3; z++) { lvl.setBlock(new BPc(x, 200, z), BL.LAVA.defaultBlockState(), 2); lvl.setBlock(new BPc(x, 199, z), BL.LAVA.defaultBlockState(), 2); lvl.setBlock(new BPc(x, 198, z), BL.STONE.defaultBlockState(), 2); }
  el("arena built, follower type " + etype("follower") + " lilith type " + etype("lilith"));
}
// 1: goblet order: bolt first, then the follower
if (tick == 20) {
  P("lightning", function () {
    var lw = lworld(lvl);
    var Bolt = T("legacyconnector.v1_7_10.net.minecraft.entity.effect.EntityLightningBolt");
    lw.addWeatherEffect(new Bolt(lw, 0.5, 201, 0.5));
    var e = etype("follower").create(lvl);
    e.setPos(0.5, 201.05, 0.5);
    legacy(e).setFollowerType(0);
    lvl.addFreshEntity(e);
    st.e1 = e;
    el("spawned immune=" + e.fireImmune() + " health=" + e.getHealth() + " host=" + e.getClass().getName());
  });
}
if (tick >= 21 && tick <= 60 && tick % 4 == 0 && st.e1) {
  var e = st.e1; el("e1 " + rem(e));
  el("tick " + tick + " health=" + (e ? e.getHealth() : "gone") + (e ? " onFire=" + e.isOnFire() + " fireTicks=" + e.getRemainingFireTicks() : ""));
}
// 2: movement. Ellie on stone walking 12 blocks, Ellie in the lava pool walking to its far side
if (tick == 100) {
  P("move", function () {
    var a = etype("follower").create(lvl); a.setPos(-30.5, 201.05, -10.5); legacy(a).setFollowerType(0); lvl.addFreshEntity(a); st.ga = a;
    var b = etype("follower").create(lvl); b.setPos(18.5, 201.05, 0.5); legacy(b).setFollowerType(0); lvl.addFreshEntity(b); st.gb = b;
    st.t0 = tick;
  });
}
if (tick >= 106 && tick <= 130 && tick % 6 == 0 && st.ga && !st.moved) {
  el("onGround a=" + st.ga.onGround() + " b=" + st.gb.onGround());
  var m1 = st.ga.getNavigation().moveTo(-18.5, 201.0, -10.5, 1.0), m2 = st.gb.getNavigation().moveTo(28.5, 201.0, 0.5, 1.0);
  el("moveTo ground=" + m1 + " lava=" + m2 + " lavaPath=" + st.gb.getNavigation().getPath());
  if (m1 && m2) st.moved = true;
}
if (tick > 100 && tick <= 400 && tick % 20 == 0 && st.ga) {
  var a = st.ga, b = st.gb; el("g " + rem(a) + " | " + rem(b));
  el("tick " + tick + " ground x=" + (a ? f(a.getX()) : "gone") + " | lava x=" + (b ? f(b.getX()) + " y=" + f(b.getY()) + " inLava=" + b.isInLava() + " hp=" + b.getHealth() + " vel=" + f(b.getDeltaMovement().x) : "gone"));
}
// 3: piglin
if (tick == 150) {
  P("piglin", function () {
    var c = etype("follower").create(lvl); c.setPos(-30.5, 201.05, 10.5); legacy(c).setFollowerType(0); lvl.addFreshEntity(c); st.pe = c;
    var p = R.ENTITY_TYPE.get(Java.type("net.minecraft.resources.ResourceLocation").parse("minecraft:zombified_piglin")).create(lvl);
    p.setPos(-28.5, 201.05, 10.5); lvl.addFreshEntity(p); st.pp = p;
    el("piglin spawned, target=" + p.getTarget());
  });
}
if (tick > 150 && tick <= 400 && tick % 25 == 0 && st.pp) {
  var p = st.pp, c = st.pe; el("pg " + rem(p) + " | " + rem(c));
  el("tick " + tick + " piglin target=" + (p ? p.getTarget() : "gone") + " angry=" + (p ? p.getRemainingPersistentAngerTime() : "") + " ellie hp=" + (c ? c.getHealth() : "gone") + " lastHurtBy=" + (c ? c.getLastHurtByMob() : ""));
}
// 4: Lilith resize
if (tick == 200) {
  P("lilith", function () {
    var l = etype("lilith").create(lvl); l.setPos(-30.5, 201.05, -4.5); lvl.addFreshEntity(l); st.li = l;
    var lg = legacy(l);
    el("lilith spawned w=" + lg.width + " h=" + lg.height + " bbox=" + f(l.getBbWidth()) + "x" + f(l.getBbHeight()) + " tag=" + lg.getEntityData());
  });
}
if (tick > 200 && tick <= 360 && tick % 20 == 0 && st.li) {
  var l = st.li; el("li " + rem(l));
  if (l) {
    var lg = legacy(l);
    el("tick " + tick + " lilith bbox=" + f(l.getBbWidth()) + "x" + f(l.getBbHeight()) + " legacy w=" + f(lg.width) + " h=" + f(lg.height) + " effects=" + l.getActiveEffects().size() + " tag=" + lg.getEntityData());
  } else el("tick " + tick + " lilith gone");
}
