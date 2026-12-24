// Thaumcraft 6 (#125): do the Arcane Workbench, Arcane Pedestal, Focal Manipulator, Research Table open their menu on a right click?
// Tick script of run-server-script.sh (LIBS=lib): places each block in chunk 0,0 and uses it with a real server player.
var BR = Java.type("net.minecraft.core.registries.BuiltInRegistries");
var BP = Java.type("net.minecraft.core.BlockPos");
var RL = Java.type("net.minecraft.resources.ResourceLocation");
var BHR = Java.type("net.minecraft.world.phys.BlockHitResult");
var Vec3 = Java.type("net.minecraft.world.phys.Vec3");
var Dir = Java.type("net.minecraft.core.Direction");
function out125(s) { log.info("P125: " + s); }
if (tick == 400) {
  try {
    var sp = realPlayer("tc6tester");
    var level = server.overworld();
    var names = ["arcane_workbench", "pedestal_arcane", "wand_workbench", "research_table", "pedestal_stone", "crucible", "infusion_matrix"];
    var x = 2;
    names.forEach(function (n) {
      try {
        var b = BR.BLOCK.get(RL.parse("thaumcraft:" + n));
        if (b == null || ("" + BR.BLOCK.getKey(b)) == "minecraft:air") { out125(n + ": no such block"); return; }
        var pos = new BP(x, 120, 2); x += 3;
        level.setBlock(pos, b.defaultBlockState(), 3);
        sp.teleportTo(level, pos.getX() + 0.5, 121, pos.getZ() + 3.5, java.util.Set.of(), 0, 0);
        var hit = new BHR(new Vec3(pos.getX() + 0.5, 121.0, pos.getZ() + 0.5), Dir.UP, pos, false);
        var before = "" + sp.containerMenu.getClass().getName();
        var IS = Java.type("net.minecraft.world.item.ItemStack"), Hand = Java.type("net.minecraft.world.InteractionHand");
        var res = sp.gameMode.useItemOn(sp, level, IS.EMPTY, Hand.MAIN_HAND, hit);
        var te = level.getBlockEntity(pos);
        out125(n + ": use=" + res + " menu " + before + " -> " + sp.containerMenu.getClass().getName() + " blockEntity " + (te == null ? "none" : te.getClass().getName()));
        sp.closeContainer();
      } catch (e) { out125(n + " EXC " + e); }
    });
  } catch (e) { out125("EXC " + e); }
}
