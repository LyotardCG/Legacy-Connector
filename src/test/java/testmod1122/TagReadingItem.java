package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;

/** An item that is told when a stack of it is read, and renames a key of the tag it is given. */
public class TagReadingItem extends Item {
    public int asked;

    @Override
    public boolean updateItemStackNBT(NBTTagCompound nbt) {
        asked++;
        nbt.setInteger("now", nbt.getInteger("before"));
        return true;
    }
}
