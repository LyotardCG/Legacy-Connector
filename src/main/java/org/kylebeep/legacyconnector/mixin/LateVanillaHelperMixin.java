package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.resources.ResourceKey;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LateRegistration1201;
import org.spongepowered.asm.mixin.Mixin;

/** A legacy mod's late registration through a vanilla static helper ({@code StructurePieceType.setPieceId}, ...): see {@link LateRegistration1201}. */
@Mixin(MappedRegistry.class)
public abstract class LateVanillaHelperMixin<T> {
    @WrapMethod(method = "register(Lnet/minecraft/resources/ResourceKey;Ljava/lang/Object;Lnet/minecraft/core/RegistrationInfo;)Lnet/minecraft/core/Holder$Reference;",
            require = 0)
    @SuppressWarnings("unchecked")
    private Holder.Reference<T> legacyconnector$openForLegacyHelper(ResourceKey<T> key, T value, RegistrationInfo info, Operation<Holder.Reference<T>> original) {
        return LateRegistration1201.register((MappedRegistry<T>) (Object) this, key, () -> original.call(key, value, info));
    }
}
