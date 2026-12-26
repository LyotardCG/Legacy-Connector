package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.b3d.B3DLoader;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.b3d.B3DModel;
import org.junit.jupiter.api.Test;

/** Blitz3D models, which Forge read until 1.12.2: a file made here with one textured triangle. */
class B3DModel189Test {
    private static byte[] join(Object... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (Object part : parts) {
            if (part instanceof String s) {
                out.writeBytes(s.getBytes(StandardCharsets.US_ASCII));
                out.write(0);
            } else if (part instanceof byte[] b) {
                out.writeBytes(b);
            } else {
                ByteBuffer four = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN);
                out.writeBytes((part instanceof Integer i ? four.putInt(i) : four.putFloat((Float) part)).array());
            }
        }
        return out.toByteArray();
    }

    private static byte[] chunk(String tag, Object... parts) {
        byte[] body = join(parts);
        return join(tag.getBytes(StandardCharsets.US_ASCII), body.length, body);
    }

    private static byte[] file(int version) {
        byte[] vertices = chunk("VRTS", 1, 1, 2, 0F, 0F, 0F, 0F, 0F, 1F, 0F, 0F, 1F, 0F, 0F, 0F, 0F, 1F, 1F, 0F, 0F, 1F, 0F, 0F, 0F, 1F, 0F, 1F);
        byte[] mesh = chunk("MESH", 0, vertices, chunk("TRIS", 0, 0, 1, 2));
        byte[] node = chunk("NODE", "body", 1F, 2F, 3F, 1F, 1F, 1F, 1F, 0F, 0F, 0F, mesh, chunk("KEYS", 1, 1, 4F, 5F, 6F), chunk("ANIM", 0, 1, 20F));
        return chunk("BB3D", version, chunk("TEXS", "skin.png", 0, 2, 0F, 0F, 1F, 1F, 0F),
                chunk("BRUS", 1, "paint", 1F, 0.5F, 0F, 1F, 0F, 1, 0, 0), chunk("XTRA", 7), node);
    }

    private static B3DModel read(byte[] file) throws IOException {
        return new B3DModel.Parser(new ByteArrayInputStream(file)).parse();
    }

    @Test
    void aTriangleWithItsTextureAndNode() throws IOException {
        B3DModel model = read(file(1));
        assertEquals("skin.png", model.getTextures().get(0).getPath());
        assertEquals(0.5F, model.getBrushes().get(0).getColor().y);
        assertSame(model.getTextures().get(0), model.getBrushes().get(0).getTextures().get(0));
        assertEquals("body", model.getRoot().getName());
        assertEquals(3.0F, model.getRoot().getPos().z);
        assertSame(model.getRoot(), model.getMeshes().get("body"));
        var mesh = (B3DModel.Mesh) model.getRoot().getKind();
        assertEquals(1, mesh.getFaces().size());
        assertEquals(1.0F, mesh.getFaces().get(0).getV2().getTexCoords()[0].x);
        assertSame(model.getBrushes().get(0), mesh.getFaces().get(0).getBrush());
    }

    /** As in Forge: the later of two keys of a frame counts alone, though each has only a part of the placement. */
    @Test
    void aLaterKeyTakesThePlaceOfTheOneBefore() throws IOException {
        byte[] node = chunk("NODE", "body", 1F, 2F, 3F, 1F, 1F, 1F, 1F, 0F, 0F, 0F, chunk("KEYS", 1, 1, 4F, 5F, 6F), chunk("KEYS", 2, 1, 2F, 2F, 2F),
                chunk("ANIM", 0, 1, 20F));
        var root = read(chunk("BB3D", 1, node)).getRoot();
        var key = root.getAnimation().getKeys().get(1, root);
        assertNull(key.getPos());
        assertEquals(2.0F, key.getScale().x);
    }

    @Test
    void aFrameMovesANodeFromItsPlaceToTheKeys() throws IOException {
        var root = read(file(1)).getRoot();
        var moved = B3DLoader.B3DState.getNodeMatrix(root.getAnimation(), root, 1).getMatrix();
        assertEquals("3.0 3.0 3.0", moved.m03 + " " + moved.m13 + " " + moved.m23);
        var still = new B3DLoader.B3DState(root.getAnimation(), 0).getNodeMatrix(root).getMatrix();
        assertEquals("0.0 0.0 0.0", still.m03 + " " + still.m13 + " " + still.m23);
    }

    @Test
    void anotherMajorVersionOrACutFileIsRefused() {
        assertThrows(IOException.class, () -> read(file(100)));
        byte[] whole = file(1);
        assertThrows(IOException.class, () -> read(java.util.Arrays.copyOf(whole, whole.length - 3)));
    }
}
