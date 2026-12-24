// Lists, for the namespaces in -Dlegacyconnector.dumpNs (default orespawn), every block that has a registered "<id>_deepslate" twin, and for the others
// whether "<id>_deepslate" still resolves (alias to the base block, #516). Output lines start with SERVERSCRIPT.
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var RL = Java.type("net.minecraft.resources.ResourceLocation");
function out(s) { log.info("SERVERSCRIPT: " + s); }
if (tick == 5) {
  var ns = ("" + (java.lang.System.getProperty("legacyconnector.dumpNs") || "orespawn")).split(",");
  var want = ["orespawn_oreredanttrollblock", "orespawn_oresaltblock", "orespawn_oretermitetrollblock"];
  for (var i = 0; i < want.length; i++) out("CHECK orespawn:" + want[i] + "_deepslate registered=" + R.BLOCK.containsKey(RL.fromNamespaceAndPath("orespawn", want[i] + "_deepslate")));
  var n = 0, twins = 0, aliased = 0, missing = [];
  R.BLOCK.entrySet().forEach(function (e) {
    var id = e.getKey().location(); if (ns.indexOf("" + id.getNamespace()) < 0) return;
    var p = "" + id.getPath(); if (p.endsWith("_deepslate")) return;
    n++;
    var twin = RL.fromNamespaceAndPath("" + id.getNamespace(), p + "_deepslate");
    if (R.BLOCK.containsKey(twin)) { twins++; out("TWIN " + id); }
    else {
      var r = R.BLOCK.get(twin);
      if (r === e.getValue()) { aliased++; out("ALIAS " + twin + " -> " + id); }
      else missing.push("" + twin);
    }
  });
  out("SUMMARY blocks=" + n + " twins=" + twins + " aliased=" + aliased + " no twin and no alias=" + missing.length);
}
