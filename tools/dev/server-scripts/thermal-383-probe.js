// Thermal (1.20.1 lane, #383): do placed Thermal machines answer NeoForge's item/fluid/energy block capabilities (what Jade asks), and do item tooltips build (creative search reads them)?
var RR = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BP = Java.type("net.minecraft.core.BlockPos");
var Caps = Java.type("net.neoforged.neoforge.capabilities.Capabilities");
var Dir = Java.type("net.minecraft.core.Direction");
var RL = Java.type("net.minecraft.resources.ResourceLocation");
function out2(s) { log.info("P383: " + s); }
if (tick == 100) {
  var lvl = server.overworld();
  lvl.getChunk(0, 0);
  var ids = [];
  RR.BLOCK.keySet().forEach(function (k) { var s = "" + k; if (s.indexOf("thermal:") == 0 && /machine_|dynamo_/.test(s)) ids.push(s); });
  out2("machine blocks: " + ids.length + " " + ids.slice(0, 40).join(","));
  var n = 0;
  ids.slice(0, 40).forEach(function (s) {
    var b = RR.BLOCK.get(RL.parse(s));
    var pos = new BP(1 + (n % 14), 200, 1 + Math.floor(n / 14) * 2);
    n++;
    lvl.setBlock(pos, b.defaultBlockState(), 3);
    var be = lvl.getBlockEntity(pos);
    var r = [];
    [[Caps.ItemHandler.BLOCK, "item"], [Caps.FluidHandler.BLOCK, "fluid"], [Caps.EnergyStorage.BLOCK, "energy"]].forEach(function (c) {
      [null, Dir.UP, Dir.NORTH].forEach(function (d) {
        var h = lvl.getCapability(c[0], pos, d);
        r.push(c[1] + "/" + (d == null ? "null" : d) + "=" + (h == null ? "none" : h.getClass().getSimpleName()));
      });
    });
    out2(s + " be=" + (be == null ? "none" : be.getClass().getName()) + " " + r.join(" "));
  });
  var Ctx = Java.type("net.minecraft.world.item.Item$TooltipContext");
  var Flag = Java.type("net.minecraft.world.item.TooltipFlag");
  var ok = 0, bad = 0, firstBad = [], sample = [];
  RR.ITEM.keySet().forEach(function (k) {
    if (("" + k).indexOf("thermal") != 0 && ("" + k).indexOf("cofh") != 0) return;
    var item = RR.ITEM.get(k);
    try {
      var st = new (Java.type("net.minecraft.world.item.ItemStack"))(item);
      var lines = st.getTooltipLines(Ctx.of(server.registryAccess()), null, Flag.NORMAL);
      if (sample.length < 6 && ("" + k).indexOf("machine_") > 0) sample.push("" + k + " => " + lines.size() + " lines: " + lines.get(0).getString());
      ok++;
    } catch (e) { bad++; if (firstBad.length < 8) firstBad.push("" + k + ": " + e); }
  });
  out2("tooltips ok " + ok + " bad " + bad + " " + firstBad.join(" | ") + " SAMPLE " + sample.join(" | "));
}
