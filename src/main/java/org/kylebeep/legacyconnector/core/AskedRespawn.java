package org.kylebeep.legacyconnector.core;

import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A respawn a mod asks for itself (1.7.10 {@code ServerConfigurationManager.respawnPlayer}, 1.12.2 {@code PlayerList.recreatePlayerEntity}): the player
 * is made anew in the dimension the mod names, and only a bed of that dimension counts. The game's own respawn makes the player; where it lands is
 * told by the respawn point it holds meanwhile, so it does not travel a second time.
 *
 * <p>The game's packet handler puts the new player into the connection after its own call. The old games' handler did the same, and a mod wrote
 * {@code playerEntity} of the old handler; that handler is a view here, so {@link #takeOver} does it: a connection that keeps the removed player answers its
 * packets, and moves by teleports, for a player who is in no world.
 */
public final class AskedRespawn {
    private AskedRespawn() {}

    /** @param spot where the old version's provider puts a player without a bed itself, or null for the level's spawn */
    public static ServerPlayer respawn(PlayerList list, ServerPlayer player, boolean conqueredEnd, ServerLevel level,
            BiFunction<ServerLevel, ServerPlayer, BlockPos> spot) {
        BlockPos stored = player.getRespawnPosition();
        var storedIn = player.getRespawnDimension();
        float angle = player.getRespawnAngle();
        boolean forced = player.isRespawnForced();
        boolean bed = stored != null && storedIn == level.dimension();
        BlockPos at = null;
        if (!bed) {
            at = spot == null ? null : spot.apply(level, player);
            if (at == null) at = surface(level);
            // the game puts a player on a forced spot of any dimension; a direct write, so nothing hears of a changed bed
            write(player, level.dimension(), at, level.getSharedSpawnAngle(), true);
        }
        ServerPlayer now = list.respawn(player, conqueredEnd);
        takeOver(player, now);
        if (!bed) write(now, storedIn, stored, angle, forced);
        if (now.serverLevel() != level) { // the bed is gone, or the spot is inside a block
            if (at == null) at = spot == null ? null : spot.apply(level, now);
            if (at == null) at = surface(level);
            now.teleportTo(level, at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, level.getSharedSpawnAngle(), 0.0F);
        }
        return now;
    }

    private static BlockPos surface(ServerLevel level) {
        BlockPos spawn = level.getSharedSpawnPos();
        level.getChunk(spawn);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn);
    }

    private static void write(ServerPlayer player, ResourceKey<Level> dimension, BlockPos pos, float angle, boolean forced) {
        ((RespawnPoint) player).legacyconnector$respawn(dimension, pos, angle, forced);
    }

    /** The new player takes the old one's place in the connection they share. */
    public static void takeOver(ServerPlayer before, ServerPlayer now) {
        if (now != null && now != before && now.connection != null && now.connection.player == before) now.connection.player = now;
    }
}
