// #709 a 1.7.10 mod (MCreator style) registering with Item.itemRegistry.addObject(id, "Name", item) / Block.blockRegistry.addObject: lists the
// modern items and blocks of every namespace that is not minecraft/neoforge/legacyconnector, and the creative-tab entries of the food tab.
// Output lines start with DIRECT709.
if (typeof G === "undefined") G = { done: false };
function d7(s) { log.info("DIRECT709 " + s); }
if (tick == 5 && !G.done) {
  G.done = true;
  d7(P("registries", function () {
    var R = T("net.minecraft.core.registries.BuiltInRegistries");
    var out = "", counts = {};
    var it = R.ITEM.keySet().iterator();
    while (it.hasNext()) {
      var k = it.next(), ns = "" + k.getNamespace();
      if (ns == "minecraft" || ns == "neoforge" || ns == "legacyconnector" || ns == "c") continue;
      counts[ns] = (counts[ns] || 0) + 1;
      if (counts[ns] <= 40) out += "\n item " + k;
    }
    out += "\n item counts " + JSON.stringify(counts);
    var bc = {};
    var bt = R.BLOCK.keySet().iterator();
    while (bt.hasNext()) { var kb = bt.next(), nb = "" + kb.getNamespace(); if (nb == "minecraft" || nb == "neoforge" || nb == "legacyconnector" || nb == "c") continue; bc[nb] = (bc[nb] || 0) + 1; }
    out += "\n block counts " + JSON.stringify(bc);
    var tabs = R.CREATIVE_MODE_TAB.keySet().iterator(), tl = [];
    while (tabs.hasNext()) tl.push("" + tabs.next());
    out += "\n tabs " + tl.join(",");
    return out;
  }));
}
