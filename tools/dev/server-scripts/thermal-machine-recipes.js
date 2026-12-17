// #293: Thermal Expansion's machine recipe managers are filled while mods load from OreDictionary and the crafting list; they must find the 1.7.10 answers.
var res = "";
function P(label, fn) { try { res += label + ": " + fn() + "\n"; } catch (e) { res += label + " FAILED " + e + "\n"; } }
var SM = Java.type("cofh.thermalexpansion.util.crafting.SawmillManager");
var IS = Java.type("legacyconnector.v1_7_10.net.minecraft.item.ItemStack");
var Blocks = Java.type("legacyconnector.v1_7_10.net.minecraft.init.Blocks");
P("sawmill recipes", function () { return SM.getRecipeList().length; });
P("oak log recipe", function () { var r = SM.getRecipe(new IS(Blocks.log, 1, 0)); return r == null ? "none" : r.getPrimaryOutput() + " + " + r.getSecondaryOutput(); });
P("spruce log recipe", function () { var r = SM.getRecipe(new IS(Blocks.log, 1, 1)); return r == null ? "none" : r.getPrimaryOutput(); });
P("acacia log2", function () { var r = SM.getRecipe(new IS(Blocks.log2, 1, 0)); return r == null ? "none" : r.getPrimaryOutput(); });
var CM = Java.type("legacyconnector.v1_7_10.net.minecraft.item.crafting.CraftingManager");
P("craftinglist", function () { return CM.getInstance().getRecipeList().size(); });
["PulverizerManager", "FurnaceManager", "SmelterManager", "CrucibleManager", "TransposerManager", "InsolatorManager", "ChargerManager"].forEach(function (n) {
  P(n + " recipes", function () { var C = Java.type("cofh.thermalexpansion.util.crafting." + n); return C.getRecipeList().length; });
});
res;
