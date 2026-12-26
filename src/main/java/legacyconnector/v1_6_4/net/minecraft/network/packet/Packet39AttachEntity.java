package legacyconnector.v1_6_4.net.minecraft.network.packet;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.network.Packet;
import legacyconnector.v1_7_10.net.minecraft.network.play.server.S1BPacketEntityAttach;
import net.minecraft.server.level.ServerPlayer;

/** 1.6.4's attach packet: an entity rides (state 0) or is leashed to (state 1) another one, or lets go (vehicle id -1). */
public class Packet39AttachEntity extends Packet {
    public int attachState;
    public int ridingEntityId;
    public int vehicleEntityId;

    public Packet39AttachEntity() {}

    public Packet39AttachEntity(int attachState, Entity riding, Entity vehicle) {
        this.attachState = attachState;
        this.ridingEntityId = riding.getEntityId();
        this.vehicleEntityId = vehicle != null ? vehicle.getEntityId() : -1;
    }

    @Override
    public int getPacketSize() {
        return 8;
    }

    @Override
    public void readPacketData(DataInput in) throws IOException {
        ridingEntityId = in.readInt();
        vehicleEntityId = in.readInt();
        attachState = in.readUnsignedByte();
    }

    @Override
    public void writePacketData(DataOutput out) throws IOException {
        out.writeInt(ridingEntityId);
        out.writeInt(vehicleEntityId);
        out.writeByte(attachState);
    }

    public boolean isRealPacket() {
        return true;
    }

    public boolean containsSameEntityIDAs(Packet other) {
        return ((Packet39AttachEntity) other).ridingEntityId == ridingEntityId;
    }

    @Override
    public void mcc$send(ServerPlayer player) {
        S1BPacketEntityAttach packet = new S1BPacketEntityAttach();
        packet.field_149408_a = attachState;
        packet.field_149406_b = ridingEntityId;
        packet.field_149407_c = vehicleEntityId;
        packet.mcc$send(player);
    }
}
