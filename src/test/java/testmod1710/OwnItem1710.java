package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's item entity, as most are: a subclass that keeps something of its own beside what the game's class saves. */
public class OwnItem1710 extends EntityItem {
    public int own;

    public OwnItem1710(World world) {
        super(world);
    }

    public OwnItem1710(ItemStack stack) {
        super(null, 1, 2, 3, stack);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Own", own);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        own = tag.getInteger("Own");
    }

    /** Notes which hooks ran. */
    public static class Counting extends OwnItem1710 {
        public final java.util.List<String> calls = new java.util.ArrayList<>();

        public Counting(ItemStack stack) {
            super(stack);
        }

        @Override
        public void onUpdate() {
            calls.add("update"); // the game's own needs a world
        }

        @Override
        public boolean attackEntityFrom(legacyconnector.v1_7_10.net.minecraft.util.DamageSource source, float amount) {
            calls.add("attack");
            return super.attackEntityFrom(source, amount);
        }

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {
            calls.add("write");
            super.writeEntityToNBT(tag);
        }

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {
            calls.add("read");
            super.readEntityFromNBT(tag);
        }
    }

    /** A mod that keeps the stack itself, after the game's class did (or did not). */
    public static class Keeper extends OwnItem1710 {
        public Keeper(ItemStack stack) {
            super(stack);
        }

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {
            super.writeEntityToNBT(tag);
            tag.setTag("Kept", getEntityItem().writeToNBT(new NBTTagCompound()));
        }

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {
            super.readEntityFromNBT(tag);
            setEntityItemStack(ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Kept")));
        }
    }
}
