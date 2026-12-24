package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.packs.repository.Pack;
import net.neoforged.neoforge.resource.ResourcePackLoader;
import net.neoforged.neoforgespi.language.IModFileInfo;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyModPacks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The packs of hosted Forge mods' own files are opened through Forge's {@code createPackForMod} again ({@link LegacyModPacks1201}), so injections of
 * legacy mods into that method apply to the packs the game reads. Other mod files keep NeoForge's supplier.
 */
@Mixin(value = ResourcePackLoader.class, priority = 100)
public abstract class ResourcePackLoaderLegacy1201Mixin {
    @Inject(method = "createPackForMod", at = @At("RETURN"), cancellable = true)
    private static void legacyconnector$forgePack(IModFileInfo mf, CallbackInfoReturnable<Pack.ResourcesSupplier> cir) {
        Pack.ResourcesSupplier own = LegacyModPacks1201.forMod(mf, cir.getReturnValue());
        if (own != cir.getReturnValue()) cir.setReturnValue(own);
    }
}
