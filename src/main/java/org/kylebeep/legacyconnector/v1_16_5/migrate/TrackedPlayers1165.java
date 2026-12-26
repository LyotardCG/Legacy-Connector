package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.PlayerMap;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;

/**
 * The players an entity is sent to. Until 1.16 {@code ChunkMap.TrackedEntity.seenBy} held the players, since 1.17 it holds their connections, under the
 * same name and erased type: a player that a 1.16 mod added made the game's next broadcast fail with a ClassCastException and stop the server. Mods up
 * to 1.16.5 get a view with players as elements ({@code $get$} / {@code $set$} rows of {@code forward/1.16.5/mc-calls.tsv}).
 */
public final class TrackedPlayers1165 {
    private TrackedPlayers1165() {}

    /** {@code TrackedEntity.seenBy} of a 1.16 mod. */
    public static Set<ServerPlayer> seenBy(ChunkMap.TrackedEntity tracked) {
        return players(tracked.seenBy);
    }

    /** A 1.16 mod's write of the field: the game keeps its own set, with the players of the mod's. */
    public static void setSeenBy(ChunkMap.TrackedEntity tracked, Set<?> players) {
        ConvertedSet1165.replace(tracked.seenBy, players, TrackedPlayers1165::connection);
    }

    /** 1.13's {@code EntityTrackerEntry.trackingPlayers}, a field of the chunk map's entry of the entity since 1.14; empty when the entity is not tracked. */
    public static Set<ServerPlayer> trackingPlayers(ServerEntity entry) {
        ChunkMap.TrackedEntity tracked = tracked(entry);
        return tracked == null ? new HashSet<>() : seenBy(tracked);
    }

    public static void setTrackingPlayers(ServerEntity entry, Set<?> players) {
        ChunkMap.TrackedEntity tracked = tracked(entry);
        if (tracked != null) setSeenBy(tracked, players);
    }

    private static ChunkMap.TrackedEntity tracked(ServerEntity entry) {
        return entry.entity.level() instanceof ServerLevel level ? level.getChunkSource().chunkMap.entityMap.get(entry.entity.getId()) : null;
    }

    /** {@code PlayerMap.getPlayers(long)}: a stream until 1.17; it answered every player of the map there too. */
    public static Stream<ServerPlayer> players(PlayerMap map, long chunk) {
        return map.getAllPlayers().stream();
    }

    /** The tracker's set as a hook of one of its calls gets it (the loader's {@code TrackedPlayerHooks1165}). */
    @SuppressWarnings("unchecked")
    public static Set<ServerPlayer> players(Set<?> connections) {
        return new ConvertedSet1165<>((Set<ServerPlayerConnection>) connections, TrackedPlayers1165::connection, ServerPlayerConnection::getPlayer);
    }

    /** The player behind an argument of the set's calls; anything else as it is. */
    public static Object player(Object value) {
        return value instanceof ServerPlayerConnection connection ? connection.getPlayer() : value;
    }

    /** What the game's set takes for a player a hook answers; anything else as it is. */
    public static Object tracked(Object value) {
        return value instanceof ServerPlayer player ? player.connection : value;
    }

    private static ServerPlayerConnection connection(Object value) {
        return value instanceof ServerPlayer player ? player.connection : value instanceof ServerPlayerConnection connection ? connection : null;
    }
}
