package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.RenderStateShard;
import org.junit.jupiter.api.Test;

/** Shader shards 1.21.1 dropped (ATM8 client run 31: read as null, a mod's render type failed on the first frame) have stand-ins. */
class RemovedShaderShardsTest {
    @Test
    void positionColorTexHasOneShard() {
        RenderStateShard.ShaderStateShard shard = PositionColorTexClient1201.shaderShard();
        assertNotNull(shard);
        assertSame(shard, PositionColorTexClient1201.shaderShard());
    }

    /**
     * 1.20.1's POSITION_COLOR_TEX keeps its element order: a buffer feeds element i to attribute i, so the reordered POSITION_TEX_COLOR stand-in gave a
     * program of the BLOCK order (position, colour, uv) the uv as colour, and the draw showed nothing.
     */
    @Test
    void positionColorTexKeepsTheLegacyOrder() {
        var format = PositionColorTexClient1201.format();
        assertEquals(java.util.List.of(VertexFormatElement.POSITION, VertexFormatElement.COLOR, VertexFormatElement.UV0), format.getElements());
        assertEquals(java.util.List.of("Position", "Color", "UV0"), format.getElementAttributeNames());
    }

    @Test
    void positionColorTexRowsUseTheLayerFormatAndShard() throws Exception {
        int format = 0, shards = 0;
        for (String line : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mc-fields.tsv"), StandardCharsets.UTF_8)) {
            String[] a = line.split("\t");
            if (line.startsWith("#") || a.length < 6) continue;
            if (a[1].equals("POSITION_COLOR_TEX")) {
                assertEquals("PositionColorTexClient1201.format", a[5]);
                format++;
            }
            if (a[1].equals("POSITION_COLOR_TEX_SHADER")) {
                assertEquals("PositionColorTexClient1201.shaderShard", a[5]);
                shards++;
            }
        }
        assertEquals(1, format);
        assertEquals(2, shards);
    }

    @Test
    void renamedShardsExist() throws Exception {
        for (String line : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mc-fields.tsv"), StandardCharsets.UTF_8)) {
            String[] a = line.split("\t");
            if (line.startsWith("#") || a.length < 6 || !a[0].equals("net/minecraft/client/renderer/RenderStateShard") || !a[2].contains("ShaderStateShard")) continue;
            if (a[3].equals("-")) continue;
            var field = RenderStateShard.class.getDeclaredField(a[3]);
            assertTrue(java.lang.reflect.Modifier.isStatic(field.getModifiers()), a[3]);
        }
    }
}
