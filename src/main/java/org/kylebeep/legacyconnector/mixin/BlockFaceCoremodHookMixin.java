package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Coremod hook site (generic, {@code CoremodSites.Client.SIDE_RENDERED}): 1.7.10 coremods hook the result of the base {@code Block.shouldSideBeRendered};
 * 1.21 culls a block's face in {@code Block.shouldRenderFace} (the last argument is the neighbour, as in the legacy call). Sodium culls in its own
 * occlusion cache (compat {@code SodiumOcclusionSideMixin}). Not applied without such hooks ({@code LegacyMixinPlugin.ONLY_WITH_HOOK}). Wraps the whole method: a culling mod that answers it with a
 * cancelling injector (MoreCulling) adds a return that an injector at RETURN never sees, whatever its priority (Mixin finds the returns first).
 */
@CoremodHook
@Mixin(Block.class)
public abstract class BlockFaceCoremodHookMixin {
    @WrapMethod(method = "shouldRenderFace", require = 0)
    private static boolean legacyconnector$coremodSideRendered(BlockState state, BlockGetter level, BlockPos pos, Direction face,
            BlockPos neighbour, Operation<Boolean> original) {
        boolean drawn = original.call(state, level, pos, face, neighbour);
        return CoremodSites.Client.SIDE_RENDERED.listed() ? CoremodSites.Client.sideRendered(state, level, neighbour, face, drawn) : drawn;
    }
}
