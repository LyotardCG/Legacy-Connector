package legacyconnector.v1_7_10.net.minecraft.network.play.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import legacyconnector.v1_7_10.net.minecraft.network.PacketBuffer;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

/** A mod's own tile update packet is rebuilt from its class name; a name of any other class does nothing. */
class S35SubclassTest {
    /** Like DragonAPI's SyncPacket: own wire form, no NBT. */
    public static class SyncPacket extends S35PacketUpdateTileEntity {
        int value;

        @Override
        public void writePacketData(PacketBuffer data) throws IOException {
            data.writeInt(value);
        }

        @Override
        public void readPacketData(PacketBuffer data) throws IOException {
            value = data.readInt();
        }
    }

    static boolean otherClassRan;

    public static class Other {
        static {
            otherClassRan = true;
        }
    }

    private static S35PacketUpdateTileEntity read(CompoundTag tag) throws IOException {
        return S35PacketUpdateTileEntity.mcc$readSubclass(tag, S35SubclassTest.class.getClassLoader(), 1, 2, 3);
    }

    private static CompoundTag tag(String name) {
        CompoundTag tag = new CompoundTag();
        tag.putString("mcc$s35Class", name);
        tag.putByteArray("mcc$s35", new byte[] {0, 0, 0, 42});
        tag.putInt("mcc$type", 7);
        return tag;
    }

    @Test
    void aSubclassIsRebuilt() throws IOException {
        for (int i = 0; i < 2; i++) {
            S35PacketUpdateTileEntity packet = read(tag(SyncPacket.class.getName()));
            assertEquals(42, assertInstanceOf(SyncPacket.class, packet).value);
            assertEquals(2, packet.getY());
            assertEquals(7, packet.getTileEntityType());
        }
    }

    @Test
    void anotherClassIsNeitherCreatedNorInitialised() throws IOException {
        assertNull(read(tag(S35SubclassTest.class.getName() + "$Other")));
        assertFalse(otherClassRan);
        for (String name : new String[] {"", "no.such.Class", "[I", "java.lang.String"}) assertNull(read(tag(name)), name);
    }
}
