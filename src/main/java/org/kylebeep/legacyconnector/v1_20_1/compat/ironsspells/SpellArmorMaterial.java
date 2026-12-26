package org.kylebeep.legacyconnector.v1_20_1.compat.ironsspells;

import java.util.Map;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyArmorMaterial;

/** Stands in for {@code IronsExtendedArmorMaterial} of 1.20.1: an armour material that also names the attributes each piece gives. */
public interface SpellArmorMaterial extends LegacyArmorMaterial {
    Map<Attribute, AttributeModifier> getAdditionalAttributes();
}
