package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's mob that sets its own gear drop chances and may show an item it does not have. */
public class Guard1710 extends EntityCreature {
    /** Not null: shown in the hand, whatever is really there. */
    public ItemStack shown;

    public Guard1710() {
        super((World) null);
        equipmentDropChances[4] = 0.0F;
    }

    @Override
    public ItemStack getHeldItem() {
        return shown != null ? shown : super.getHeldItem();
    }

    public float[] chances() {
        return equipmentDropChances;
    }
}
