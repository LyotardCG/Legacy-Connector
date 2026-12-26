package modtest.v1_7_10;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityMinecartEmpty;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.IMob;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.util.MovingObjectPosition;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Entities as a mod declares them (outside the layer's packages, where overrides are looked for). */
public final class PickedEntities {
    private PickedEntities() {}

    public static class Plain extends Entity {
        public Plain() {
            super((World) null);
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {}
    }

    public static class Monster extends Plain implements IMob {}

    public static class Picked extends Plain {
        @Override
        public ItemStack getPickedResult(MovingObjectPosition target) {
            return null;
        }
    }

    /** Inherits the answer from another class of the mod. */
    public static class PickedChild extends Picked {}

    public static class PlainCart extends EntityMinecartEmpty {
        public PlainCart() {
            super((World) null);
        }
    }

    public static class ItemCart extends PlainCart {
        @Override
        public ItemStack getCartItem() {
            return null;
        }
    }

    /** Has a method of that name, but is no minecart. */
    public static class NoCart extends Plain {
        public ItemStack getCartItem() {
            return null;
        }
    }
}
