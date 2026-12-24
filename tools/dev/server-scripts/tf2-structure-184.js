// #184: TF2 structures (MannCoBuilding, ScatteredFeatureTF2Base as MapGenStructure pieces driven from the mod's world capability): generate
// an area, find chunks holding mod blocks, print per column the height profile around them.
// usage: LIBS=lib tools/dev/run-server-script.sh tools/dev/server-scripts/tf2-structure-184.js 2500 100 --fresh   (R = chunk radius, default 10)
var Vec3 = T("net.minecraft.world.phys.Vec3");
var BP = T("net.minecraft.core.BlockPos");
function cmd(c) { var level = server.overworld(); server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level).withPosition(new Vec3(0.5, 150, 0.5)), c); }
var RR = typeof R === "undefined" ? 10 : R;
if (typeof S === "undefined") {
  S = { n: 0 };
  cmd("forceload add " + (-RR * 16) + " " + (-RR * 16) + " " + (RR * 16) + " " + (RR * 16));
  "forceload " + RR;
} else {
  S.n++;
  var out = "";
  if (S.n == 1500) {
    var lvl = server.overworld(), found = {};
    for (var cx = -RR; cx <= RR; cx++) for (var cz = -RR; cz <= RR; cz++) {
      var ch = lvl.getChunkSource().getChunkNow(cx, cz);
      if (ch == null) continue;
      var secs = ch.getSections();
      for (var si = 0; si < secs.length; si++) {
        var has = secs[si].maybeHas(function (st) { return ("" + st.getBlock().builtInRegistryHolder().key().location()).indexOf("rafradek") == 0 && ("" + st.getBlock().builtInRegistryHolder().key().location()).indexOf("_ore") < 0; });
        if (has) { found[cx + "," + cz] = 1; break; }
      }
    }
    S.found = Object.keys(found);
    out += "chunks with mod blocks: " + S.found.join(" ");
    S.found.forEach(function (k) {
      var p = k.split(","), cx = +p[0], cz = +p[1];
      var minY = 999, maxY = -999, cnt = 0, ground = [];
      for (var x = 0; x < 16; x++) {
        var row = "";
        for (var z = 0; z < 16; z++) {
          var bx = cx * 16 + x, bz = cz * 16 + z;
          var top = lvl.getHeight(T("net.minecraft.world.level.levelgen.Heightmap$Types").WORLD_SURFACE, bx, bz);
          var lo = 999, hi = -999;
          for (var y = top; y > top - 40; y--) {
            var id = "" + lvl.getBlockState(new BP(bx, y, bz)).getBlock().builtInRegistryHolder().key().location();
            if (id.indexOf("rafradek") == 0 && id.indexOf("_ore") < 0) { cnt++; lo = Math.min(lo, y); hi = Math.max(hi, y); }
          }
          var cell = hi < 0 ? "." : (lo + "-" + hi); while (cell.length < 8) cell = " " + cell; row += cell;
        }
        ground.push(row);
      }
      out += "\n== chunk " + k + " mod blocks " + cnt + " (lowest-highest mod block y per column; x rows, z cols)\n" + ground.join("\n");
    });
  }
  out;
}
