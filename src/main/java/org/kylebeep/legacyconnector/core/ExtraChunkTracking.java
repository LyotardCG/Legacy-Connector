package org.kylebeep.legacyconnector.core;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;

/**
 * Chunks a player tracks beyond its own view distance. 1.16's {@code ChunkManager} decided per chunk whether a player tracks it
 * ({@code checkerboardDistance} against the view distance) and sent or forgot it through {@code updateChunkTracking(player, pos, packets, wasLoaded,
 * load)}; mods that show a far place to a player (a remote camera, a viewing screen) called that method for the chunks around the place and kept
 * them tracked by answering the distance test. 1.21.1 tracks one square view per player ({@code ChunkTrackingView}) and sends through
 * {@code PlayerChunkSender}. This keeps, per chunk map (one per level) and player, the chunks tracked on top of that view: they are sent once,
 * count as tracked for block and light updates ({@code ChunkMap.getPlayers}), and are not forgotten when they leave the player's
 * view, until released ({@link FarChunkSets}). Fed by the put-back 1.16 methods ({@code ChunkMapExtraTrackingMixin}, {@code E} rows of the mixin targets) and open to
 * any layer code; server thread only.
 */
public final class ExtraChunkTracking {
    private ExtraChunkTracking() {}

    /** Implemented by {@code ChunkMap} (the mixin): the chunks each player has beyond its view, and the map's own helpers. */
    public interface Holder {
        FarChunkSets<ServerPlayer> legacyconnector$farChunks();

        /** The chunks of {@link #watch} per player; the client scenarios count them. */
        default java.util.Map<ServerPlayer, it.unimi.dsi.fastutil.longs.LongSet> legacyconnector$watched() {
            return legacyconnector$farChunks().watched();
        }

        /** 1.21.1's send with the chunk watch event ({@code ChunkMap.markChunkPendingToSend(player, chunk)}). */
        void legacyconnector$send(ServerPlayer player, LevelChunk chunk);

        /** 1.21.1's forget with the chunk unwatch event ({@code ChunkMap.dropChunk}), past this class's keep test. */
        void legacyconnector$forget(ServerPlayer player, ChunkPos pos);

        /** Whether the player's own view holds the chunk. */
        boolean legacyconnector$inView(ServerPlayer player, int x, int z);

        /** The chunk when it can be sent, or null. */
        LevelChunk legacyconnector$ready(long pos);

        net.minecraft.server.level.ServerLevel legacyconnector$level();
    }

    /**
     * Holds a watched chunk, one ticket per player: 1.7.10 and 1.12 loaded a chunk when its first watcher came and kept it while it had one. Radius
     * {@link #WATCH_RADIUS}: with 0 it would be loaded but never ready to send, with 1 its entities would stand still.
     */
    private static final net.minecraft.server.level.TicketType<java.util.UUID> WATCHED = net.minecraft.server.level.TicketType.create("legacyconnector_watched",
            java.util.Comparator.<java.util.UUID>naturalOrder());
    private static final int WATCH_RADIUS = 2;

    /** The game's side of a chunk map's far chunks. */
    public static FarChunkSets.Game<ServerPlayer> game(ChunkMap map) {
        return new FarChunkSets.Game<>() {
            @Override
            public boolean inView(ServerPlayer player, long pos) {
                return ((Holder) map).legacyconnector$inView(player, ChunkPos.getX(pos), ChunkPos.getZ(pos));
            }

            @Override
            public boolean gone(ServerPlayer player) {
                return player.isRemoved() || player.level() != ((Holder) map).legacyconnector$level();
            }

            @Override
            public void hold(ServerPlayer player, long pos) {
                ((Holder) map).legacyconnector$level().getChunkSource().addRegionTicket(WATCHED, new ChunkPos(pos), WATCH_RADIUS, player.getUUID());
            }

            @Override
            public void free(ServerPlayer player, long pos) {
                ((Holder) map).legacyconnector$level().getChunkSource().removeRegionTicket(WATCHED, new ChunkPos(pos), WATCH_RADIUS, player.getUUID());
            }

            @Override
            public void tell(ServerPlayer player, long pos, boolean keep) {
                FarChunks.tell(player, pos, keep);
            }

            @Override
            public void send(ServerPlayer player, long pos) {
                LevelChunk chunk = ((Holder) map).legacyconnector$ready(pos);
                if (chunk != null) ((Holder) map).legacyconnector$send(player, chunk);
            }

            @Override
            public void forget(ServerPlayer player, long pos) {
                ((Holder) map).legacyconnector$forget(player, new ChunkPos(pos));
            }
        };
    }

    private static FarChunkSets<ServerPlayer> sets(ChunkMap map) {
        return ((Holder) map).legacyconnector$farChunks();
    }

    /** Starts tracking {@code pos} for the player beyond its view; sends the chunk when it is ready and the view does not hold it (1.16: load). */
    public static void track(ChunkMap map, ServerPlayer player, ChunkPos pos) {
        sets(map).track(player, pos.toLong());
    }

    /** Stops tracking {@code pos} beyond the view; the client forgets the chunk unless the player's own view holds it (1.16: unload). */
    public static void untrack(ChunkMap map, ServerPlayer player, ChunkPos pos) {
        sets(map).untrack(player, pos.toLong());
    }

    /**
     * 1.12's {@code PlayerChunkMapEntry.addPlayer} and 1.7.10's {@code PlayerInstance.addPlayer}: the player watches a chunk its view does not hold, and its client keeps it ({@link FarChunks}).
     * Nothing for a chunk of the view, which 1.12 refused too (the player was already in the entry's list). Unlike {@link #track} the watch ends
     * when the chunk was in the view and leaves it: 1.12 had one list per chunk and took a moving player off it. As in 1.12 the chunk is loaded
     * for the watch (generated when it is new) and stays loaded while anyone watches it: its save passed over the chunks of the player map.
     */
    public static void watch(ChunkMap map, ServerPlayer player, ChunkPos pos) {
        sets(map).watch(player, pos.toLong());
    }

    /** 1.12's {@code PlayerChunkMapEntry.removePlayer} for a chunk of {@link #watch}; the player's own view stays the game's. */
    public static void unwatch(ChunkMap map, ServerPlayer player, ChunkPos pos) {
        sets(map).unwatch(player, pos.toLong());
    }

    /**
     * A chunk became ready to send: it goes to the players tracking it from outside their view (the game sends it to the others). This runs inside the
     * chunk's ticking future, before {@code ChunkMap.getChunkToSend} answers it, so the chunk itself is passed on.
     */
    public static void chunkReady(ChunkMap map, LevelChunk chunk) {
        sets(map).ready(chunk.getPos().toLong(), player -> ((Holder) map).legacyconnector$send(player, chunk));
    }

    /** Whether the player tracks {@code pos} beyond its view (the chunks given to {@link #track} or {@link #watch}). */
    public static boolean tracks(ChunkMap map, ServerPlayer player, long pos) {
        return sets(map).contains(player, pos);
    }

    /** Whether the chunk stays on the client when 1.21.1 drops it from the player's view; a {@link #watch} of it ends there. */
    public static boolean keeps(ServerPlayer player, ChunkPos pos) {
        return player.level() instanceof net.minecraft.server.level.ServerLevel level && sets(level.getChunkSource().chunkMap).leftView(player, pos.toLong());
    }

    /** The player leaves the map (logout, other level): the chunks it tracked beyond its view are forgotten as the view's own are. */
    public static void release(ChunkMap map, ServerPlayer player) {
        sets(map).leave(player);
    }
}
