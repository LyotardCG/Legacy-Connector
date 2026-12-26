package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.apache.commons.lang3.mutable.MutableObject;
import org.kylebeep.legacyconnector.core.ExtraChunkTracking;
import org.kylebeep.legacyconnector.core.FarChunkSets;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The chunks a player tracks beyond its view ({@link ExtraChunkTracking}), on 1.20.1's {@code updateChunkTracking}. A chunk that gets ready is sent to all of {@code getPlayers}. */
@Mixin(ChunkMap.class)
public abstract class ChunkMapExtraTrackingMixin implements ExtraChunkTracking.Holder {
    @Shadow
    @Final
    ServerLevel level;
    @Shadow
    int viewDistance;
    @Unique
    private FarChunkSets<ServerPlayer> legacyconnector$far;
    @Unique
    private boolean legacyconnector$forgetting;

    @Shadow
    protected abstract void updateChunkTracking(ServerPlayer player, ChunkPos pos, MutableObject<ClientboundLevelChunkWithLightPacket> packet, boolean wasLoaded, boolean load);

    @Shadow
    protected abstract ChunkHolder getVisibleChunkIfPresent(long pos);

    @Override
    public FarChunkSets<ServerPlayer> legacyconnector$farChunks() {
        if (legacyconnector$far == null) legacyconnector$far = new FarChunkSets<>(ExtraChunkTracking.game((ChunkMap) (Object) this));
        return legacyconnector$far;
    }

    @Override
    public ServerLevel legacyconnector$level() {
        return level;
    }

    @Override
    public boolean legacyconnector$inView(ServerPlayer player, int x, int z) {
        SectionPos at = player.getLastSectionPos();
        return ChunkMap.isChunkInRange(x, z, at.x(), at.z(), viewDistance);
    }

    @Override
    public LevelChunk legacyconnector$ready(long pos) {
        ChunkHolder holder = getVisibleChunkIfPresent(pos);
        return holder == null ? null : holder.getTickingChunk();
    }

    @Override
    public void legacyconnector$send(ServerPlayer player, LevelChunk chunk) {
        updateChunkTracking(player, chunk.getPos(), new MutableObject<>(), false, true);
    }

    @Override
    public void legacyconnector$forget(ServerPlayer player, ChunkPos pos) {
        legacyconnector$forgetting = true;
        try {
            updateChunkTracking(player, pos, new MutableObject<>(), true, false);
        } finally {
            legacyconnector$forgetting = false;
        }
    }

    @Inject(method = "updateChunkTracking", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$keepFar(ServerPlayer player, ChunkPos pos, MutableObject<ClientboundLevelChunkWithLightPacket> packet, boolean wasLoaded,
            boolean load, CallbackInfo ci) {
        if (legacyconnector$far != null && !legacyconnector$forgetting && wasLoaded && !load && ExtraChunkTracking.keeps(player, pos)) ci.cancel();
    }

    @ModifyReturnValue(method = "getPlayers", at = @At("RETURN"))
    private List<ServerPlayer> legacyconnector$farPlayers(List<ServerPlayer> players, ChunkPos pos, boolean boundaryOnly) {
        if (legacyconnector$far == null || boundaryOnly) return players;
        List<ServerPlayer> all = null;
        for (ServerPlayer player : level.players()) {
            if (players.contains(player) || !ExtraChunkTracking.tracks((ChunkMap) (Object) this, player, pos.toLong())) continue;
            if (all == null) all = new ArrayList<>(players);
            all.add(player);
        }
        return all == null ? players : all;
    }

    @Inject(method = "updatePlayerStatus", at = @At("HEAD"))
    private void legacyconnector$playerLeaves(ServerPlayer player, boolean track, CallbackInfo ci) {
        if (!track && legacyconnector$far != null) ExtraChunkTracking.release((ChunkMap) (Object) this, player);
    }
}
