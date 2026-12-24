package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook site (generic, {@code CoremodSites.Client.SIDE_RENDERED}): 1.7.10 coremods hook the result of the base {@code Block.shouldSideBeRendered};
 * 1.21 culls a block's face in {@code Block.shouldRenderFace} (the last argument is the neighbour, as in the legacy call). Sodium culls in its own
 * occlusion cache (compat {@code SodiumOcclusionSideMixin}). No-op without such hooks.
 */
@CoremodHook
@Mixin(Block.class)
public abstract class BlockFaceCoremodHookMixin {
    @ModifyReturnValue(method = "shouldRenderFace", at = @At("RETURN"), require = 0)
    private static boolean legacyconnector$coremodSideRendered(boolean drawn, BlockState state, BlockGetter level, BlockPos pos, Direction face,
            BlockPos neighbour) {
        return CoremodSites.Client.SIDE_RENDERED.listed() ? CoremodSites.Client.sideRendered(state, level, neighbour, face, drawn) : drawn;
    }
}
