package org.kylepitcock.legacyconnector.mixin;

import java.io.File;
import java.util.zip.ZipFile;
import net.minecraft.server.packs.FilePackResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * 1.20.1's {@code FilePackResources} opened its zip itself ({@code getOrCreateZipFile()}, the {@code file} field); 1.21.1 shares one
 * {@code SharedZipFileAccess} between a pack and its overlays. Legacy mixins that shadow those members reach them here
 * (FilePackResourcesLegacy1201Mixin, MixinTargetCompat.filePackFile).
 */
@Mixin(FilePackResources.SharedZipFileAccess.class)
public interface SharedZipFileAccessAccess {
    @Invoker("getOrCreateZipFile") ZipFile legacyconnector$zipFile();

    @Accessor("file") File legacyconnector$file();
}
