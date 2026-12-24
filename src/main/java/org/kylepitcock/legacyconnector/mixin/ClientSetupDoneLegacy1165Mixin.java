package org.kylepitcock.legacyconnector.mixin;

import java.util.concurrent.Executor;
import net.neoforged.neoforge.client.loading.ClientModLoader;
import org.kylepitcock.legacyconnector.v1_20_1.ForgeSpriteLoaders1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The mods' setup (common and client) has run: NeoForge runs it in the first resource reload's preparation, beside the atlas loads. Forge 36 mods
 * register their custom sprite loaders in client setup; an atlas stitch that meets a texture naming a loader not registered yet waits for this
 * ({@link ForgeSpriteLoaders1201#clientSetupDone}). Marked also when the setup failed, so nothing waits for it.
 */
@Mixin(value = ClientModLoader.class, remap = false)
public abstract class ClientSetupDoneLegacy1165Mixin {
    @Inject(method = "startModLoading", at = @At("RETURN"), require = 0)
    private static void legacyconnector$setupDone(Executor syncExecutor, Executor parallelExecutor, CallbackInfo ci) {
        ForgeSpriteLoaders1201.clientSetupDone();
    }
}
