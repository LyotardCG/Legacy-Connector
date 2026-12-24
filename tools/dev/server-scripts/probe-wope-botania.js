// worker C probe: apply every warriorsofpastepoch effect to a player; list Botania petal apothecary recipes in the RecipeManager
var __p = String(java.lang.System.getProperty("legacyconnector.serverTickScript")).split("\\").join("/");
load(__p.substring(0, __p.lastIndexOf("/") + 1) + "lib.js");
var BR = T("net.minecraft.core.registries.BuiltInRegistries");
if (tick == 0) {
  var out = "";
  G = {};
  G.sp = BR.ENTITY_TYPE.get(T("net.minecraft.resources.ResourceLocation").parse("warriorsofpastepoch:scavenger_rat")).create(server.overworld()); G.sp.setPos(0.5, 100, 0.5); server.overworld().addFreshEntity(G.sp);
  var effs = BR.MOB_EFFECT;
  var it = effs.entrySet().iterator();
  G.names = [];
  while (it.hasNext()) { var en = it.next(); var ns = String(en.getKey().location().getNamespace()); if (ns == "warriorsofpastepoch") G.names.push(String(en.getKey().location())); }
  out += "wope effects: " + G.names.join(",") + "\n";
  var MEI = T("net.minecraft.world.effect.MobEffectInstance");
  for (var i = 0; i < G.names.length; i++) {
    out += P("apply " + G.names[i], function () {
      var eff = effs.get(T("net.minecraft.resources.ResourceLocation").parse(G.names[i]));
      var h = effs.wrapAsHolder(eff);
      var ok = G.sp.addEffect(new MEI(h, 200, 0));
      return "added=" + ok + " class=" + eff.getClass().getName() + " hasEffect=" + G.sp.hasEffect(h);
    });
  }
  var rm = server.getRecipeManager();
  var cnt = 0, sample = [], byPath = 0;
  var rit = rm.getRecipes().iterator();
  while (rit.hasNext()) {
    var rh = rit.next(); var id = rh.id();
    if (String(id.getNamespace()) == "botania") { cnt++; if (String(id.getPath()).indexOf("petal_apothecary") >= 0) { byPath++; if (sample.length < 4) sample.push(String(id)); } }
  }
  out += "botania recipes: " + cnt + ", petal_apothecary: " + byPath + " e.g. " + sample.join(" ") + "\n";
  out;
} else if (tick == 20) {
  var out = "";
  for (var i = 0; i < G.names.length; i++) out += P("after 20 ticks " + G.names[i], function () {
    var eff = BR.MOB_EFFECT.get(T("net.minecraft.resources.ResourceLocation").parse(G.names[i]));
    return "hasEffect=" + G.sp.hasEffect(BR.MOB_EFFECT.wrapAsHolder(eff)) + " hp=" + G.sp.getHealth() + "/" + G.sp.getMaxHealth();
  });
  try {
    var C = Java.type("vazkii.botania.common.crafting.BotaniaRecipeTypes");
    out += "BotaniaRecipeTypes loaded\n";
    var lvl = server.overworld();
    var m = C.getRecipes(lvl, C.PETAL_TYPE);
    out += "getRecipes(PETAL) size=" + m.size() + "\n";
    var rec = m.get(T("net.minecraft.resources.ResourceLocation").parse("botania:petal_apothecary/pure_daisy"));
    out += "pure_daisy recipe=" + rec + "\n";
    if (rec != null) {
      var ings = rec.getIngredients();
      out += "getIngredients size=" + ings.size() + "\n";
      for (var k = 0; k < ings.size(); k++) { var its = ings.get(k).getItems(); out += "  ing" + k + " items=" + its.length + (its.length ? " first=" + its[0] : "") + "\n"; }
    }
  } catch (e) { out += "botania lookup: " + e + "\n"; }
  out;
}
