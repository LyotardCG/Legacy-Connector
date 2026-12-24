// #184: generate the area of a TF2 MannCoBuilding start (found by tf2-structure-find-184.js: box 32,774 .. 45,784 for the default test seed with
// a fresh world) and print per column the top y and a letter for the top block, and the span of the structure's own blocks.
// usage: LIBS=lib tools/dev/run-server-script.sh tools/dev/server-scripts/tf2-structure-scan-184.js 700 100 --fresh   (X0 Z0 X1 Z1 globals override)
var Vec3 = T("net.minecraft.world.phys.Vec3");
var BP = T("net.minecraft.core.BlockPos");
var HM = T("net.minecraft.world.level.levelgen.Heightmap$Types");
function cmd(c) { var level = server.overworld(); server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level).withPosition(new Vec3(0.5, 150, 0.5)), c); }
var x0 = typeof X0 === "undefined" ? 32 : X0, z0 = typeof Z0 === "undefined" ? 774 : Z0, x1 = typeof X1 === "undefined" ? 45 : X1, z1 = typeof Z1 === "undefined" ? 784 : Z1;
if (typeof S === "undefined") {
  S = { n: 0 };
  cmd("forceload add " + (x0 - 40) + " " + (z0 - 40) + " " + (x1 + 40) + " " + (z1 + 40));
  "forceload";
} else {
  S.n++;
  var out = "";
  if (S.n == 400) {
    var lvl = server.overworld();
    var rows = [], rows2 = [];
    for (var x = x0 - 6; x <= x1 + 6; x++) {
      var r = "", r2 = "";
      for (var z = z0 - 6; z <= z1 + 6; z++) {
        var top = lvl.getHeight(HM.WORLD_SURFACE, x, z) - 1;
        var id = "" + lvl.getBlockState(new BP(x, top, z)).getBlock().builtInRegistryHolder().key().location().getPath();
        var c = id.charAt(0);
        if (id.indexOf("grass") == 0) c = "g"; else if (id.indexOf("stone") == 0 || id.indexOf("andesite") >= 0) c = "S"; else if (id.indexOf("plank") >= 0 || id.indexOf("stairs") >= 0 || id.indexOf("slab") >= 0) c = "P"; else if (id.indexOf("glass") >= 0) c = "G"; else if (id.indexOf("air") >= 0) c = "-";
        var s2 = "" + top; while (s2.length < 4) s2 = " " + s2;
        r += s2 + c;
      }
      rows.push(r);
    }
    out += "top y + top block letter, x rows " + (x0 - 6) + ".." + (x1 + 6) + ", z cols " + (z0 - 6) + ".." + (z1 + 6) + "\n" + rows.join("\n");
    // vertical profile through the middle of the box
    var mx = Math.floor((x0 + x1) / 2), mz = Math.floor((z0 + z1) / 2);
    for (var y = 100; y >= 55; y--) {
      var line = "y" + y + ": ";
      for (var z = z0 - 3; z <= z1 + 3; z++) { var id2 = "" + lvl.getBlockState(new BP(mx, y, z)).getBlock().builtInRegistryHolder().key().location().getPath(); line += (id2 == "air" ? "." : id2.charAt(0)); }
      out += "\n" + line;
    }
  }
  out;
}
