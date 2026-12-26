package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylebeep.legacyconnector.core.ExtraChunkTracking;
import org.kylebeep.legacyconnector.core.FarChunkSets;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chunks a player tracks beyond its view ({@link ExtraChunkTracking}) on 1.21.1's chunk map, and the two 1.16 {@code ChunkManager} methods mods
 * used for them, put back ({@code E} rows of {@code forward/1.20.1/mixin-targets.tsv}) with 1.16's bodies so legacy mixins' injections there apply:
 * {@code updateChunkTracking(player, pos, packets, wasLoaded, load)} sends or forgets one chunk, {@code checkerboardDistance(pos, player,
 * useLastSection)} is the distance test 1.16 asked whether a player tracks a chunk. 1.21.1 itself calls neither; its tracking test
 * ({@code isChunkTracked}) asks the chunks tracked beyond the view and, when a legacy mixin changes the distance test, that test.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapExtraTrackingMixin implements ExtraChunkTracking.Holder {
    @Shadow
    @Final
    ServerLevel level;

    @Unique
    private final FarChunkSets<ServerPlayer> legacyconnector$farChunks = new FarChunkSets<>(ExtraChunkTracking.game((ChunkMap) (Object) this));

    @Shadow
    abstract int getPlayerViewDistance(ServerPlayer player);

    @Shadow
    private static void markChunkPendingToSend(ServerPlayer player, LevelChunk chunk) {
        throw new AssertionError();
    }

    @Shadow
    private static void dropChunk(ServerPlayer player, ChunkPos pos) {
        throw new AssertionError();
    }

    @Override
    public FarChunkSets<ServerPlayer> legacyconnector$farChunks() {
        return legacyconnector$farChunks;
    }

    @Override
    public void legacyconnector$send(ServerPlayer player, LevelChunk chunk) {
        markChunkPendingToSend(player, chunk);
    }

    @Override
    public void legacyconnector$forget(ServerPlayer player, ChunkPos pos) {
        dropChunk(player, pos);
    }

    @Override
    public int legacyconnector$legacyDistance(ChunkPos pos, ServerPlayer player) {
        return checkerboardDistance(pos, player, true);
    }

    @Override
    public ServerLevel legacyconnector$level() {
        return level;
    }

    @Override
    public int legacyconnector$viewDistance(ServerPlayer player) {
        return getPlayerViewDistance(player);
    }

    @Inject(method = "isChunkTracked", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$trackedBeyondView(ServerPlayer player, int x, int z, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && ExtraChunkTracking.trackedOutsideView((ChunkMap) (Object) this, player, x, z)) cir.setReturnValue(true);
    }

    @Inject(method = "dropChunk", at = @At("HEAD"), cancellable = true)
    private static void legacyconnector$keepTrackedBeyondView(ServerPlayer player, ChunkPos pos, CallbackInfo ci) {
        if (ExtraChunkTracking.keeps(player, pos)) ci.cancel();
    }

    @Inject(method = "onChunkReadyToSend", at = @At("TAIL"))
    private void legacyconnector$sendToWatchers(LevelChunk chunk, CallbackInfo ci) {
        ExtraChunkTracking.chunkReady((ChunkMap) (Object) this, chunk);
    }

    @Inject(method = "updatePlayerStatus", at = @At("HEAD"))
    private void legacyconnector$releaseOnLeave(ServerPlayer player, boolean track, CallbackInfo ci) {
        if (!track) ExtraChunkTracking.release((ChunkMap) (Object) this, player);
    }

    /** 1.16 {@code ChunkManager.updateChunkTracking}: a chunk entering ({@code load}) or leaving the player's tracked set. */
    protected void updateChunkTracking(ServerPlayer player, ChunkPos pos, Packet<?>[] packets, boolean wasLoaded, boolean load) {
        if (player.level() == this.level) {
            if (load && !wasLoaded) ExtraChunkTracking.track((ChunkMap) (Object) this, player, pos);
            if (!load && wasLoaded) ExtraChunkTracking.untrack((ChunkMap) (Object) this, player, pos);
        }
    }

    /** 1.16 {@code ChunkManager.checkerboardDistance(pos, player, useLastSection)}: chunks between the player's chunk and {@code pos}. */
    private static int checkerboardDistance(ChunkPos pos, ServerPlayer player, boolean useLastSection) {
        int x;
        int z;
        if (useLastSection) {
            SectionPos section = player.getLastSectionPos();
            x = section.x();
            z = section.z();
        } else {
            x = Mth.floor(player.getX() / 16.0);
            z = Mth.floor(player.getZ() / 16.0);
        }
        return Math.max(Math.abs(pos.x - x), Math.abs(pos.z - z));
    }

    /** 1.16 {@code ChunkManager.checkerboardDistance(pos, x, z)}: chunks between {@code pos} and the chunk at {@code x, z}, the longer of the two sides (after the other, as in 1.16). */
    private static int checkerboardDistance(ChunkPos pos, int x, int z) {
        return Math.max(Math.abs(pos.x - x), Math.abs(pos.z - z));
    }
}
