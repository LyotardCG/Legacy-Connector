package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.kylebeep.legacyconnector.core.worldgen.LegacyStructureNames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The structure's name inside its saved start: see {@link StructureOldNamesMixin}. */
@Mixin(StructureStart.class)
public abstract class StructureStartOldNamesMixin {
    @ModifyExpressionValue(method = "loadStaticStart", at = @At(value = "NEW", target = "(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"))
    private static ResourceLocation legacyconnector$structureNow(ResourceLocation saved) {
        return LegacyStructureNames.current(saved);
    }
}
