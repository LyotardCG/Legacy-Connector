package modtest.v1_6_4;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_6_4.net.minecraft.src.BaseMod;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.IInventory;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** ModLoader mods with the hooks ModLoader called from the patched game. */
public final class PickupMods {
    private PickupMods() {}

    public static class Quiet extends BaseMod {
        @Override
        public String getVersion() {
            return "1";
        }

        @Override
        public void load() {}
    }

    /** Looks at what it is given. */
    public static class Counting extends Quiet {
        public final List<String> seen = new ArrayList<>();

        @Override
        public void onItemPickup(EntityPlayer player, ItemStack item) {
            seen.add("pickup " + (item == null));
        }

        @Override
        public void takenFromCrafting(EntityPlayer player, ItemStack item, IInventory matrix) {
            seen.add("crafted");
        }

        @Override
        public void takenFromFurnace(EntityPlayer player, ItemStack item) {
            seen.add("smelted");
        }

        @Override
        public boolean dispenseEntity(World world, double x, double y, double z, int xVel, int zVel, ItemStack item) {
            seen.add("dispense " + x + " " + xVel + " " + item.mcc$count());
            return xVel == 1;
        }
    }

    /** Only learns that something came in. */
    public static class Sorting extends Quiet {
        public int pending;

        @Override
        public void onItemPickup(EntityPlayer player, ItemStack item) {
            pending++;
        }
    }
}
