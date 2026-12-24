package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import org.apache.commons.lang3.mutable.MutableObject;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * 1.20.1's per-chunk {@code ChunkMap.updateChunkTracking(player, chunk, packetCache, wasLoaded, load)}, which mods' camera mixins call from
 * {@code ChunkMap.move} to send the chunks around a camera the player looks through (Ars Nouveau's scrying camera, SecurityCraft's cameras); 1.21.1 has
 * only the whole-view {@code updateChunkTracking(player)} ({@code E} row of {@code mixin-targets.tsv}). As in 1.20.1: a chunk to load that was not loaded
 * is sent to the player, a chunk to unload that was loaded is dropped. The packet cache is not needed (1.21.1 batches chunk packets itself).
 */
@Mixin(value = ChunkMap.class, priority = 100)
public abstract class ChunkMapTrackingLegacy1201Mixin {
    @Shadow @Final ServerLevel level;

    @Shadow
    private void markChunkPendingToSend(ServerPlayer player, ChunkPos pos) {}

    @Shadow
    private static void dropChunk(ServerPlayer player, ChunkPos pos) {}

    protected void updateChunkTracking(ServerPlayer player, ChunkPos pos, MutableObject<?> packetCache, boolean wasLoaded, boolean load) {
        if (player.level() != level) return;
        if (load && !wasLoaded) markChunkPendingToSend(player, pos);
        else if (!load && wasLoaded) dropChunk(player, pos);
    }
}
