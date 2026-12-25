package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.kylepitcock.legacyconnector.core.UncappedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** 1.7.10 mobs' maximum health and attack damage had no upper limit (OreSpawn's The King: 7000 health; modern stops at 1024). */
@Mixin(AttributeInstance.class)
public abstract class AttributeInstanceUncappedMixin implements UncappedAttribute {
    @Shadow protected abstract void setDirty();

    @Unique private boolean legacyconnector$uncapped;

    @Override
    public void legacyconnector$uncap() {
        if (legacyconnector$uncapped) return;
        legacyconnector$uncapped = true;
        setDirty();
    }

    @WrapOperation(method = "calculateValue", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/attributes/Attribute;sanitizeValue(D)D"))
    private double legacyconnector$noUpperLimit(Attribute attribute, double value, Operation<Double> original) {
        double limited = original.call(attribute, value);
        return legacyconnector$uncapped && value > limited ? value : limited;
    }
}
