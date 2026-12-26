package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.client.resources.server.PackReloadConfig;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylebeep.legacyconnector.v1_19_2.migrate.ProbeClientGaps1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.ServerPack1192;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DownloadedPackSource.class)
public abstract class DownloadedPackSourceLegacy1192Mixin {
    @Shadow
    @Final
    Minecraft minecraft;
    @Shadow
    private PackSource packType;

    /** Before the packs become the source of the reload, so that a hook can refuse one; null when the game itself could not read them. */
    @ModifyReturnValue(method = "loadRequestedPacks", at = @At("RETURN"), require = 0)
    private List<Pack> legacyconnector$setServerPack(List<Pack> packs, @Local(argsOnly = true) List<PackReloadConfig.IdAndPath> paths) {
        if (packs == null) return null;
        // the class must be prepared before the question is final
        ProbeClientGaps1192.clientPackSource(this.minecraft);
        if (LegacyHookTargets.hooked("net/minecraft/client/resources/ClientPackSource", "setServerPack",
                "(Ljava/io/File;Lnet/minecraft/server/packs/repository/PackSource;)Ljava/util/concurrent/CompletableFuture;"))
            return ServerPack1192.use(this.minecraft, paths, packs, this.packType);
        return packs;
    }

    @Inject(method = {"onReloadSuccess", "onRecoveryFailure"}, at = @At("RETURN"), require = 0)
    private void legacyconnector$reloaded(CallbackInfo ci) {
        ServerPack1192.reloaded();
    }
}
