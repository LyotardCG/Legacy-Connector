package legacyconnector.v1_6_4.cpw.mods.fml.common;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** FML 1.3.2 and 1.4.7: a mod's say in what a dispenser does with an item; registered with {@code GameRegistry.registerDispenserHandler} (see {@code Dispense164}). */
public interface IDispenserHandler {
    /** -1: not this handler's item; 0: drop one item as usual; 1: done, one item is used up. */
    int dispense(int x, int y, int z, int xVelocity, int zVelocity, World world, ItemStack item, Random random, double entX, double entY, double entZ);
}
