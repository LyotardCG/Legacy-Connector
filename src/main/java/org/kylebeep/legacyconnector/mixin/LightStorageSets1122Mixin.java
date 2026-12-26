package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import org.kylebeep.legacyconnector.v1_12_2.client.LightSets1122;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.12.2 world listeners hear of every block whose light the client worked out anew ({@link LightSets1122}); one field read while none is registered. */
@Mixin(LayerLightSectionStorage.class)
public abstract class LightStorageSets1122Mixin {
    @Shadow
    @Final
    protected LightChunkGetter chunkSource;

    @Inject(method = "setStoredLevel(JI)V", at = @At("TAIL"))
    private void legacyconnector$lightSet1122(long pos, int light, CallbackInfo ci) {
        if (LightSets1122.listening) LightSets1122.set(chunkSource.getLevel(), pos);
    }
}
