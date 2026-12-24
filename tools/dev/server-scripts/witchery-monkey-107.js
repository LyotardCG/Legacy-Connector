// #107 Witchery 0.24.1: the Mutating Sprig's winged-monkey structure is checked by ItemMutator.isMutatableToMonkey: web at the target, a cocoa pod of growth 2 on each of
// its four sides, water below it, and Grassper blocks holding a charged attuned stone at the corners. This builds the arrangement from modern blocks and prints what the legacy
// world answers for each part (identity against the shim's Blocks constants, cocoa growth through BlockCocoa.func_149987_c) and the result of the private check itself
// (the grassper corners are not built, so the check can only reach false; the parts are what matters). Lines "WM:". Mods in run-subtest/mods/1.7.10: witchery.
// Run: cat lib.js witchery-monkey-107.js > run.js; -PserverTickScript=<abs run.js> -PserverTickScriptFrom=0 -PautostopTicks=200.
function wm(s) { log.info("WM: " + s); }
if (tick == 30 || tick == 30) {
  wm(P("monkey structure", function () {
    var level = server.overworld(), BPc = T("net.minecraft.core.BlockPos"), B = T("net.minecraft.world.level.block.Blocks");
    level.setChunkForced(2, 2, true);
    for (var x = 40; x < 52; x++) for (var z = 40; z < 52; z++) { level.setBlock(BPc.containing(x, 199, z), B.STONE.defaultBlockState(), 2); for (var y = 200; y < 206; y++) level.setBlock(BPc.containing(x, y, z), B.AIR.defaultBlockState(), 2); }
    var cx = 45, cy = 201, cz = 45;
    level.setBlock(BPc.containing(cx, cy, cz), B.COBWEB.defaultBlockState(), 2);
    level.setBlock(BPc.containing(cx, cy - 1, cz), B.WATER.defaultBlockState(), 2);
    var cocoa = B.COCOA.defaultBlockState().setValue(T("net.minecraft.world.level.block.CocoaBlock").AGE, 2);
    [[1, 0], [-1, 0], [0, 1], [0, -1]].forEach(function (d) { level.setBlock(BPc.containing(cx + d[0], cy, cz + d[1]), cocoa, 2); });
    var lw = lworld(level);
    var LB = T("legacyconnector.v1_7_10.net.minecraft.init.Blocks").class;
    function fld(n) { return LB.getField(n).get(null); }
    var s = "";
    var web = lw.getBlock(cx, cy, cz);
    s += "web: " + web + " same as Blocks.web=" + (web === fld("web")) + "\n";
    var w = lw.getBlock(cx, cy - 1, cz);
    s += "water below: " + w + " same as Blocks.flowing_water=" + (w === fld("flowing_water")) + " same as Blocks.water=" + (w === fld("water")) + "\n";
    var CC = T("legacyconnector.v1_7_10.net.minecraft.block.BlockCocoa");
    [[1, 0], [-1, 0], [0, 1], [0, -1]].forEach(function (d) {
      var b = lw.getBlock(cx + d[0], cy, cz + d[1]), m = lw.getBlockMetadata(cx + d[0], cy, cz + d[1]);
      s += "cocoa " + d + ": " + b + " same as Blocks.cocoa=" + (b === fld("cocoa")) + " meta=" + m + " growth=" + CC.func_149987_c(m) + "\n";
    });
    var Mut = java.lang.Class.forName("com.emoniph.witchery.item.ItemMutator", true, java.lang.Thread.currentThread().getContextClassLoader());
    var inst = Mut.newInstance();
    var m = Mut.getDeclaredMethod("isMutatableToMonkey", T("legacyconnector.v1_7_10.net.minecraft.world.World").class, java.lang.Integer.TYPE, java.lang.Integer.TYPE, java.lang.Integer.TYPE);
    m.setAccessible(true);
    s += "isMutatableToMonkey (no grasper corners) = " + m.invoke(inst, lw, cx, cy, cz) + "\n";
    return s;
  }));
}
