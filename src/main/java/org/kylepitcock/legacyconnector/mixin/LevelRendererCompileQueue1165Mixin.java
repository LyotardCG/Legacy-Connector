package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.RenderChunks1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.16's {@code WorldRenderer.chunksToCompile} ({@link RenderChunks1165#chunksToCompile}): after 1.21.1 compiled the dirty sections it draws, the
 * sections a legacy mod queued there are compiled too. One map lookup per frame while no mod queued any.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererCompileQueue1165Mixin {
    @Shadow
    private ClientLevel level;

    @Shadow
    private SectionRenderDispatcher sectionRenderDispatcher;

    @Inject(method = "compileSections", at = @At("TAIL"), require = 0)
    private void legacyconnector$compileQueued(Camera camera, CallbackInfo ci) {
        RenderChunks1165.compileQueued((LevelRenderer) (Object) this, sectionRenderDispatcher, level);
    }
}
