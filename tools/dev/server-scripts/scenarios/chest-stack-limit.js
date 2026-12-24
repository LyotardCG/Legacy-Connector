// Issue 683: the game's chests and container minecarts answer Container's default stack limit when no legacy coremod hook is listed.
// Run: LIBS="lib" tools/dev/run-server-script.sh chest-stack-limit 200 100   (no mods needed). Expect "chest=99 double=99 cart=99 stored=64".
if (tick == 5) {
  var out = function (s) { log.info("SERVERSCRIPT: " + s); };
  try {
    var BlockPos = Java.type("net.minecraft.core.BlockPos");
    var Blocks = Java.type("net.minecraft.world.level.block.Blocks");
    var Chest = Java.type("net.minecraft.world.level.block.entity.ChestBlockEntity");
    var Compound = Java.type("net.minecraft.world.CompoundContainer");
    var Cart = Java.type("net.minecraft.world.entity.vehicle.MinecartChest");
    var Stack = Java.type("net.minecraft.world.item.ItemStack");
    var Items = Java.type("net.minecraft.world.item.Items");
    var a = new Chest(new BlockPos(0, 0, 0), Blocks.CHEST.defaultBlockState());
    var b = new Chest(new BlockPos(1, 0, 0), Blocks.CHEST.defaultBlockState());
    var both = new Compound(a, b);
    var cart = new Cart(server.overworld(), 0.5, 100, 0.5);
    a.setItem(0, new Stack(Items.DIAMOND, 64));
    out("chest=" + a.getMaxStackSize() + " double=" + both.getMaxStackSize() + " cart=" + cart.getMaxStackSize()
        + " perStack=" + a.getMaxStackSize(new Stack(Items.DIAMOND)) + " stored=" + a.getItem(0).getCount());
  } catch (e) { out("FAILED " + e); }
}
