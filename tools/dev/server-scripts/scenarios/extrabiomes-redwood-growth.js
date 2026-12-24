// Extrabiomes XL redwood sapling (2x2) grown on a dirt pad from each of its four saplings: prints the trunk footprint relative to the
// 2x2 sapling corner over the next ticks (issue #674). Run (jar in run-subtest/mods/1.7.10):
//   LIBS=lib tools/dev/run-server-script.sh extrabiomes-redwood-growth 300 60 --fresh
var st = (typeof st === "undefined") ? { phase: 0 } : st;
var Y0 = 100;
var BL = T("net.minecraft.core.registries.BuiltInRegistries").BLOCK;
function blk(n) { return BL.get(T("net.minecraft.resources.ResourceLocation").parse(n)); }
function cx(i) { return 40 + i * 20; }
var CZ = 40;
function scan(level, label) {
  var out = label;
  for (var i = 0; i < 4; i++) {
    out += "\n patch " + i + " (corner " + cx(i) + "," + CZ + ")";
    for (var y = Y0 - 2; y < Y0 + 8; y += (y < Y0 + 1 ? 1 : 3)) {
      var row = "";
      for (var dz = -2; dz <= 3; dz++) {
        for (var dx = -2; dx <= 3; dx++) {
          var s = level.getBlockState(bp(cx(i) + dx, y, CZ + dz));
          var k = BL.getKey(s.getBlock()).getPath();
          row += k == "air" ? "." : k == "dirt" ? "d" : k == "grass_block" ? "g" : k.indexOf("log") >= 0 ? "L" : k.indexOf("sapling") >= 0 ? "S" : k.indexOf("leaves") >= 0 ? "l" : "?";
        }
        row += " ";
      }
      out += "\n  y" + y + ": " + row;
    }
  }
  log.info("SERVERSCRIPT: " + out);
}
function step(n) {
  var level = server.overworld();
  var AIR = T("net.minecraft.world.level.block.Blocks").AIR.defaultBlockState(), DIRT = T("net.minecraft.world.level.block.Blocks").DIRT.defaultBlockState();
  if (st.phase == 0) {
    for (var i = 0; i < 4; i++) for (var dx = -8; dx <= 9; dx++) for (var dz = -8; dz <= 9; dz++) {
      level.getChunk((cx(i) + dx) >> 4, (CZ + dz) >> 4);
      for (var y = Y0 - 3; y < Y0 + 50; y++) level.setBlock(bp(cx(i) + dx, y, CZ + dz), AIR, 2);
      level.setBlock(bp(cx(i) + dx, Y0 - 1, CZ + dz), DIRT, 2);
    }
    st.phase = 1; st.t = n;
    return;
  }
  if (st.phase == 1) {
    var S = blk("extrabiomesxl:redwood_sapling").defaultBlockState();
    var lw = lworld(level);
    for (var i = 0; i < 4; i++)
      for (var dx = 0; dx <= 1; dx++) for (var dz = 0; dz <= 1; dz++) level.setBlock(bp(cx(i) + dx, Y0, CZ + dz), S, 2);
    scan(level, "after place");
    // the default configuration (new redwood) grown the way the game does it: mark, then grow, from each of the four saplings, on grass
    var GS = T("extrabiomes.lib.GeneralSettings");
    log.info("SERVER" + "SCRIPT: useLegacyRedwoods=" + GS.useLegacyRedwoods);
    for (var i = 0; i < 4; i++) {
      var gx = cx(i) + (i & 1), gz = CZ + (i >> 1), rnd = new (T("java.util.Random"))(1000 + i);
      for (var dx = -1; dx <= 2; dx++) for (var dz = -1; dz <= 2; dz++) level.setBlock(bp(cx(i) + dx, Y0 - 1, CZ + dz), T("net.minecraft.world.level.block.Blocks").GRASS_BLOCK.defaultBlockState(), 2);
      var lb = lw.getBlock(gx, Y0, gz);
      for (var r = 0; r < 6; r++) {
        var cur = level.getBlockState(bp(gx, Y0, gz));
        if (BL.getKey(cur.getBlock()).getPath().indexOf("sapling") < 0) break;
        log.info("SERVER" + "SCRIPT: " + P("patch " + i + " markOrGrowMarked " + r, function () { lb.markOrGrowMarked(lw, gx, Y0, gz, rnd); }));
      }
    }
    st.phase = 2; st.t = n;
    scan(level, "after grow");
    [0, 1, 2, 3].forEach(function (i) {
      var prev = "", run = 0, line = "column of patch " + i + ":";
      for (var y = Y0 - 1; y < Y0 + 70; y++) {
        var k = BL.getKey(level.getBlockState(bp(cx(i), y, CZ)).getBlock()).getPath();
        if (k != prev) { if (prev) line += " " + prev + "x" + run + "@" + (y - run); prev = k; run = 0; }
        run++;
      }
      log.info("SERVERSCRIPT: " + line + " " + prev + "x" + run);
    });
    return;
  }
  var dt = n - st.t;
  if (st.phase == 2 && (dt == 5 || dt == 100)) scan(level, "t=" + dt);
}
step(tick);
