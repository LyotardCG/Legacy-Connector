package org.kylepitcock.legacyconnector.mixin;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.math.Transformation;
import java.lang.reflect.Type;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.neoforged.neoforge.client.model.ExtendedBlockModelDeserializer;
import org.kylepitcock.legacyconnector.v1_16_5.client.model.PerspectiveTransforms1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge 36-40's per display context {@code "transform"} of a model file ({@link PerspectiveTransforms1165}), which NeoForge refuses. */
@Mixin(value = ExtendedBlockModelDeserializer.class, remap = false)
public abstract class PerspectiveTransformMixin {
    @WrapOperation(method = "deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lnet/minecraft/client/renderer/block/model/BlockModel;",
            require = 0, at = @At(value = "INVOKE",
            target = "Lcom/google/gson/JsonDeserializationContext;deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;)Ljava/lang/Object;"))
    private Object legacyconnector$perspectiveTransform(JsonDeserializationContext context, JsonElement value, Type type, Operation<Object> original,
            @Local BlockModel model) {
        if (type != Transformation.class) return original.call(context, value, type);
        return PerspectiveTransforms1165.read(value, model, (json, ctx) -> (Transformation) original.call(ctx, json, type), context);
    }
}
