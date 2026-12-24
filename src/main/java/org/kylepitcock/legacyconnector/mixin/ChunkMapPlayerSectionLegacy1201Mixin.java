package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1's {@code ChunkMap.getPlayers(chunk, border)} picked the players whose {@code getLastSectionPos} was in range of the chunk; camera mods redirect
 * that call to the camera's section, so block updates near a camera a player views reach the player. 1.21.1 asks each player's tracking view; where it
 * says no, the layer asks {@link #lc$playerSection}, which makes the old call (a redirect of it in {@code getPlayers} moves there: {@code S} row of
 * {@code mixin-targets.tsv}), and a section other than the player's own counts with 1.20.1's range test. Without such a redirect the section is the
 * player's own and nothing changes.
 */
@Mixin(value = ChunkMap.class, priority = 100)
public abstract class ChunkMapPlayerSectionLegacy1201Mixin {
    @Shadow
    private int serverViewDistance;

    /** The section 1.20.1's {@code getPlayers} measured the player's range from (put back, {@code E} row). */
    public SectionPos lc$playerSection(ServerPlayer player) {
        return player.getLastSectionPos();
    }

    @WrapOperation(method = "getPlayers", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ChunkMap;isChunkTracked(Lnet/minecraft/server/level/ServerPlayer;II)Z"), require = 0)
    private boolean legacyconnector$legacySectionTracked(ChunkMap map, ServerPlayer player, int x, int z, Operation<Boolean> original) {
        return original.call(map, player, x, z) || legacySection(player, x, z, false);
    }

    @WrapOperation(method = "getPlayers", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ChunkMap;isChunkOnTrackedBorder(Lnet/minecraft/server/level/ServerPlayer;II)Z"), require = 0)
    private boolean legacyconnector$legacySectionBorder(ChunkMap map, ServerPlayer player, int x, int z, Operation<Boolean> original) {
        return original.call(map, player, x, z) || legacySection(player, x, z, true);
    }

    private boolean legacySection(ServerPlayer player, int x, int z, boolean border) {
        SectionPos section = lc$playerSection(player);
        SectionPos own = player.getLastSectionPos();
        if (section == null || own == null || section.x() == own.x() && section.z() == own.z()) return false;
        boolean in = ChunkTrackingView.isWithinDistance(section.x(), section.z(), serverViewDistance, x, z, false);
        return border ? in && !ChunkTrackingView.isWithinDistance(section.x(), section.z(), serverViewDistance - 1, x, z, false) : in;
    }
}
