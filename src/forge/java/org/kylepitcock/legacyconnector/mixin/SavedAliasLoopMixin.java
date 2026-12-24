package org.kylepitcock.legacyconnector.mixin;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.GameData;
import net.minecraftforge.registries.IdMappingEvent;
import net.minecraftforge.registries.RegistryManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A world keeps the aliases it was saved with. When an update turns a rename around (saved {@code carminite -> item.carminite}, now
 * {@code item.carminite -> carminite}) both together are a loop, which Forge 1.20.1's lookup follows forever. A saved alias whose source this
 * version resolves by itself (an entry, or an alias of its own) is dropped.
 */
@Mixin(value = GameData.class, remap = false)
public abstract class SavedAliasLoopMixin {
    @Inject(method = "loadPersistentDataToStagingRegistry", at = @At("HEAD"))
    private static void legacyconnector$dropStaleAliases(RegistryManager pool, RegistryManager to, Map<ResourceLocation, IdMappingEvent.IdRemapping> remaps,
            Object2IntMap<ResourceLocation> missing, ResourceLocation name, ForgeRegistry.Snapshot snap, CallbackInfo ci) {
        ForgeRegistry<?> active = pool.getRegistry(name);
        if (active != null) snap.aliases.keySet().removeIf(active::containsKey);
    }
}
