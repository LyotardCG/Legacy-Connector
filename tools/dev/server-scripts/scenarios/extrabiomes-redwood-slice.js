// Letters per block (L log, l leaves, d soil, . air, ? other) of a 8x8 footprint around CX,CZ of a world that extrabiomes-redwood-worldgen generated
// (run without --fresh; edit CX/CZ from its "floating trunk column" lines). Rows are heights, one 8-wide group per z.
var BL = T("net.minecraft.core.registries.BuiltInRegistries").BLOCK;
var CX = 1223, CZ = -1022, Y1 = 100, Y2 = 58;
if (tick == 0) {
  var level = server.overworld();
  for (var dx = -5; dx <= 5; dx++) for (var dz = -5; dz <= 5; dz++) level.getChunk((CX + dx) >> 4, (CZ + dz) >> 4);
}
if (tick == 30) {
  var level = server.overworld(), out = "slab " + (CX - 3) + "," + (CZ - 3);
  for (var y = Y1; y >= Y2; y--) {
    var row = "";
    for (var dz = -3; dz <= 4; dz++) { for (var dx = -3; dx <= 4; dx++) {
      var k = BL.getKey(level.getBlockState(bp(CX + dx, y, CZ + dz)).getBlock()).getPath();
      row += k == "air" ? "." : /dirt|grass_block|stone|podzol/.test(k) ? "d" : k.indexOf("log") >= 0 ? "L" : /redwood$|leaves/.test(k) ? "l" : "?";
    } row += " "; }
    out += "\n y" + y + " " + row;
  }
  log.info("SERVERSCRIPT: " + out);
}
