package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.resources.model.ModelBakery;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.ModelBakeryCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Models that 1.20.1 code put into {@code ModelBakery.unbakedCache} under a model location become the models those locations bake, once the bakery has
 * loaded everything ({@link ModelBakeryCompat#promoteLegacyLocations}).
 */
@Mixin(ModelBakery.class)
public abstract class ModelBakeryLegacyLocationsMixin {
    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void legacyconnector$promoteLegacyLocations(CallbackInfo ci) {
        ModelBakeryCompat.promoteLegacyLocations((ModelBakery) (Object) this);
    }
}
