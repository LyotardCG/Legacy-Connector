package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.play.server.SPacketUpdateTileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;

/** A tile entity of a 1.8.9 mod (its getDescriptionPacket as the loader names it) and one of a 1.12 mod. */
public class OldTile189 extends TileEntity {
    public Packet packet;

    @Override
    public Packet mcc$getDescriptionPacket() {
        return packet;
    }

    public static class Of1122 extends TileEntity {
        public final SPacketUpdateTileEntity packet = new SPacketUpdateTileEntity(new BlockPos(1, 2, 3), 0, new NBTTagCompound());

        @Override
        public SPacketUpdateTileEntity getUpdatePacket() {
            return packet;
        }
    }
}
