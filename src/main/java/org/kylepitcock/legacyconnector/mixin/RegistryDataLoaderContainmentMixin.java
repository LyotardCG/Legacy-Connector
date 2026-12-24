package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.google.gson.JsonElement;
import com.mojang.serialization.Decoder;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.DataContainment1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * One data pack registry entry of a translated 1.20.1 mod that does not decode must not fail the whole registry load (1.21.1 does: no world can be
 * created, or it opens in safe mode). See {@link DataContainment1201}: the entry is left out, and when others reference it they are left out too and
 * the load runs again (bounded). Packs that are not translated 1.20.1 mods keep the vanilla behaviour.
 */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderContainmentMixin {
    @WrapOperation(method = "loadContentsFromManager", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/RegistryDataLoader;loadElementFromResource(Lnet/minecraft/core/WritableRegistry;Lcom/mojang/serialization/Decoder;Lnet/minecraft/resources/RegistryOps;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/server/packs/resources/Resource;Lnet/minecraft/core/RegistrationInfo;)V"))
    private static <E> void legacyconnector$containElement(WritableRegistry<E> registry, Decoder<E> codec, RegistryOps<JsonElement> ops, ResourceKey<E> key,
                                                           Resource resource, RegistrationInfo info, Operation<Void> original) {
        if (DataContainment1201.dropped(key) && DataContainment1201.legacyPack(resource.sourcePackId())) return;
        try {
            original.call(registry, codec, ops, key, resource, info);
        } catch (Exception e) {
            if (!DataContainment1201.drop(key, resource, e)) throw e;
        }
    }

    @Inject(method = "logErrors", at = @At("HEAD"), require = 0)
    private static void legacyconnector$rememberErrors(Map<ResourceKey<?>, Exception> errors, CallbackInfo ci) {
        DataContainment1201.LAST_ERRORS.set(errors);
    }

    @WrapMethod(method = "load(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/core/RegistryAccess;Ljava/util/List;)Lnet/minecraft/core/RegistryAccess$Frozen;", require = 0)
    private static RegistryAccess.Frozen legacyconnector$retryWithoutBrokenLegacyEntries(ResourceManager rm, RegistryAccess access,
                                                                                         List<RegistryDataLoader.RegistryData<?>> data, Operation<RegistryAccess.Frozen> original) {
        // 1.16 generators built while the dimensions decode take their noise settings from these (Generators1165.worldRegistries)
        org.kylepitcock.legacyconnector.v1_16_5.world.Generators1165.registriesLoading(access);
        for (int attempt = 0; ; attempt++) {
            try {
                RegistryAccess.Frozen loaded = original.call(rm, access, data);
                DataContainment1201.countUnresolvedOptionalTagEntries(rm, loaded, data);
                return loaded;
            } catch (IllegalStateException e) {
                if (attempt >= 5 || !DataContainment1201.prepareRetry(rm, data)) throw e;
            }
        }
    }
}
