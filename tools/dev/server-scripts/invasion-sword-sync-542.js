// #542 Invasion 1.7.10: after "/data merge entity <imzombie> {tier:1,flavour:1}" the server has the sword (the mod's getHeldItem reads defaultHeldItem, set by setTier), but a
// client that already tracks the entity kept none. A real player (lib.js realPlayer, EmbeddedChannel) stands next to the zombie; every packet sent to it after the merge is listed
// (entity data packets with their values, equipment packets). Lines INVSWORD.
var BI = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BP = Java.type("net.minecraft.core.BlockPos");
function out(s) { log.info("INVSWORD: " + s); }
function lv() { return server.overworld(); }
function drain(label) {
  var ch = invPlayer.connection.connection.channel(), m, n = 0, seen = {};
  while ((m = ch.readOutbound()) != null) {
    n++;
    var cn = "" + m.getClass().getSimpleName();
    if (cn.indexOf("Bundle") >= 0) { m.subPackets().forEach(function (p) { desc(p, label); }); } else desc(m, label);
  }
}
function desc(p, label) {
  var cn = "" + p.getClass().getSimpleName();
  if (cn == "ClientboundSetEntityDataPacket" && invZ != null && p.id() == invZ.getId() && label.indexOf("before") < 0) {
    var vals = []; p.packedItems().forEach(function (d) { vals.push(d.id() + "=" + d.value()); });
    out(label + " SetEntityData id=" + p.id() + " [" + vals.join(", ") + "]");
  } else if (cn == "ClientboundSetEquipmentPacket" && invZ != null && p.getEntity() == invZ.getId()) out(label + " SetEquipment " + p.getSlots());
}
if (typeof invPlayer === "undefined") { invPlayer = null; invZ = null; }
if (tick == 10) {
  var ids = []; BI.ENTITY_TYPE.keySet().forEach(function (k) { if (("" + k).indexOf("imzombie") >= 0) ids.push("" + k); });
  out("types " + ids.join(","));
  invPlayer = realPlayer("sworddoc");
  var y = lv().getHeight(Java.type("net.minecraft.world.level.levelgen.Heightmap$Types").MOTION_BLOCKING, 0, 0);
  invPlayer.teleportTo(lv(), 0.5, y + 1, 0.5, 0.0, 0.0);
  invY = y;
}
if (tick == 40) {
  var src = server.createCommandSourceStack().withSuppressedOutput();
  server.getCommands().performPrefixedCommand(src, "summon mod_invasion:imzombie 3.5 " + (invY + 1) + " 0.5 {PersistenceRequired:1b,NoAI:1b}");
  lv().getAllEntities().forEach(function (e) { if (("" + BI.ENTITY_TYPE.getKey(e.getType())).indexOf("imzombie") >= 0) invZ = e; });
  out("zombie " + (invZ == null ? "none" : invZ.getId() + " hand=" + invZ.getItemBySlot(Java.type("net.minecraft.world.entity.EquipmentSlot").MAINHAND)));
}
if (tick == 80 && invZ != null) { drain("before-ignored"); }
if (tick == 81 && invZ != null) {
  var src = server.createCommandSourceStack().withSuppressedOutput();
  server.getCommands().performPrefixedCommand(src, "data merge entity " + invZ.getUUID() + " {tier:1,flavour:1,PersistenceRequired:1b}");
  var LE = Java.type("org.kylepitcock.legacyconnector.v1_7_10.bridge.EntityBridge").wrap(invZ);
  out("merged; server legacy getHeldItem=" + LE.getHeldItem() + " modern mainhand=" + invZ.getItemBySlot(Java.type("net.minecraft.world.entity.EquipmentSlot").MAINHAND));
}
if (tick > 81 && tick <= 100 && invZ != null) drain("t+" + (tick - 81));
// attack damage attribute before the merge and after the mirrored sword had ticks to be noticed (a doubled modifier would show as +4)
var ATK = Java.type("net.minecraft.world.entity.ai.attributes.Attributes").ATTACK_DAMAGE;
function atk() { var a = invZ.getAttribute(ATK); return a == null ? "none" : a.getValue() + " base=" + a.getBaseValue() + " mods=" + a.getModifiers().size(); }
if (tick == 80 && invZ != null) out("attack damage before: " + atk());
if (tick == 95 && invZ != null) out("attack damage after: " + atk());
