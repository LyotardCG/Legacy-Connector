package org.kylepitcock.legacyconnector.mixin;

import java.nio.file.Path;
import net.minecraft.server.packs.repository.Pack;
import org.kylepitcock.legacyconnector.mixinplugin.LegacyMixinPlugin;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.FolderPackResources1165;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.LegacyFolderPacks1182;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Up to 1.19.2 a resource or data pack folder was read by {@code FolderPackResources}, the layer's {@link FolderPackResources1165} now. When a legacy
 * mixin applied to that class ({@link LegacyMixinPlugin#LEGACY_FOLDER_PACK}: a library serving a pack's overrides folder), the folders the game
 * finds in its pack folders open as it ({@link LegacyFolderPacks1182}); without one they open as 1.21.1's path packs.
 */
@Mixin(targets = "net.minecraft.server.packs.repository.FolderRepositorySource$FolderPackDetector")
public abstract class FolderPacksLegacy1182Mixin {
    @Inject(method = "createDirectoryPack(Ljava/nio/file/Path;)Lnet/minecraft/server/packs/repository/Pack$ResourcesSupplier;", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$legacyFolder(Path path, CallbackInfoReturnable<Pack.ResourcesSupplier> cir) {
        // the class literal loads the stand-in, so a legacy mixin of it has applied (and set the property) before it is read
        if (FolderPackResources1165.class != null && Boolean.getBoolean(LegacyMixinPlugin.LEGACY_FOLDER_PACK) && cir.getReturnValue() != null)
            cir.setReturnValue(new LegacyFolderPacks1182(path, cir.getReturnValue()));
    }
}
