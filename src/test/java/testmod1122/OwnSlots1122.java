package testmod1122;

import java.util.EnumMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_12_2.net.minecraft.inventory.EntityEquipmentSlot;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's mob that keeps what it wears in a list of its own. */
public class OwnSlots1122 extends EntityCreature {
    public Map<EntityEquipmentSlot, ItemStack> worn = new EnumMap<>(EntityEquipmentSlot.class);

    public OwnSlots1122() {
        super((World) null);
    }

    @Override
    public ItemStack getItemStackFromSlot(EntityEquipmentSlot slot) {
        return worn.getOrDefault(slot, ItemStack.EMPTY);
    }

    @Override
    public void setItemStackToSlot(EntityEquipmentSlot slot, ItemStack stack) {
        worn.put(slot, stack);
    }
}
