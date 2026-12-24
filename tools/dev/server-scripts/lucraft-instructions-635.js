// LucraftCore addon packs (#635, #633): are the instruction recipes (suit instructions) of the mods' own jars read? Tick script of run-server-script.sh (LIBS=lib).
function out(s) { log.info("P635: " + s); }
if (tick == 150) {
  try {
    var IR = Java.type("lucraft.mods.lucraftcore.utilities.recipes.InstructionRecipe");
    var list = IR.getInstructionRecipes();
    var names = [];
    for (var i = 0; i < list.size() && i < 8; i++) names.push("" + list.get(i).getRegistryName());
    out("instruction recipes " + list.size() + " e.g. " + names.join(", "));
    var H = Java.type("lucraft.mods.lucraftcore.addonpacks.AddonPackHandler");
    out("addon packs " + H.ADDON_PACKS.size());
    for (var i = 0; i < H.ADDON_PACKS.size(); i++) out("pack " + H.ADDON_PACKS.get(i));
  } catch (e) { out("EXC " + e); }
}
