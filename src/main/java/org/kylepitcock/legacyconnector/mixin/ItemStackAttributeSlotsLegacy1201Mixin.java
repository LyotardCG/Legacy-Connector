package org.kylepitcock.legacyconnector.mixin;

import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.AttributeSlots1201;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyAttributeSlots;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.16-1.20.1's {@code ItemStack.getAttributeModifiers(EquipmentSlot)}, put back so that legacy mods' injections into it have a target ({@code E} row of
 * {@code forward/1.20.1/mixin-targets.tsv}); applied before mods' mixins (priority). {@link AttributeSlots1201} asks it where NeoForge computes a stack's
 * modifiers and carries the injections' changes into {@code ItemAttributeModifierEvent}.
 */
@Mixin(value = ItemStack.class, priority = 100)
public abstract class ItemStackAttributeSlotsLegacy1201Mixin implements LegacyAttributeSlots {
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot) {
        return AttributeSlots1201.base((ItemStack) (Object) this, slot);
    }
}
