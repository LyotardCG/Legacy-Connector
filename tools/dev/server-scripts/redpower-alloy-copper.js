// RedPower 2 (1.4.7): does the vanilla copper ingot serve in Alloy Furnace recipes (CraftLib.getAlloyResult asks the ore dictionary for ingotCopper)?
// jars: redpower*.jar in run-subtest/mods/1.4.7. Prints the matches of 3 copper + 1 tin in the alloy grid for RedPower's own and vanilla copper.
var res = "";
if (tick != 40) { res = ""; } else {
var loader = java.lang.Thread.currentThread().getContextClassLoader();
function cls(n) { return java.lang.Class.forName(n, true, loader); }
var LStack = cls("legacyconnector.v1_7_10.net.minecraft.item.ItemStack");
var Ore = cls("legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary");
var ores = Ore.getMethod("getOres", java.lang.String.class);
var list = ores.invoke(null, "ingotCopper");
res += "ingotCopper entries: " + list.size() + "\n";
for (var i = 0; i < list.size(); i++) res += "  " + list.get(i) + " modern=" + LStack.getMethod("mcc$modern").invoke(list.get(i)) + "\n";
var tin = ores.invoke(null, "ingotTin");
res += "ingotTin entries: " + tin.size() + "\n";
var Items = Java.type("net.minecraft.world.item.Items");
var wrap = LStack.getMethod("mcc$wrap", Java.type("net.minecraft.world.item.ItemStack").class);
function vstack(item, n) { return wrap.invoke(null, new (Java.type("net.minecraft.world.item.ItemStack"))(item, n)); }
var Craft = cls("com.eloraam.redpower.core.CraftLib");
var ms = Craft.getDeclaredMethods(); for (var k = 0; k < ms.length; k++) if (ms[k].getName().indexOf("lloy") >= 0 || ms[k].getName() == "isOreClass") res += "method " + ms[k] + "\n";
var Stack1 = java.lang.reflect.Array.newInstance(LStack, 9);
function tryGrid(label, copper, tinStack) {
  var grid = java.lang.reflect.Array.newInstance(LStack, 9);
  java.lang.reflect.Array.set(grid, 0, copper); java.lang.reflect.Array.set(grid, 1, vstack(copper.mcc$modern().getItem(), 1));
  java.lang.reflect.Array.set(grid, 2, vstack(copper.mcc$modern().getItem(), 1));
  java.lang.reflect.Array.set(grid, 3, tinStack);
  try {
    var m = Craft.getMethod("getAlloyResult", grid.getClass(), java.lang.Integer.TYPE, java.lang.Integer.TYPE, java.lang.Boolean.TYPE);
    res += label + ": " + m.invoke(null, grid, 0, 8, false) + "\n";
  } catch (e) { res += label + " failed: " + e + "\n"; }
}
if (list.size() > 0 && tin.size() > 0) {
  var rpCopper = null;
  for (var i = 0; i < list.size(); i++) if (("" + list.get(i).getItem().getClass().getName()).indexOf("redpower") >= 0) rpCopper = list.get(i);
  var t = tin.get(0);
  if (rpCopper) tryGrid("RedPower copper", rpCopper, t);
  tryGrid("vanilla copper", vstack(Items.COPPER_INGOT, 1), t);
}
}
res;
