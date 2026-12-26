package org.kylebeep.legacyconnector.mixin;

import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The attribute modifiers an effect was given in code, which 1.20.1's {@code getAttributeModifiers()} answered. */
@Mixin(MobEffect.class)
public interface MobEffectTemplatesAccess {
    @Accessor("attributeModifiers")
    Map<Holder<Attribute>, MobEffect.AttributeTemplate> legacyconnector$templates();
}
