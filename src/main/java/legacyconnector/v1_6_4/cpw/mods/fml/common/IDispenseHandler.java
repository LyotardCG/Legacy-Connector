package legacyconnector.v1_6_4.cpw.mods.fml.common;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** The older form of {@link IDispenserHandler}, with the block position as doubles; FML wrapped it into the newer one. */
public interface IDispenseHandler {
    int dispense(double x, double y, double z, int xVelocity, int zVelocity, World world, ItemStack item, Random random, double entX, double entY, double entZ);
}
