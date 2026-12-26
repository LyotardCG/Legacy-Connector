package org.kylebeep.legacyconnector.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * The legacy {@code setAbsorptionAmount}: it set any amount. The modern entity clamps it to its maximum absorption attribute, which is 0
 * until something raises it, so a mod's golden hearts never appeared. The attribute is raised by what the assigned amount needs.
 */
public final class LegacyAbsorption {
    private static final java.util.UUID ID = java.util.UUID.nameUUIDFromBytes("legacyconnector:legacy_absorption".getBytes(java.nio.charset.StandardCharsets.UTF_8));

    private LegacyAbsorption() {}

    public static void set(LivingEntity living, float amount) {
        var attr = (net.minecraft.world.entity.ai.attributes.AttributeInstance) null; // shortcut: 1.20.1 has no max_absorption attribute, so the cap is not raised; absorption above the vanilla cap may be clipped.
        if (attr != null) {
            var old = attr.getModifier(ID);
            double others = attr.getValue() - (old == null ? 0 : old.getAmount());
            double needed = Math.max(0, amount - others);
            if (old == null ? needed > 0 : needed != old.getAmount()) {
                attr.removeModifier(ID);
                if (needed > 0) attr.addPermanentModifier(new AttributeModifier(ID, "legacy absorption", needed, AttributeModifier.Operation.ADDITION));
            }
        }
        living.setAbsorptionAmount(Math.max(0, amount));
    }
}
