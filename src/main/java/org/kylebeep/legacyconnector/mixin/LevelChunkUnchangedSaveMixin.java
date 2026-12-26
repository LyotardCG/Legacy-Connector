package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.chunk.LevelChunk;
import org.kylebeep.legacyconnector.core.UnchangedChunkSaves;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A chunk that is being unloaded is saved for mods of the versions whose game did that ({@link UnchangedChunkSaves#unloading}). */
@Mixin(LevelChunk.class)
public abstract class LevelChunkUnchangedSaveMixin {
    @Inject(method = "setLoaded", at = @At("HEAD"))
    private void legacyconnector$saveUnchanged(boolean loaded, CallbackInfo ci) {
        if (!loaded) UnchangedChunkSaves.unloading((LevelChunk) (Object) this);
    }
}
