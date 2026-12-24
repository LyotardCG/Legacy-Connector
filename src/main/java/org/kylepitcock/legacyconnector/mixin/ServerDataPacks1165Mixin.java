package org.kylepitcock.legacyconnector.mixin;

import java.util.List;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.ServerResources1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The data packs of a server data load (the world's start through {@code WorldLoader.PackConfig}, and {@code /reload}) as they enter the game's
 * resource manager: where 1.16 built its {@code DataPackRegistries} and handed it the packs. Legacy mixins into that class (now the stand-in
 * {@link ServerResources1165}) run there, and the packs they answer are the ones loaded ({@link ServerResources1165#serverDataPacks}).
 */
@Mixin(MultiPackResourceManager.class)
public abstract class ServerDataPacks1165Mixin {
    @ModifyVariable(method = "<init>(Lnet/minecraft/server/packs/PackType;Ljava/util/List;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static List<PackResources> legacyconnector$serverDataPacks(List<PackResources> packs, PackType type, List<PackResources> original) {
        return type == PackType.SERVER_DATA ? ServerResources1165.serverDataPacks(packs) : packs;
    }
}
