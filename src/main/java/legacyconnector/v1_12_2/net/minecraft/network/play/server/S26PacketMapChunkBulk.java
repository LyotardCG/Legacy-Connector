package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;

/**
 * Several whole chunks in one packet, which 1.9 dropped. Made from chunks it is sent as the game's chunk packets, one after the other in one bundle; read
 * from a buffer it only holds 1.8's bytes (for mods that take the packet apart) and has nothing to send.
 */
public class S26PacketMapChunkBulk implements Packet<INetHandlerPlayClient> {
    private int[] xPositions;
    private int[] zPositions;
    private S21PacketChunkData.Extracted[] chunksData;
    private boolean isOverworld;
    private List<Chunk> mcc$chunks = List.of();

    public S26PacketMapChunkBulk() {
    }

    public S26PacketMapChunkBulk(List<Chunk> chunks) {
        int count = chunks.size();
        this.mcc$chunks = List.copyOf(chunks);
        this.xPositions = new int[count];
        this.zPositions = new int[count];
        this.chunksData = new S21PacketChunkData.Extracted[count];
        this.isOverworld = !legacyconnector.v1_12_2.net.minecraft.world.World.mcc$get$provider(chunks.get(0).getWorld()).hasNoSky();
        for (int i = 0; i < count; i++) {
            Chunk chunk = chunks.get(i);
            xPositions[i] = chunk.x;
            zPositions[i] = chunk.z;
        }
    }

    /** The bytes are taken out when first asked for: a packet that is only sent needs none. */
    private S21PacketChunkData.Extracted data(int index) {
        if (chunksData[index] == null) chunksData[index] = S21PacketChunkData.extract(mcc$chunks.get(index), true, isOverworld, 65535);
        return chunksData[index];
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        mcc$chunks = List.of();
        isOverworld = buf.readBoolean();
        int count = buf.readVarInt();
        xPositions = new int[count];
        zPositions = new int[count];
        chunksData = new S21PacketChunkData.Extracted[count];
        for (int i = 0; i < count; i++) {
            xPositions[i] = buf.readInt();
            zPositions[i] = buf.readInt();
            chunksData[i] = new S21PacketChunkData.Extracted();
            chunksData[i].dataSize = buf.readShort() & 65535;
            chunksData[i].data = new byte[S21PacketChunkData.length(Integer.bitCount(chunksData[i].dataSize), isOverworld, true)];
        }
        for (S21PacketChunkData.Extracted e : chunksData) buf.readBytes(e.data);
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeBoolean(isOverworld);
        buf.writeVarInt(chunksData.length);
        for (int i = 0; i < xPositions.length; i++) {
            buf.writeInt(xPositions[i]);
            buf.writeInt(zPositions[i]);
            buf.writeShort((short) data(i).dataSize);
        }
        for (int i = 0; i < xPositions.length; i++) buf.writeBytes(data(i).data);
    }

    /** Handled by the modern client as the modern packets. */
    @Override
    public void processPacket(INetHandlerPlayClient handler) {
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        List<net.minecraft.network.protocol.Packet<? super net.minecraft.network.protocol.game.ClientGamePacketListener>> out = new java.util.ArrayList<>();
        for (Chunk chunk : mcc$chunks) {
            if (chunk.mcc$access() instanceof net.minecraft.world.level.chunk.LevelChunk level) {
                out.add(new net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket(level, level.getLevel().getLightEngine(), null, null));
            }
        }
        return out.isEmpty() ? null : new net.minecraft.network.protocol.game.ClientboundBundlePacket(out);
    }

    public int getChunkX(int index) {
        return xPositions[index];
    }

    public int getChunkZ(int index) {
        return zPositions[index];
    }

    public int getChunkCount() {
        return xPositions.length;
    }

    public byte[] getChunkBytes(int index) {
        return data(index).data;
    }

    public int getChunkSize(int index) {
        return data(index).dataSize;
    }
}
