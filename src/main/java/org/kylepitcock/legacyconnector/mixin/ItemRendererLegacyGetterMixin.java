package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Client1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The renderer of a built-in model item comes from the item's {@code getItemStackTileEntityRenderer()} ({@link LegacyItemStackRendererMixin}), as in
 * Forge 36's {@code ItemRenderer.render}: a Forge 1.16 mod's mixin of that method gives its items their renderer. Without one the method answers what
 * the item's client extensions answer, so the draw is unchanged.
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererLegacyGetterMixin {
    @WrapOperation(method = "render", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/extensions/common/IClientItemExtensions;getCustomRenderer()Lnet/minecraft/client/renderer/BlockEntityWithoutLevelRenderer;"))
    private BlockEntityWithoutLevelRenderer legacyconnector$legacyGetter(IClientItemExtensions extensions, Operation<BlockEntityWithoutLevelRenderer> original,
            @Local(argsOnly = true) ItemStack stack) {
        BlockEntityWithoutLevelRenderer legacy = Client1165.drawRenderer(stack.getItem());
        return legacy != null ? legacy : original.call(extensions);
    }
}
