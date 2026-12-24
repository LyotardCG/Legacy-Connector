package org.kylepitcock.legacyconnector.mixin.compat;

import org.kylepitcock.legacyconnector.client.SecondWorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PACK COMPAT (Sodium 0.8, mod id "sodium"; not legacy code): Sodium replaces the level renderer's dirty-marking methods
 * ({@code setSectionDirty}, {@code setBlockDirty}, {@code setBlocksDirty}, {@code setSectionDirtyWithNeighbors}); all of them end in
 * {@code SodiumWorldRenderer.scheduleRebuildForChunk}. Every section marked there reaches legacy renderers with render chunks of their own
 * ({@link SecondWorldView#sectionDirty}), as {@code LevelRendererSecondViewMixin} passes the vanilla ones. Does nothing without Sodium.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public abstract class SodiumSectionDirtyMixin {
    @Inject(method = "scheduleRebuildForChunk(IIIZ)V", at = @At("TAIL"), remap = false, require = 0)
    private void legacyconnector$sectionDirtySodium(int x, int y, int z, boolean important, CallbackInfo ci) {
        SecondWorldView.sectionDirty(x, y, z, important, true);
    }
}
