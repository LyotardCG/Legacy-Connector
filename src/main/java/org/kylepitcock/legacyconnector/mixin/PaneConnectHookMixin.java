package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesMobs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coremod hook sites (generic, {@code CoremodSitesMobs.PANE_CONNECTS} and {@code PANE_CONNECTS_AT}): 1.7.10 coremods took over
 * {@code BlockPane.canPaneConnectToBlock} (the block alone) or Forge's {@code canPaneConnectTo} (the neighbour's position and side). The first's place is
 * the end of {@code IronBarsBlock.attachsTo} (panes and bars); the second's are the {@code attachsTo} calls of placement (north, south, west, east, in
 * that order) and of a neighbour's update, where the position and side are known. Hooks can only add connections. A no-op without such a hook.
 */
@CoremodHook
@Mixin(IronBarsBlock.class)
public abstract class PaneConnectHookMixin {
    @Inject(method = "attachsTo", at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$coremodPaneConnects(BlockState other, boolean solidSide, CallbackInfoReturnable<Boolean> cir) {
        if (!CoremodSitesMobs.PANE_CONNECTS.listed() || cir.getReturnValueZ()) return;
        if (CoremodSitesMobs.paneConnects(((IronBarsBlock) (Object) this).defaultBlockState(), other)) cir.setReturnValue(true);
    }

    @WrapOperation(method = "getStateForPlacement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/IronBarsBlock;attachsTo(Lnet/minecraft/world/level/block/state/BlockState;Z)Z", ordinal = 0), require = 0)
    private boolean legacyconnector$coremodPaneNorth(IronBarsBlock self, BlockState other, boolean solid, Operation<Boolean> original,
            @Local(argsOnly = true) BlockPlaceContext context) {
        return legacyconnector$placed(self, other, solid, original, context, Direction.NORTH);
    }

    @WrapOperation(method = "getStateForPlacement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/IronBarsBlock;attachsTo(Lnet/minecraft/world/level/block/state/BlockState;Z)Z", ordinal = 1), require = 0)
    private boolean legacyconnector$coremodPaneSouth(IronBarsBlock self, BlockState other, boolean solid, Operation<Boolean> original,
            @Local(argsOnly = true) BlockPlaceContext context) {
        return legacyconnector$placed(self, other, solid, original, context, Direction.SOUTH);
    }

    @WrapOperation(method = "getStateForPlacement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/IronBarsBlock;attachsTo(Lnet/minecraft/world/level/block/state/BlockState;Z)Z", ordinal = 2), require = 0)
    private boolean legacyconnector$coremodPaneWest(IronBarsBlock self, BlockState other, boolean solid, Operation<Boolean> original,
            @Local(argsOnly = true) BlockPlaceContext context) {
        return legacyconnector$placed(self, other, solid, original, context, Direction.WEST);
    }

    @WrapOperation(method = "getStateForPlacement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/IronBarsBlock;attachsTo(Lnet/minecraft/world/level/block/state/BlockState;Z)Z", ordinal = 3), require = 0)
    private boolean legacyconnector$coremodPaneEast(IronBarsBlock self, BlockState other, boolean solid, Operation<Boolean> original,
            @Local(argsOnly = true) BlockPlaceContext context) {
        return legacyconnector$placed(self, other, solid, original, context, Direction.EAST);
    }

    @WrapOperation(method = "updateShape", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/IronBarsBlock;attachsTo(Lnet/minecraft/world/level/block/state/BlockState;Z)Z"), require = 0)
    private boolean legacyconnector$coremodPaneUpdate(IronBarsBlock self, BlockState other, boolean solid, Operation<Boolean> original,
            @Local(argsOnly = true) Direction side, @Local(argsOnly = true) LevelAccessor level, @Local(argsOnly = true, ordinal = 1) BlockPos neighbour) {
        boolean own = original.call(self, other, solid);
        return own || CoremodSitesMobs.PANE_CONNECTS_AT.listed() && CoremodSitesMobs.paneConnectsAt(level, neighbour, side);
    }

    private static boolean legacyconnector$placed(IronBarsBlock self, BlockState other, boolean solid, Operation<Boolean> original, BlockPlaceContext context,
            Direction side) {
        boolean own = original.call(self, other, solid);
        if (own || !CoremodSitesMobs.PANE_CONNECTS_AT.listed()) return own;
        return CoremodSitesMobs.paneConnectsAt(context.getLevel(), context.getClickedPos().relative(side), side);
    }
}
