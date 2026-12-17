package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Implemented (by the loader, {@code mc-bridges.tsv} row {@code mark:}/{@code self:}) by a mod item class that overrides 1.20.1's
 * {@code Item.getDefaultAttributeModifiers(EquipmentSlot)}: 1.21.1 never calls it, the layer reads the multimap through this interface
 * ({@link OverrideHooks1201#itemAttributes}).
 */
public interface LegacyAttributeSource {
    Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot);
}
