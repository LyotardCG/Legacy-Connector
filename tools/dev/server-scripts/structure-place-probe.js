// Dev probe (LIBS="lib" tools/dev/run-server-script.sh structure-place-probe): places STRUCT (default alienevo:galvan_priory) at 0,70,0 with /place structure
// in a superflat-ish spot and logs the block census of the placed region (#662).
if (typeof G === "undefined") G = {};
var SP = (typeof G.sp === "undefined") ? (G.sp = {}) : G.sp;
function cmd(c) { try { var src = server.createCommandSourceStack().withCallback(function (ok, r) { log.info("SERVERSCRIPT cmd " + c + " -> " + ok + " " + r); }); return server.getCommands().performPrefixedCommand(src, c); } catch (e) { log.info("SERVERSCRIPT cmd failed " + c + " " + e); } }
var STRUCT = "alienevo:galvan_priory";
if (tick == 5) { cmd("forceload add -48 -48 48 48"); }
if (tick == 40) { cmd("place structure " + STRUCT + " 0 -60 0"); }
if (tick == 80) {
  var lv = server.overworld(), counts = {}, BP = Java.type("net.minecraft.core.BlockPos");
  var reg = Java.type("net.minecraft.core.registries.BuiltInRegistries").BLOCK;
  for (var x = -40; x <= 40; x++) for (var z = -40; z <= 40; z++) for (var y = -64; y <= 60; y++) {
    var st = lv.getBlockState(new BP(x, y, z)); var id = "" + reg.getKey(st.getBlock());
    if (id == "minecraft:air") continue;
    counts[id] = (counts[id] || 0) + 1;
  }
  log.info("SERVERSCRIPT census " + JSON.stringify(counts));
}
if (tick == 90) {
  var lv2 = server.overworld(), AABB = Java.type("net.minecraft.world.phys.AABB");
  var es = lv2.getEntities(null, new AABB(-60, -64, -60, 60, 60, 60));
  for (var i = 0; i < es.size(); i++) { var e = es.get(i); log.info("SERVERSCRIPT entity " + e.getType().builtInRegistryHolder().key().location() + " " + e.blockPosition() + " " + e.saveWithoutId(new (Java.type("net.minecraft.nbt.CompoundTag"))()).toString().substring(0, 400)); }
  var BP2 = Java.type("net.minecraft.core.BlockPos"), n = 0;
  for (var x = -40; x <= 40; x++) for (var z = -40; z <= 40; z++) for (var y = -64; y <= 60; y++) {
    var be = lv2.getBlockEntity(new BP2(x, y, z));
    if (be != null && ("" + be.getType().builtInRegistryHolder().key().location()) == "minecraft:chest") log.info("SERVERSCRIPT chest " + x + "," + y + "," + z + " " + be.saveWithoutMetadata(lv2.registryAccess()).toString().substring(0, 200));
  }
}
