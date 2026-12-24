// #293: does Thermal's SawmillManager know modern logs/wood (derived at load from logWood + the crafting list)?
// usage: prelude none; run with tools/dev/run-server-script.sh path (jars: CoFHCore, CoFHLib, CCC, CCLib, ThermalExpansion, ThermalFoundation in run-subtest/mods/1.7.10)
var res = "";
function P(label, fn) { try { res += label + ": " + fn() + "\n"; } catch (e) { res += label + " FAILED " + e + "\n"; } }
var SM = Java.type("cofh.thermalexpansion.util.crafting.SawmillManager");
var IS = Java.type("legacyconnector.v1_7_10.net.minecraft.item.ItemStack");
var Reg = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var RL = Java.type("net.minecraft.resources.ResourceLocation");
var MIS = Java.type("net.minecraft.world.item.ItemStack");
var OD = Java.type("legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary");
P("sawmill recipes", function () { return SM.getRecipeList().length; });
P("logWood size", function () { return OD.getOres("logWood").size(); });
["oak_log", "stripped_oak_log", "oak_wood", "stripped_oak_wood", "cherry_log", "stripped_cherry_log", "bamboo_block", "crimson_stem", "stripped_crimson_stem", "crimson_hyphae", "mangrove_log"].forEach(function (n) {
  P(n, function () {
    var item = Reg.ITEM.get(RL.parse("minecraft:" + n));
    var s = IS.mcc$wrap(new MIS(item));
    var r = SM.getRecipe(s);
    var ods = OD.getOreIDs(s).length;
    return (r == null ? "none" : r.getPrimaryOutput() + " + " + r.getSecondaryOutput()) + " (oreIDs " + ods + ")";
  });
});
res;
