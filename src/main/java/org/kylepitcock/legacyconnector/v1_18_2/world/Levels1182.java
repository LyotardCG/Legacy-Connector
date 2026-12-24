package org.kylepitcock.legacyconnector.v1_18_2.world;

import net.minecraft.core.Holder;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;

/** Server-level shapes of 1.18 that 1.19 folded into a level stem. */
public final class Levels1182 {
    private Levels1182() {}

    /**
     * 1.18's {@code new ServerLevel(..., Holder<DimensionType> type, listener, ChunkGenerator generator, ...)}: the level stem 1.19 and later take,
     * made of the same type and generator.
     */
    public static LevelStem levelStem(Holder<DimensionType> type, ChunkGenerator generator) {
        return new LevelStem(type, generator);
    }

    /** 1.18's {@code new ClientboundRespawnPacket(typeHolder, dimension, seed, gameType, previousGameType, debug, flat, keepAllPlayerData)}. */
    public static net.minecraft.network.protocol.game.ClientboundRespawnPacket respawnPacket(Holder<DimensionType> type,
            net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension, long seed, net.minecraft.world.level.GameType gameType,
            net.minecraft.world.level.GameType previous, boolean debug, boolean flat, boolean keepAllPlayerData) {
        net.minecraft.network.protocol.game.CommonPlayerSpawnInfo info = new net.minecraft.network.protocol.game.CommonPlayerSpawnInfo(type, dimension, seed,
                gameType, previous, debug, flat, java.util.Optional.empty(), 0);
        return new net.minecraft.network.protocol.game.ClientboundRespawnPacket(info,
                keepAllPlayerData ? net.minecraft.network.protocol.game.ClientboundRespawnPacket.KEEP_ALL_DATA : 0);
    }
}
