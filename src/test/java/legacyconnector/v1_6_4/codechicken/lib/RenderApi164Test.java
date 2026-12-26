package legacyconnector.v1_6_4.codechicken.lib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_6_4.codechicken.lib.data.MCOutputStreamWrapper;
import legacyconnector.v1_6_4.codechicken.lib.packet.PacketCustom$IServerPacketHandler;
import legacyconnector.v1_6_4.codechicken.lib.render.MultiIconTransformation;
import legacyconnector.v1_6_4.codechicken.lib.render.UVTranslation;
import legacyconnector.v1_6_4.facade.codechicken.lib.render.RenderUtils;
import legacyconnector.v1_7_10.codechicken.lib.packet.PacketCustom;
import legacyconnector.v1_7_10.codechicken.lib.render.CCModel;
import legacyconnector.v1_7_10.codechicken.lib.render.uv.UV;
import legacyconnector.v1_7_10.codechicken.lib.vec.Cuboid6;
import legacyconnector.v1_7_10.codechicken.lib.vec.ITransformation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Matrix4;
import legacyconnector.v1_7_10.codechicken.lib.vec.Transformation;
import legacyconnector.v1_7_10.codechicken.lib.vec.VariableTransformation;
import legacyconnector.v1_7_10.codechicken.lib.vec.Vector3;
import org.junit.jupiter.api.Test;

/** The shapes CodeChickenLib had for 1.6.4 on top of the 1.7.10 stand-in. */
class RenderApi164Test {
    @Test
    void facesOfABoxCarryTheirSide() {
        List<String> faces = new ArrayList<>();
        RenderUtils.renderBlock(new Cuboid6(0, 0, 0, 1, 0.5, 1), 0b111100, (face, side) -> faces.add(side + ":" + ((int) face[2].uv.u >> 1)));
        assertEquals(List.of("0:0", "7:1"), faces, "the top lies inside the block");
    }

    @Test
    void theIconNumberIsHalfTheCoordinate() {
        CCModel model = CCModel.quadModel(4).generateBlock(0, new Cuboid6(0, 0, 0, 1, 1, 1), 0b111110);
        MultiIconTransformation.setIconIndex(model, 3);
        assertEquals(3, (int) model.verts[0].uv.u >> 1);
        UV uv = new UV(0.25, 0.5);
        new UVTranslation(4, 0).transform(uv);
        assertEquals(4.25, uv.u);
    }

    @Test
    void anOldHandlerGetsTheOldOrder() {
        List<Object> got = new ArrayList<>();
        PacketCustom$IServerPacketHandler old = (packet, handler, sender) -> got.add("called");
        ((PacketCustom.IServerPacketHandler) old).handlePacket(null, null, null);
        assertEquals(List.of("called"), got);
    }

    @Test
    void aTransformationWithOnlyTheOldShapes() {
        Transformation mirror = new VariableTransformation(new Matrix4()) {
            @Override
            public void apply(Vector3 vec) {
                vec.x = -vec.x;
            }

            @Override
            public Transformation inverse() {
                return this;
            }
        };
        ITransformation<Vector3, Transformation> general = mirror;
        Vector3 v = new Vector3(1, 2, 3);
        general.inverse().apply(v);
        assertEquals(-1, v.x);
    }

    @Test
    void streamsReturnThemselves() {
        MCOutputStreamWrapper out = new MCOutputStreamWrapper(new DataOutputStream(new ByteArrayOutputStream()));
        assertSame(out, out.writeCoord(1, 2, 3).writeByte(4));
        assertEquals(13, out.dataout.size());
    }
}
