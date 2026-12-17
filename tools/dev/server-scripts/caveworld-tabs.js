// Caveworld (#485): lists the mod's blocks/items (deepslate twins) and rebuilds every creative tab the way a client does, logging failures.
var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
function out(s) { log.info("SERVERSCRIPT: " + s); }
if (tick == 5) {
  R.BLOCK.keySet().forEach(function (id) { if ("" + id.getNamespace() == "caveworld") out("BLOCK " + id); });
  R.ITEM.keySet().forEach(function (id) { if ("" + id.getNamespace() == "caveworld") out("ITEM " + id); });
  try {
    var T = Java.type("net.minecraft.world.item.CreativeModeTabs");
    var FF = Java.type("net.minecraft.world.flag.FeatureFlags");
    var ok = T.tryRebuildTabContents(FF.DEFAULT_FLAGS, true, server.registryAccess());
    out("rebuild " + ok);
    R.CREATIVE_MODE_TAB.forEach(function (tab) {
      var id = R.CREATIVE_MODE_TAB.getKey(tab);
      if (("" + id).indexOf("caveworld") >= 0 || ("" + id).indexOf("legacy") >= 0) out("TAB " + id + " " + tab.getDisplayItems().size());
    });
  } catch (e) { out("TAB FAILED " + e); }
}
