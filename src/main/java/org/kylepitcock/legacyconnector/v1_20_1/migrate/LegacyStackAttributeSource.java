package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

/** Implemented by translated items that override Forge 1.20.1's stack-sensitive attribute hook. */
public interface LegacyStackAttributeSource {
    Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack);
}