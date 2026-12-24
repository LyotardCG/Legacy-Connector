package org.kylepitcock.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PACK COMPAT (Sodium 0.8, mod id "sodium"; not legacy code): Sodium culls block faces in its own occlusion cache
 * ({@code BlockOcclusionCache.shouldDrawSide}), not through {@code Block.shouldRenderFace}. Its answer is passed through 1.7.10 coremods' hooks on
 * Block.shouldSideBeRendered here as {@code BlockFaceCoremodHookMixin} does for vanilla meshing. Free without such hooks; does nothing without Sodium.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockOcclusionCache", remap = false)
public abstract class SodiumOcclusionSideMixin {
    @ModifyReturnValue(method = "shouldDrawSide(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
            at = @At("RETURN"), remap = false, require = 0)
    private boolean legacyconnector$coremodSideRenderedSodium(boolean drawn, BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return CoremodSites.Client.SIDE_RENDERED.listed() ? CoremodSites.Client.sideRendered(state, level, pos.relative(face), face, drawn) : drawn;
    }
}
