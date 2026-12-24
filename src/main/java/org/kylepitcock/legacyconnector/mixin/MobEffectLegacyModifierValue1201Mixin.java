package org.kylepitcock.legacyconnector.mixin;

import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyEffectModifierValue;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge 1.20.1 asked {@code getAttributeModifierValue(amplifier, modifier)} for the amount of each attribute modifier of an effect at a level; an effect
 * class of a translated mod that overrides it ({@link LegacyEffectModifierValue}) gets its own amounts where 1.21.1 builds the modifiers from its
 * templates (the effect applied, and the amounts its tooltip lists). Every other effect keeps 1.21.1's templates.
 */
@Mixin(MobEffect.class)
public abstract class MobEffectLegacyModifierValue1201Mixin {
    @Shadow @Final private Map<Holder<Attribute>, MobEffect.AttributeTemplate> attributeModifiers;

    @Inject(method = "createModifiers", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$legacyModifierValues(int amplifier, BiConsumer<Holder<Attribute>, AttributeModifier> output, CallbackInfo ci) {
        if (!(this instanceof LegacyEffectModifierValue)) return;
        attributeModifiers.forEach((attribute, template) -> output.accept(attribute, LegacyEffectModifierValue.create(this, template, amplifier)));
        ci.cancel();
    }

    @Redirect(method = "addAttributeModifiers", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffect$AttributeTemplate;create(I)Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;"))
    private AttributeModifier legacyconnector$legacyModifierValue(MobEffect.AttributeTemplate template, int amplifier) {
        return LegacyEffectModifierValue.create(this, template, amplifier);
    }
}
