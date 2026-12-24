// LucraftCore extractor / boiler recipes of addon packs (Heroes Expansion injections, #633) on a headless server: prints what the recipe registries
// hold and what the primary result stack of each extractor recipe is (item, NBT). Jars in run-subtest/mods/1.12.2: LucraftCore + HeroesExpansion.
//   ./gradlew runServerSubTest -PautostopTicks=300 -PserverTickScriptFrom=200 -PserverTickScript=<abs path of this file>
// then read the lines containing "LCX:" in run-subtest/logs/latest.log.
function out(s) { log.info("LCX: " + s); }
if (typeof done === "undefined") {
  done = true;
  try {
    var H = Java.type("lucraft.mods.lucraftcore.utilities.recipes.ExtractorRecipeHandler");
    var rs = H.getRecipes();
    out("extractor recipes: " + rs.size());
    for (var i = 0; i < rs.size(); i++) {
      var r = rs.get(i);
      var p = r.getPrimaryResult();
      var inp = r.getInput().getMatchingStacks();
      var con = r.getInputContainer();
      out(r.getRegistryName() + " input=" + (inp.length ? inp[0] : "NONE") + " x" + r.getInputAmount() + " container=" + (con == null ? "null" : con.getMatchingStacks().length + " stacks") +
        " fluid=" + r.getInputFluid() + " primary=" + p + " tag=" + p.getTagCompound() + " chance=" + r.getPrimaryChance() + " energy=" + r.getRequiredEnergy());
    }
  } catch (e) { out("extractor probe failed: " + e); }
  try {
    var B = Java.type("lucraft.mods.lucraftcore.utilities.recipes.BoilerRecipeHandler");
    var bs = B.getRecipes();
    out("boiler recipes: " + bs.size());
    for (var j = 0; j < bs.size(); j++) { var b = bs.get(j); out("boiler " + b.getRegistryName() + " result=" + b.getResult() + " fluid=" + b.getInputFluid()); }
  } catch (e) { out("boiler probe failed: " + e); }
}

// the crafting-table recipe "injection" (bucket of serum + empty injection -> super soldier injection): its result must carry the power
if (typeof done2 === "undefined") {
  done2 = true;
  try {
    var RL = Java.type("net.minecraft.resources.ResourceLocation");
    var all = server.getRecipeManager().getRecipes();
    var n = 0;
    all.forEach(function (h) {
      var id = "" + h.id();
      if (id.indexOf("heroesexpansion") == 0 && id.indexOf("injection") >= 0) {
        n++;
        out("recipe " + id + " result=" + h.value().getResultItem(server.registryAccess()) + " components=" + h.value().getResultItem(server.registryAccess()).getComponents());
        h.value().getIngredients().forEach(function (ing) { out("  ingredient " + ing.getItems().length + " item(s), first " + (ing.getItems().length ? ing.getItems()[0] + " " + ing.getItems()[0].getComponents() : "-")); });
      }
    });
    out("injection recipes found: " + n);
  } catch (e) { out("recipe probe failed: " + e); }
}
