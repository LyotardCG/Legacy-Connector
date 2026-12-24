package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A client level's random answers legacy (Forge 1.16.5-1.20.1) game event handlers that NeoForge runs off the main thread with a random of their own
 * thread ({@code OffThreadRandom}); everyone else gets the level's random unchanged. Only with such legacy mods loaded.
 */
@Mixin(Level.class)
public abstract class LevelLegacyOffThreadRandomMixin {
    @Shadow
    @Final
    @Mutable
    public RandomSource random;

    @Shadow
    @Final
    public boolean isClientSide;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void legacyconnector$offThreadRandom(CallbackInfo ci) {
        if (!isClientSide || random instanceof org.kylepitcock.legacyconnector.v1_20_1.OffThreadRandom
                || org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.modIds().isEmpty()) return;
        random = new org.kylepitcock.legacyconnector.v1_20_1.OffThreadRandom(random, Thread.currentThread());
    }
}
