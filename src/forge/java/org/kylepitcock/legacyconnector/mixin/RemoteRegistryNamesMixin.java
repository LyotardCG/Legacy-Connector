package org.kylepitcock.legacyconnector.mixin;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.GameData;
import org.kylepitcock.legacyconnector.forge.compat.RegistryAliases;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Joining a server: legacy ids it named differently are matched before Forge compares the registries ({@link RegistryAliases#localNames}). */
@Mixin(value = GameData.class, remap = false)
public abstract class RemoteRegistryNamesMixin {
    @ModifyVariable(method = "injectSnapshot", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static Map<ResourceLocation, ForgeRegistry.Snapshot> legacyconnector$localNames(Map<ResourceLocation, ForgeRegistry.Snapshot> snapshot,
            Map<ResourceLocation, ForgeRegistry.Snapshot> same, boolean injectFrozenData, boolean isLocalWorld) {
        return isLocalWorld ? snapshot : RegistryAliases.localNames(snapshot);
    }
}
