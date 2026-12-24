// #184 TF2 Stuff Reloaded: the mod's food (Sandvich, Dalokohs Bar, ItemFoodThrowable subclasses that override onItemRightClick and call super) could not be eaten.
// A real player holds each food item and uses it (Item.use, as the right click does); prints the use action and duration, whether the player is using the item,
// then ticks the player for the use duration and prints health/food before and after, at full hunger and at reduced hunger. Lines TF2FOOD. LIBS=lib.
var BI = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var Hand = Java.type("net.minecraft.world.InteractionHand");
function out(s) { log.info("TF2FOOD: " + s); }
if (typeof fp === "undefined") { fp = null; ITEMS = []; STEP = 0; }
if (tick == 10) {
  BI.ITEM.keySet().forEach(function (k) { var s = "" + k; if (s.indexOf("rafradek_tf2_weapons:") == 0 && /sandvich|dalokohs|chocolate|banana|steak|bread|fishcake|food/.test(s)) ITEMS.push(s); });
  out("food-like items: " + ITEMS.join(","));
  fp = realPlayer("tf2eater");
}
// one trial per 60 ticks: item i, hunger full or reduced
if (fp != null && tick >= 20 && tick % 60 == 20) {
  var n = (tick - 20) / 60, i = Math.floor(n / 2), full = (n % 2 == 0);
  if (i < ITEMS.length) {
    var id = ITEMS[i];
    var item = BI.ITEM.get(Java.type("net.minecraft.resources.ResourceLocation").parse(id));
    var stack = new (Java.type("net.minecraft.world.item.ItemStack"))(item, 3);
    fp.setItemInHand(Hand.MAIN_HAND, stack);
    fp.setHealth(10.0);
    fp.getFoodData().setFoodLevel(full ? 20 : 8);
    var before = "health=" + fp.getHealth() + " food=" + fp.getFoodData().getFoodLevel() + " count=" + stack.getCount();
    var r = stack.use(lv0(), fp, Hand.MAIN_HAND);
    out(id + (full ? " [full hunger] " : " [hunger 8] ") + "action=" + stack.getUseAnimation() + " duration=" + stack.getUseDuration(fp) + " use result=" + r.getResult()
      + " isUsingItem=" + fp.isUsingItem() + " before: " + before);
    TRIAL = { id: id, full: full, left: stack.getUseDuration(fp) + 2, before: before };
  }
}
if (typeof TRIAL !== "undefined" && TRIAL != null && fp != null) {
  if (fp.isUsingItem() && TRIAL.left > 0) { TRIAL.left--; fp.tick(); }
  else if (TRIAL.left >= 0) {
    out(TRIAL.id + " after ticking: remaining=" + fp.getUseItemRemainingTicks() + " using=" + fp.isUsingItem() + " alive=" + fp.isAlive() + " health=" + fp.getHealth() + " tickLeft=" + TRIAL.left);
    var wasUsing = fp.isUsingItem();
    if (wasUsing) { var fin = fp.getItemInHand(Hand.MAIN_HAND).finishUsingItem(lv0(), fp); fp.setItemInHand(Hand.MAIN_HAND, fin); fp.stopUsingItem(); }
    out(TRIAL.id + " finish called by the script (ticking did not complete it): " + wasUsing);
    out(TRIAL.id + (TRIAL.full ? " [full hunger] " : " [hunger 8] ") + "after: health=" + fp.getHealth() + " food=" + fp.getFoodData().getFoodLevel() + " count=" + fp.getItemInHand(Hand.MAIN_HAND).getCount()
      + " isUsingItem=" + fp.isUsingItem());
    TRIAL = null;
  }
}
function lv0() { return server.overworld(); }
