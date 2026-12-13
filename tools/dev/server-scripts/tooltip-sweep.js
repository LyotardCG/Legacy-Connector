// Tooltip of every item of the namespaces in -Dlegacyconnector.tooltipNs (default: all non-minecraft): a creative tab build does not compute tooltips,
// so a legacy addInformation that calls super and recurses (#485) only showed on a client. Logs SERVERSCRIPT TOOLTIP-FAIL lines and a total.
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var TF = Java.type("net.minecraft.world.item.TooltipFlag");
var Ctx = Java.type("net.minecraft.world.item.Item$TooltipContext");
var IS = Java.type("net.minecraft.world.item.ItemStack");
function out(s) { log.info("SERVERSCRIPT: " + s); }
if (tick == 10) try {
  var want = ("" + (java.lang.System.getProperty("legacyconnector.tooltipNs") || "")).split(",").filter(function (x) { return x.length > 0; });
  var total = 0, failed = 0;
  R.ITEM.keySet().forEach(function (id) {
    var ns = "" + id.getNamespace();
    if (ns == "minecraft" || (want.length > 0 && want.indexOf(ns) < 0)) return;
    var item = R.ITEM.get(id);
    total++;
    [TF.NORMAL, TF.ADVANCED].forEach(function (flag) {
      try {
        var stack = new IS(item);
        stack.getTooltipLines(Ctx.EMPTY, null, flag);
      } catch (e) {
        failed++;
        out("TOOLTIP-FAIL " + id + " " + flag + " " + ("" + e).substring(0, 160));
      }
    });
  });
  out("TOOLTIP-TOTAL items " + total + " failures " + failed);
} catch (e) { out("TOOLTIP-SCRIPT-ERROR " + e); }
