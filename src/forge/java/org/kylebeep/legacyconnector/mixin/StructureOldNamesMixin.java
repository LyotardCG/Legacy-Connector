package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.kylebeep.legacyconnector.core.worldgen.LegacyStructureNames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Chunks saved before 0.6.3 name old mods' structures {@code legacy/<name>}: read as the names they have now (Forge has no aliases in this registry). */
@Mixin(ChunkSerializer.class)
public abstract class StructureOldNamesMixin {
    @ModifyExpressionValue(method = {"unpackStructureStart", "unpackStructureReferences"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/resources/ResourceLocation;tryParse(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"))
    private static ResourceLocation legacyconnector$structureNow(ResourceLocation saved) {
        return saved == null ? null : LegacyStructureNames.current(saved);
    }
}
