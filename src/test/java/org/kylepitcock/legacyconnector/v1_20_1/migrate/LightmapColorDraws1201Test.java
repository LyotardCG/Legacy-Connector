package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * POSITION_TEX_LIGHTMAP_COLOR draws: under a shader pack (the layer's program, which Iris skips) or with a POSITION_TEX_COLOR program they are drawn
 * as the same vertices without the lightmap element, with position_tex_color, whose code the 1.17-1.20.4 program shares.
 */
class LightmapColorDraws1201Test {
    private static final VertexFormat F = DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR;

    private static final class Recorder implements VertexConsumer {
        final List<String> calls = new ArrayList<>();

        @Override public VertexConsumer addVertex(float x, float y, float z) { calls.add("v " + x + " " + y + " " + z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { calls.add("c " + r + " " + g + " " + b + " " + a); return this; }
        @Override public VertexConsumer setUv(float u, float v) { calls.add("uv " + u + " " + v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { calls.add("uv1"); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { calls.add("uv2"); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { calls.add("n"); return this; }
    }

    /** One vertex as BufferBuilder writes it: floats, the lightmap as two shorts, the colour as an ABGR int (red byte first). */
    private static void put(ByteBuffer b, int at, float x, float y, float z, float u, float v, int light, int r, int g, int bl, int a) {
        b.putFloat(at + F.getOffset(VertexFormatElement.POSITION), x).putFloat(at + F.getOffset(VertexFormatElement.POSITION) + 4, y)
                .putFloat(at + F.getOffset(VertexFormatElement.POSITION) + 8, z);
        b.putFloat(at + F.getOffset(VertexFormatElement.UV0), u).putFloat(at + F.getOffset(VertexFormatElement.UV0) + 4, v);
        b.putShort(at + F.getOffset(VertexFormatElement.UV2), (short) light).putShort(at + F.getOffset(VertexFormatElement.UV2) + 2, (short) light);
        b.putInt(at + F.getOffset(VertexFormatElement.COLOR), a << 24 | bl << 16 | g << 8 | r);
    }

    @Test
    void theVerticesKeepPositionUvAndColourWithoutTheLightmap() {
        assertEquals(28, F.getVertexSize());
        ByteBuffer b = ByteBuffer.allocate(4 + 2 * 28).order(ByteOrder.nativeOrder());
        put(b, 4, 1, 2, 3, 0.25F, 0.5F, 240, 10, 20, 30, 200);
        put(b, 32, -1, 0, 7.5F, 1, 0, 15, 255, 0, 128, 0);
        b.position(4); // a mesh's buffer is a view that need not start at 0
        Recorder out = new Recorder();
        LightmapColorDraws1201.repack(b, F, 2, out);
        assertEquals(List.of("v 1.0 2.0 3.0", "uv 0.25 0.5", "c 10 20 30 200", "v -1.0 0.0 7.5", "uv 1.0 0.0", "c 255 0 128 0"), out.calls);
    }

    @Test
    void theRule() {
        assertTrue(LightmapColorDraws1201.needsRepack(true, true, F), "the layer's program under a pack's level render: Iris would skip it");
        assertFalse(LightmapColorDraws1201.needsRepack(true, false, F), "the layer's program without a pack draws the format as it is");
        assertTrue(LightmapColorDraws1201.needsRepack(false, false, DefaultVertexFormat.POSITION_TEX_COLOR), "position_tex_color's attribute order");
        assertTrue(LightmapColorDraws1201.needsRepack(false, true, DefaultVertexFormat.POSITION_TEX_COLOR), "Iris's program for that getter");
        assertFalse(LightmapColorDraws1201.needsRepack(false, false, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP), "another program: as before");
    }

    private static String code(String path) throws IOException {
        try (InputStream in = LightmapColorDraws1201Test.class.getResourceAsStream(path)) {
            String s = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return s.replaceAll("//[^\n]*", "").replaceAll("\\s+", " ");
        }
    }

    @Test
    void theProgramDoesNotApplyTheLightmap() throws IOException {
        // what makes dropping the element faithful: position_tex_color's computation, UV2 read by nothing
        String vsh = code("/assets/legacyconnector/shaders/core/position_tex_lightmap_color.vsh");
        String fsh = code("/assets/legacyconnector/shaders/core/position_tex_lightmap_color.fsh");
        assertEquals(1, vsh.split("UV2", -1).length - 1, "declared only");
        assertTrue(fsh.contains("vec4 color = texture(Sampler0, texCoord0) * vertexColor; if (color.a < 0.1) discard; fragColor = color * ColorModulator;"), fsh);
    }
}
