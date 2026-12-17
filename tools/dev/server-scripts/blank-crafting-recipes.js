var res = "";
var RT = Java.type("net.minecraft.world.item.crafting.RecipeType");
var all = server.getRecipeManager().getAllRecipesFor(RT.CRAFTING);
var n = 0, blank = 0, special = 0;
var byClass = {};
all.forEach(function (h) {
  var r = h.value();
  n++;
  if (r.isSpecial()) { special++; return; }
  var out = r.getResultItem(server.registryAccess());
  var ings = r.getIngredients();
  var anyIng = false;
  for (var i = 0; i < ings.size(); i++) if (!ings.get(i).isEmpty()) anyIng = true;
  if (out.isEmpty() || !anyIng) {
    blank++;
    var k = r.getClass().getName() + " out=" + out.isEmpty() + " ing=" + anyIng;
    byClass[k] = (byClass[k] || 0) + 1;
    if (blank <= 12) res += "  " + h.id() + " " + k + "\n";
  }
});
res += "crafting=" + n + " special=" + special + " blank=" + blank + "\n";
for (var k in byClass) res += k + " x" + byClass[k] + "\n";
res;
