package org.kylepitcock.legacyconnector.v1_18_2.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Forge 37 to 40's {@code IItemRenderProperties.getArmorModel(entity, stack, slot, default)}, which answered null for "use the default model"
 * (Forge 41: {@code getHumanoidArmorModel}, which answers the default itself; NeoForge copies the default's pose onto whatever it gets, so a null
 * would fail there). A mod class overriding the old method implements this interface (stage B mc-bridges.tsv, {@code self:} row) and gets
 * {@code getHumanoidArmorModel}, which is {@link ArmorModels1182#humanoid}.
 */
public interface LegacyArmorModel1182 {
    HumanoidModel<?> getArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original);
}
