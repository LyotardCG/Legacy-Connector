package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesCollision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook site (generic, {@code CoremodSitesCollision.PLACE_ALLOWED}): 1.7.10 coremods asked in {@code ItemBlock.onItemUse}, where the game would
 * place, whether the block may go there (a box of another block reaching into the space keeps it out). The modern placement is
 * {@code BlockItem.place}; the hooks are asked right before {@code placeBlock}, and a refusal fails the placement. A no-op without such hooks.
 */
@CoremodHook
@Mixin(BlockItem.class)
public abstract class BlockItemPlaceHookMixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/BlockItem;placeBlock(Lnet/minecraft/world/item/context/BlockPlaceContext;Lnet/minecraft/world/level/block/state/BlockState;)Z"),
            require = 0)
    private boolean legacyconnector$coremodPlaceAllowed(BlockItem self, BlockPlaceContext context, BlockState state, Operation<Boolean> original) {
        if (CoremodSitesCollision.PLACE_ALLOWED.listed() && !CoremodSitesCollision.placeAllowed(context, state)) return false;
        return original.call(self, context, state);
    }
}
