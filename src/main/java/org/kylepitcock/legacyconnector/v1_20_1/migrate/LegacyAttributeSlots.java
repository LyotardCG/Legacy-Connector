package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * 1.16-1.20.1's {@code ItemStack.getAttributeModifiers(slot)}, which the layer's {@code ItemStackAttributeSlotsLegacy1201Mixin} puts back on
 * {@code ItemStack} (an {@code E} row of {@code mixin-targets.tsv}): legacy mods' injections into it apply there, and {@link AttributeSlots1201}
 * carries what they change into NeoForge's {@code ItemAttributeModifierEvent}.
 */
public interface LegacyAttributeSlots {
    Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot);
}
