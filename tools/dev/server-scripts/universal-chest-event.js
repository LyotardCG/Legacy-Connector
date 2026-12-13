// Caveworld universal chest (#485): a legacy block event (addBlockEvent id 1) must reach the tile's receiveClientEvent and answer true (the server only sends the
// event to clients when it does), the tile entity must exist, and its fields must tick. Logs SERVERSCRIPT CHEST lines.
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var RL = Java.type("net.minecraft.resources.ResourceLocation");
var BP = Java.type("net.minecraft.core.BlockPos");
function out(s) { log.info("SERVERSCRIPT: " + s); }
var pos = new BP(0, 80, 0);
if (tick == 5) {
  try {
    var level = server.overworld();
    var block = R.BLOCK.get(RL.parse("caveworld:universal_chest"));
    level.setBlock(pos, block.defaultBlockState(), 3);
    var be = level.getBlockEntity(pos);
    out("CHEST block entity " + be);
    var st = level.getBlockState(pos);
    out("CHEST triggerEvent(1,2) -> " + st.triggerEvent(level, pos, 1, 2));
    var legacy = be.legacy();
    out("CHEST legacy tile " + legacy);
  } catch (e) { out("CHEST-SCRIPT-ERROR " + e); }
}
if (tick == 30) {
  try {
    var be2 = server.overworld().getBlockEntity(pos);
    var t = be2.legacy();
    out("CHEST after 25 ticks: numUsingPlayers=" + (t ? t.numUsingPlayers : "?") + " lidAngle=" + (t ? t.lidAngle : "?"));
  } catch (e) { out("CHEST-SCRIPT-ERROR " + e); }
}
