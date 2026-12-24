// #132 Fisk's Superheroes 2.4.0 (1.7.10): tooltips of every fiskheroes item (trick arrow NoSuchMethodError), saving a Spellwhip entity,
// items/blocks whose name shows the translation key. Output lines start with FISK132. Jar in run-subtest/mods/1.7.10.
if (typeof G === "undefined") G = {};
if (tick == 10) {
  try {
    var R = Java.type("net.minecraft.core.registries.BuiltInRegistries");
    var Ctx = Java.type("net.minecraft.world.item.Item$TooltipContext");
    var Flag = Java.type("net.minecraft.world.item.TooltipFlag");
    var Lang = Java.type("net.minecraft.locale.Language").getInstance();
    var IS = Java.type("net.minecraft.world.item.ItemStack");
    var untranslated = [], tipFail = [], n = 0;
    R.ITEM.keySet().forEach(function (k) {
      if (("" + k).indexOf("fiskheroes:") != 0) return;
      n++;
      var item = R.ITEM.get(k);
      var st = new IS(item);
      if (!Lang.has(item.getDescriptionId())) untranslated.push("" + k);
      try { st.getTooltipLines(Ctx.EMPTY, null, Flag.NORMAL); } catch (e) { tipFail.push(k + ": " + e); }
    });
    log.info("FISK132 items=" + n + " untranslated=" + untranslated.length + " " + untranslated.slice(0, 40).join(",") + " tooltipFailures=" + tipFail.length + " " + tipFail.slice(0, 5).join(" | "));
  } catch (x) { log.info("FISK132 tooltip pass failed " + x); }
  try {
    var ET = Java.type("net.minecraft.core.registries.BuiltInRegistries").ENTITY_TYPE;
    var RL = Java.type("net.minecraft.resources.ResourceLocation");
    var CT = Java.type("net.minecraft.nbt.CompoundTag");
    var res = [];
    ET.keySet().forEach(function (k) {
      if (("" + k).indexOf("fiskheroes:") != 0) return;
      try {
        var e = ET.get(k).create(server.overworld());
        if (e == null) { res.push(k + " null"); return; }
        var tag = new CT();
        e.saveWithoutId(tag);
      } catch (x) { res.push(k + ": " + x); }
    });
    log.info("FISK132 entity save failures: " + (res.length ? res.join(" | ") : "none"));
  } catch (x) { log.info("FISK132 entity pass failed " + x); }
}
