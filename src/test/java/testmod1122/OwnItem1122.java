package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;

/** A mod's item entity: a subclass that keeps something of its own beside what the game's class saves, and notes which hooks ran. */
public class OwnItem1122 extends EntityItem {
    public int own;
    public final List<String> calls = new ArrayList<>();

    public OwnItem1122(ItemStack stack) {
        super(null, 1, 2, 3, stack);
    }

    @Override
    public void onUpdate() {
        calls.add("update"); // the game's own needs a world
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        calls.add("attack");
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        calls.add("write");
        super.writeEntityToNBT(tag);
        tag.setInteger("Own", own);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        calls.add("read");
        super.readEntityFromNBT(tag);
        own = tag.getInteger("Own");
    }
}
