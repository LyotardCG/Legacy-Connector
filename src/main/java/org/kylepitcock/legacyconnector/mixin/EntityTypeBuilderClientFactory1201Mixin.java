package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.entity.EntityType;
import org.kylepitcock.legacyconnector.v1_20_1.ClientSpawnFactories1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A Forge mod's custom client factory ({@code setCustomClientFactory}, recorded per builder) belongs to the type the builder makes, as Forge's builder passed
 * it into the type. Builders without one are not touched.
 */
@Mixin(EntityType.Builder.class)
public abstract class EntityTypeBuilderClientFactory1201Mixin {
    @Inject(method = "build", at = @At("RETURN"))
    private void lc$clientFactory(String key, CallbackInfoReturnable<EntityType<?>> cir) {
        ClientSpawnFactories1201.built((EntityType.Builder<?>) (Object) this, cir.getReturnValue());
    }
}
