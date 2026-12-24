// MoreFireworks v2 (1.4.7): RecipesPaperCloning (issue 665). Crafts one recipe paper (the template, NBT "Size") with K empty papers through a real
// CraftingMenu, as a click, a shift-click and a stack of empties, and counts the papers before and after.
// 1.4.7 semantics (SlotCrafting.onPickupFromSlot): every grid slot loses one item; the template's own getContainerItemStack (a copy of itself) comes
// back, so a craft consumes K empties and turns them into K recipe papers (the template stays): recipe papers K+1 -> after (with the template), empties K -> 0.
// Jars in run-subtest/mods/1.4.7. Run: tools/dev/run-server-script.sh more-fireworks-paper-cloning-147 200 100 --fresh
// Output: PASS/FAIL lines.
var Items = Java.type("morefireworks.Items");
var NBT = Java.type("legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound");
var CM = Java.type("net.minecraft.world.inventory.CraftingMenu");
var CLA = Java.type("net.minecraft.world.inventory.ContainerLevelAccess");
var CT = Java.type("net.minecraft.world.inventory.ClickType");
var IE = Java.type("net.minecraft.world.entity.item.ItemEntity");
function tmpl(n) {
  var s = new L.LIS(Items.recipePaper, n || 1, 0), t = new NBT(); t.setInteger("Size", 3); s.setTagCompound(t); return s.mcc$modern();
}
function empties(n) { return new L.LIS(Items.emptyPaper, n, 0).mcc$modern(); }
function countOf(p, menu, item) {
  var n = 0, inv = p.getInventory();
  for (var i = 0; i < inv.getContainerSize(); i++) { var s = inv.getItem(i); if (s.getItem() == item) n += s.getCount(); }
  for (var i = 1; i <= 9; i++) { var s = menu.getSlot(i).getItem(); if (s.getItem() == item) n += s.getCount(); }
  var c = menu.getCarried(); if (c.getItem() == item) n += c.getCount();
  var it = L.lvl().getEntitiesOfClass(IE.class, p.getBoundingBox().inflate(8)).iterator();
  while (it.hasNext()) { var s = it.next().getItem(); if (s.getItem() == item) n += s.getCount(); }
  return n;
}
function grid(menu) { var o = []; for (var i = 1; i <= 9; i++) { var s = menu.getSlot(i).getItem(); if (!s.isEmpty()) o.push(i + ":" + s.getCount() + "x" + L.R.ITEM.getKey(s.getItem()).getPath()); } return o.join(" "); }
function run(name, setup, act, expectPapers, expectEmpties) {
  var p = L.fp(); p.getInventory().clearContent();
  var menu = new CM(9, p.getInventory(), CLA.create(L.lvl(), new L.BP(2700, 150, 2700)));
  setup(menu);
  var P = Items.recipePaper.mcc$modern ? null : null;
  var pi = tmpl().getItem(), ei = empties(1).getItem();
  var before = [countOf(p, menu, pi), countOf(p, menu, ei)], res = menu.getSlot(0).getItem();
  L.say(name + ": result slot " + res.getCount() + "x" + L.R.ITEM.getKey(res.getItem()).getPath() + ", grid " + grid(menu));
  act(menu, p);
  var after = [countOf(p, menu, pi), countOf(p, menu, ei)];
  var ok = after[0] == expectPapers(before) && after[1] == expectEmpties(before);
  L.ass(name, ok, "papers " + before[0] + "->" + after[0] + " (expected " + expectPapers(before) + "), empties " + before[1] + "->" + after[1] + " (expected " + expectEmpties(before) + "), grid " + grid(menu));
  p.getInventory().clearContent();
}
if (tick == 5) {
  run("click, template + 3 single empties",
    function (m) { m.getSlot(1).set(tmpl()); m.getSlot(2).set(empties(1)); m.getSlot(3).set(empties(1)); m.getSlot(4).set(empties(1)); },
    function (m, p) { m.clicked(0, 0, CT.PICKUP, p); },
    function (b) { return b[0] + 3; }, function (b) { return 0; });
  run("click, template + 2 stacks of 5 empties",
    function (m) { m.getSlot(1).set(tmpl()); m.getSlot(2).set(empties(5)); m.getSlot(3).set(empties(5)); },
    function (m, p) { m.clicked(0, 0, CT.PICKUP, p); },
    function (b) { return b[0] + 2; }, function (b) { return b[1] - 2; });
  run("shift-click, template + 2 stacks of 5 empties",
    function (m) { m.getSlot(1).set(tmpl()); m.getSlot(2).set(empties(5)); m.getSlot(3).set(empties(5)); },
    function (m, p) { m.clicked(0, 0, CT.QUICK_MOVE, p); },
    function (b) { return b[0] + 10; }, function (b) { return 0; });
}
L.run(tick);
