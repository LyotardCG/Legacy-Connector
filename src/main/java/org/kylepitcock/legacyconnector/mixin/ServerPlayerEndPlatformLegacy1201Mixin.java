package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.feature.EndPlatformFeature;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's {@code ServerPlayer.createEndPlatform(level, pos)}, which built the obsidian platform a player arriving in the End stands on ({@code pos} is the
 * spawn point, the platform one block below). 1.21.1 builds it in {@code EndPortalBlock.getPortalDestination} for every entity; the layer sends a player's
 * through this method ({@code EndPortalBlockEndPlatformLegacy1201Mixin}) so that 1.20.1 mods' injections into it run ({@code E} row of
 * {@code mixin-targets.tsv}). Applied before mods' mixins (priority); the body is 1.21.1's platform, so without an injection nothing changes.
 */
@Mixin(value = ServerPlayer.class, priority = 100)
public abstract class ServerPlayerEndPlatformLegacy1201Mixin {
    private void createEndPlatform(ServerLevel level, BlockPos pos) {
        EndPlatformFeature.createEndPlatform(level, pos.below(), true);
    }
}
