package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemRecord;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Music discs of a mod. */
public final class Discs1710 {
    private Discs1710() {}

    public static class Plain extends ItemRecord {
        public Plain(String name) {
            super(name);
        }
    }

    /** Plays its songs with its own code. */
    public static class Own extends ItemRecord {
        public Own(String name) {
            super(name);
        }

        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
            return true;
        }
    }
}
