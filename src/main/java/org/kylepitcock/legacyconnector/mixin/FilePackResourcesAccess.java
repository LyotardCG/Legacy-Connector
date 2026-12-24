package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.packs.FilePackResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The shared zip access of a zip pack (SharedZipFileAccessAccess). */
@Mixin(FilePackResources.class)
public interface FilePackResourcesAccess {
    @Accessor("zipFileAccess") FilePackResources.SharedZipFileAccess legacyconnector$zipFileAccess();
}
