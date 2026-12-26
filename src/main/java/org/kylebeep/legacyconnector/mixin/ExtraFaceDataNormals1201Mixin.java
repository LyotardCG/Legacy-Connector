package org.kylebeep.legacyconnector.mixin;

import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.neoforged.neoforge.client.model.ExtraFaceData;
import org.kylebeep.legacyconnector.v1_20_1.client.FaceNormals1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps Forge 1.20.1's {@code calculate_normals} of a model face, which 1.21.1 no longer reads ({@link FaceNormals1201}). */
@Mixin(value = ExtraFaceData.class, remap = false)
public abstract class ExtraFaceDataNormals1201Mixin {
    @ModifyReturnValue(method = "read", at = @At("RETURN"))
    private static ExtraFaceData legacyconnector$calculatedNormals(ExtraFaceData data, JsonElement json, ExtraFaceData fallback) {
        FaceNormals1201.read(json, data);
        return data;
    }
}
