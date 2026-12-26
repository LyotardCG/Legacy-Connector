package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityDonkey;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityMule;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySkeletonHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityZombieHorse;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's horses that only extend the game's. */
public final class Horses1122 {
    private Horses1122() {}

    public static class Horse extends EntityHorse {
        public Horse(World world) {
            super(world);
        }

        public boolean mouthOpen() {
            return getHorseWatchableBoolean(64);
        }

        public SoundEvent ambient() {
            return getAmbientSound();
        }

        public int slots() {
            return horseChest.getSizeInventory();
        }

        public void put(int slot, legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
            horseChest.setInventorySlotContents(slot, stack);
        }

        public boolean blocked() {
            return isMovementBlocked();
        }
    }

    public static class Donkey extends EntityDonkey {
        public Donkey(World world) {
            super(world);
        }

        public int slots() {
            return getInventorySize();
        }
    }

    public static class Mule extends EntityMule {
        public Mule(World world) {
            super(world);
        }
    }

    public static class Llama extends EntityLlama {
        public Llama(World world) {
            super(world);
        }

        public int slots() {
            return getInventorySize();
        }
    }

    public static class Skeleton extends EntitySkeletonHorse {
        public Skeleton(World world) {
            super(world);
        }
    }

    public static class Zombie extends EntityZombieHorse {
        public Zombie(World world) {
            super(world);
        }
    }
}
