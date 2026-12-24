package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** The client half of {@link ChunkPacket1165}: 1.16's {@code ClientboundLevelChunkPacket.getBiomes()}, read from the client level's chunk. */
public final class ChunkPacketClient1165 {
    private ChunkPacketClient1165() {}

    public static int[] getBiomes(ClientboundLevelChunkWithLightPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return null;
        ChunkAccess chunk = level.getChunk(packet.getX(), packet.getZ(), ChunkStatus.FULL, false);
        return chunk == null ? null : ChunkPacket1165.biomes(level, chunk);
    }
}
