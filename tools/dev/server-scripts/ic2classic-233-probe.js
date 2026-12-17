// IC2 Classic 1.12.2 (#233): late recipe probe (recipes are loaded by tick 399+100) for shovels/bronze tools and a drop check of the deepslate ore blocks.
var RR = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BP = Java.type("net.minecraft.core.BlockPos");
var Block = Java.type("net.minecraft.world.level.block.Block");
var Blocks = Java.type("net.minecraft.world.level.block.Blocks");
var IS = Java.type("net.minecraft.world.item.ItemStack");
function out(s) { log.info("P233: " + s); }
if (tick == 100) {
  var rm = server.getRecipeManager();
  var hits = [], total = 0;
  rm.getRecipes().forEach(function (h) {
    total++;
    var res = h.value().getResultItem(server.registryAccess());
    var id = "" + RR.ITEM.getKey(res.getItem());
    var rid = "" + h.id();
    if ((id.indexOf("ic2:") == 0 && /shovel|spade|saber|mow|bronze/.test(id)) || /bronze|spade|shovel/.test(rid)) hits.push(id + "x" + res.getCount() + " <- " + rid + " (" + h.value().getClass().getSimpleName() + ")");
  });
  out("recipes total " + total + ", matching " + hits.length + ": " + hits.join(" | "));
  var ids = [];
  RR.ITEM.keySet().forEach(function (k) { var s = "" + k; if (s.indexOf("ic2:") == 0 && /shovel|spade|bronze/.test(s)) ids.push(s); });
  out("items: " + ids.join(","));
  var blocks = [];
  RR.BLOCK.keySet().forEach(function (k) { var s = "" + k; if (s.indexOf("ic2:") == 0 && /ore|deepslate/.test(s)) blocks.push(s); });
  out("ore blocks: " + blocks.join(","));
  var lvl = server.overworld();
  lvl.getChunk(0, 0);
  var n = 0;
  blocks.forEach(function (s) {
    var b = RR.BLOCK.get(Java.type("net.minecraft.resources.ResourceLocation").parse(s));
    var states = b.getStateDefinition().getPossibleStates();
    states.forEach(function (st) {
      if (n >= 4 * 16 && false) return;
      var pos = new BP(2 + (n % 12), 200, 2 + Math.floor(n / 12));
      n++;
      lvl.setBlock(pos, st, 3);
      var back = lvl.getBlockState(pos);
      var drops = Block.getDrops(back, lvl, pos, null);
      var d = [];
      drops.forEach(function (x) { d.push("" + RR.ITEM.getKey(x.getItem()) + "x" + x.getCount() + "/" + x.getDamageValue()); });
      var clone = back.getCloneItemStack(new (Java.type("net.minecraft.world.phys.BlockHitResult"))(new (Java.type("net.minecraft.world.phys.Vec3"))(0,0,0), Java.type("net.minecraft.core.Direction").UP, pos, false), lvl, pos, null);
      out(s + " " + st + " -> kept " + (back == st) + " drops " + d.join(",") + " pick " + RR.ITEM.getKey(clone.getItem()) + "/" + clone.getDamageValue());
    });
  });

  // craft check: bronze tools through the recipe manager with the grid a player would fill (1.12 patterns)
  var Craft = Java.type("net.minecraft.world.item.crafting.CraftingInput");
  var RT = Java.type("net.minecraft.world.item.crafting.RecipeType");
  var RLc = Java.type("net.minecraft.resources.ResourceLocation");
  function stack(id, n) { return new IS(RR.ITEM.get(RLc.parse(id)), n || 1); }
  var ingot = "ic2:item_ingot_bronze", stick = "minecraft:stick";
  function tryCraft(name, w, h, ids) {
    var items = new (Java.type("java.util.ArrayList"))();
    ids.forEach(function (i) { items.add(i == null ? IS.EMPTY : stack(i)); });
    var inp = Craft.of(w, h, items);
    var r = server.getRecipeManager().getRecipeFor(RT.CRAFTING, inp, server.overworld());
    out("craft " + name + " -> " + (r.isPresent() ? r.get().id() + " gives " + RR.ITEM.getKey(r.get().value().assemble(inp, server.registryAccess()).getItem()) : "NO RECIPE"));
  }
  tryCraft("bronze spade", 1, 3, [ingot, stick, stick]);
  tryCraft("bronze pickaxe", 3, 3, [ingot, ingot, ingot, null, stick, null, null, stick, null]);
  tryCraft("bronze axe", 2, 3, [ingot, ingot, ingot, stick, null, stick]);
  tryCraft("bronze sword", 1, 3, [ingot, ingot, stick]);
}
