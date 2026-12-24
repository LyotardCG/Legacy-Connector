package org.kylepitcock.legacyconnector.v1_18_2.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * The helpers of {@link LegacyArmorModel1182} (stage B rows). They live in a class: the rows' generated calls are plain {@code invokestatic}s of a class
 * method, which the JVM refuses for a static method of an interface (IncompatibleClassChangeError, "must be InterfaceMethodref").
 */
public final class ArmorModels1182 {
    private ArmorModels1182() {}

    /** The bridged {@code getHumanoidArmorModel}: the mod's model, or the default one where the mod answered null. */
    public static HumanoidModel<?> humanoid(Object self, LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        HumanoidModel<?> model = ((LegacyArmorModel1182) self).getArmorModel(entity, stack, slot, original);
        return model != null ? model : original;
    }

    /** A call of the old method on any client extensions (the default answers null in Forge 40, so the call keeps null for "no replacement"). */
    public static HumanoidModel<?> call(IClientItemExtensions ext, LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        if (ext instanceof LegacyArmorModel1182 legacy) return legacy.getArmorModel(entity, stack, slot, original);
        HumanoidModel<?> model = ext.getHumanoidArmorModel(entity, stack, slot, original);
        return model == original ? null : model;
    }
}
