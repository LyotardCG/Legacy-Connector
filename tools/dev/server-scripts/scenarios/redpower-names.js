// #312: RedPower 2.0pr5b2 (1.2.5): names of every item/block of the mod (a name still showing a key such as tile.null.name is a defect). Jars in run-subtest/mods/1.2.5.
if (tick == 15) {
  var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
  var IS = Java.type("net.minecraft.world.item.ItemStack");
  var bad = [], n = 0, byName = {};
  R.ITEM.keySet().forEach(function (k) {
    if (("" + k.getNamespace()).indexOf("mod_redpower") != 0) return;
    n++;
    var nm = "" + new IS(R.ITEM.get(k)).getHoverName().getString();
    (byName[nm] = byName[nm] || []).push("" + k.getPath());
    if (/null|^tile\.|^item\.|\.name$/.test(nm)) bad.push(k + " '" + nm + "'");
  });
  log.info("RP items=" + n + " keyNames=" + bad.length + ": " + bad.join(" | "));
  for (var nm in byName) if (byName[nm].length > 1) log.info("RP sameName '" + nm + "' x" + byName[nm].length + ": " + byName[nm].join(","));
  R.BLOCK.keySet().forEach(function (k) {
    if (("" + k.getNamespace()).indexOf("mod_redpower") != 0) return;
    var d = R.BLOCK.get(k).getDescriptionId();
    if (!Java.type("net.minecraft.locale.Language").getInstance().has(d)) log.info("RP block without name " + k + " key " + d);
  });
}
