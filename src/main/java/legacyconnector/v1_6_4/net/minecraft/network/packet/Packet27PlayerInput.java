package legacyconnector.v1_6_4.net.minecraft.network.packet;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import legacyconnector.v1_7_10.net.minecraft.network.Packet;

/**
 * 1.6.4's player-input packet (client to server, while riding): strafe and forward input, jump and sneak (dismount). Its members kept their SRG
 * names in 1.6.4's MCP ({@code field_111017_a}..., {@code func_111010_d}...), which is how a translated mod names them.
 */
public class Packet27PlayerInput extends Packet {
    private float field_111017_a;
    private float field_111015_b;
    private boolean field_111016_c;
    private boolean field_111014_d;

    public Packet27PlayerInput() {}

    public Packet27PlayerInput(float strafe, float forward, boolean jump, boolean sneak) {
        this.field_111017_a = strafe;
        this.field_111015_b = forward;
        this.field_111016_c = jump;
        this.field_111014_d = sneak;
    }

    /** Strafe input. */
    public float func_111010_d() {
        return field_111017_a;
    }

    /** Forward input. */
    public float func_111012_f() {
        return field_111015_b;
    }

    /** Jump held. */
    public boolean func_111013_g() {
        return field_111016_c;
    }

    /** Sneak held (dismount). */
    public boolean func_111011_h() {
        return field_111014_d;
    }

    @Override
    public void readPacketData(DataInput in) throws IOException {
        field_111017_a = in.readFloat();
        field_111015_b = in.readFloat();
        field_111016_c = in.readBoolean();
        field_111014_d = in.readBoolean();
    }

    @Override
    public void writePacketData(DataOutput out) throws IOException {
        out.writeFloat(field_111017_a);
        out.writeFloat(field_111015_b);
        out.writeBoolean(field_111016_c);
        out.writeBoolean(field_111014_d);
    }

    @Override
    public int getPacketSize() {
        return 10;
    }
}
