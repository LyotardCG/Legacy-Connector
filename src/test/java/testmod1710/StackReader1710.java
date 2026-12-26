package testmod1710;

import java.util.function.Function;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;

/** A mod that reads a stack from a tag. */
public class StackReader1710 implements Function<NBTTagCompound, ItemStack> {
    @Override
    public ItemStack apply(NBTTagCompound tag) {
        return ItemStack.loadItemStackFromNBT(tag);
    }
}
