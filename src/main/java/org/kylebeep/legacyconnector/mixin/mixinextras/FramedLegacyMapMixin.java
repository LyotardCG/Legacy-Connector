package org.kylebeep.legacyconnector.mixin.mixinextras;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Maps1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The wide frame around a 1.12.2 mod's map (its picture is drawn by {@code MapDrawing1122.inFrame}). */
@Mixin(ItemFrameRenderer.class)
public abstract class FramedLegacyMapMixin {
    @Definition(id = "map", type = MapItem.class)
    @Expression("? instanceof map")
    @ModifyExpressionValue(method = "getFrameModelResourceLoc", at = @At("MIXINEXTRAS:EXPRESSION"), require = 0)
    private boolean legacyconnector$mapFrame(boolean map, @Local(argsOnly = true) ItemStack stack) {
        return map || Maps1122.mapItem(stack) != null;
    }
}
