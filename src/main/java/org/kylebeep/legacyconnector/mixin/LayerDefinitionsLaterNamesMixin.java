package org.kylebeep.legacyconnector.mixin;

import com.google.common.collect.ImmutableMap;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.geom.LayerDefinitions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The game makes one boat and one chest boat model per {@code Boat.Type}, keyed by the type's name. A mod that added a type of its own to the enum ("mangrove",
 * by a mixin, before 1.19) adds it beside the game's type of the same name now: two equal models under one key, and the map refused to be built, which left the
 * client without any entity model. Only then the later entry of a key counts; a map without such a pair is built as ever.
 */
@Mixin(LayerDefinitions.class)
public class LayerDefinitionsLaterNamesMixin {
    @WrapOperation(method = "createRoots", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableMap$Builder;build()Lcom/google/common/collect/ImmutableMap;", remap = false))
    private static ImmutableMap<?, ?> legacyconnector$sameName(ImmutableMap.Builder<?, ?> builder, Operation<ImmutableMap<?, ?>> build) {
        try {
            return build.call(builder);
        } catch (IllegalArgumentException twoOfOneKey) {
            return builder.buildKeepingLast();
        }
    }
}
