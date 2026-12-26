package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;

/** The server puts the vehicle the player steers back at a position. */
public class SPacketMoveVehicle implements Packet<INetHandlerPlayClient> {
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;

    public SPacketMoveVehicle() {
    }

    public SPacketMoveVehicle(Entity entityIn) {
        x = Entity.mcc$get$posX(entityIn);
        y = Entity.mcc$get$posY(entityIn);
        z = Entity.mcc$get$posZ(entityIn);
        yaw = Entity.mcc$get$rotationYaw(entityIn);
        pitch = Entity.mcc$get$rotationPitch(entityIn);
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        x = buf.readDouble();
        y = buf.readDouble();
        z = buf.readDouble();
        yaw = buf.readFloat();
        pitch = buf.readFloat();
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
    }

    @Override
    public void processPacket(INetHandlerPlayClient handler) {
        handler.handleMoveVehicle(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        return org.kylebeep.legacyconnector.v1_12_2.bridge.PacketCodec1122.read(net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket.STREAM_CODEC, b -> {
            b.writeDouble(x);
            b.writeDouble(y);
            b.writeDouble(z);
            b.writeFloat(yaw);
            b.writeFloat(pitch);
        });
    }
}
