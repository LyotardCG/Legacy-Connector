package legacyconnector.vb1_7_3.net.minecraft.network.packet.s2c.play;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Beta's {@code Packet28EntityVelocity}: an entity's speed in 1/8000 block a tick, at most 3.9 blocks each way. */
public class EntityVelocityUpdateS2CPacket extends legacyconnector.vb1_7_3.net.minecraft.network.packet.Packet {
    private static final double LIMIT = 3.9D;
    public int id;
    public int velocityX;
    public int velocityY;
    public int velocityZ;

    public EntityVelocityUpdateS2CPacket() {}

    public EntityVelocityUpdateS2CPacket(legacyconnector.vb1_7_3.net.minecraft.entity.Entity entity) {
        this(entity.id, entity.velocityX, entity.velocityY, entity.velocityZ);
    }

    public EntityVelocityUpdateS2CPacket(int id, double velocityX, double velocityY, double velocityZ) {
        this.id = id;
        this.velocityX = pack(velocityX);
        this.velocityY = pack(velocityY);
        this.velocityZ = pack(velocityZ);
    }

    private static int pack(double speed) {
        // as the original compared: NaN passes both and packs to 0
        if (speed < -LIMIT) speed = -LIMIT;
        if (speed > LIMIT) speed = LIMIT;
        return (int) (speed * 8000D);
    }

    @Override public void read(DataInputStream in) throws IOException {
        id = in.readInt();
        velocityX = in.readShort();
        velocityY = in.readShort();
        velocityZ = in.readShort();
    }

    @Override public void write(DataOutputStream out) throws IOException {
        out.writeInt(id);
        out.writeShort(velocityX);
        out.writeShort(velocityY);
        out.writeShort(velocityZ);
    }

    @Override public int size() { return 10; }

    /** The native packet, which packs the same way. */
    public net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket mcc$toModern() {
        return new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(id,
                new net.minecraft.world.phys.Vec3(velocityX / 8000D, velocityY / 8000D, velocityZ / 8000D));
    }
}
