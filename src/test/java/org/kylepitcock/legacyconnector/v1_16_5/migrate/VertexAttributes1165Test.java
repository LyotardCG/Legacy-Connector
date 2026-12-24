package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class VertexAttributes1165Test {
    /** A 1.16 mod's buffer of position, colour, texture and normal (padded), as Forge 36 built it: no lightmap or overlay coordinate. */
    private static final VertexFormat MOD_BUFFER = VertexFormat.builder().add("Position", VertexFormatElement.POSITION)
            .add("Color", VertexFormatElement.COLOR).add("UV0", VertexFormatElement.UV0).add("Normal", VertexFormatElement.NORMAL).padding(1).build();

    @Test
    void theBlockShaderReadsTheBufferByNameAndTheLightmapFromGlsCurrentValue() {
        VertexAttributes1165.Source[] plan = VertexAttributes1165.plan(DefaultVertexFormat.BLOCK, MOD_BUFFER);
        assertArrayEquals(new String[] {"Position", "Color", "UV0", "UV2", "Normal"}, Arrays.stream(plan).map(VertexAttributes1165.Source::name).toArray());
        assertArrayEquals(new int[] {0, 12, 16, -1, 24}, Arrays.stream(plan).mapToInt(VertexAttributes1165.Source::offset).toArray(),
                "normals from the buffer's own offset, not in the lightmap's place");
        assertFalse(plan[3].fromBuffer());
        assertEquals(VertexFormatElement.UV2, plan[3].element());
    }

    @Test
    void onlyDifferentFormatsAreRepointed() {
        assertTrue(VertexAttributes1165.needed(DefaultVertexFormat.BLOCK, MOD_BUFFER));
        assertFalse(VertexAttributes1165.needed(DefaultVertexFormat.BLOCK, DefaultVertexFormat.BLOCK));
        assertFalse(VertexAttributes1165.needed(null, MOD_BUFFER));
        assertFalse(VertexAttributes1165.needed(DefaultVertexFormat.BLOCK, null));
    }

    @Test
    void glMultiTexCoordSetsEachUnitsCurrentCoordinate() {
        GlFixed1165.multiTexCoord2f(0x84C2, 240.0F, 176.0F); // GL_TEXTURE2: 1.16's lightmap unit
        GlFixed1165.multiTexCoord2f(0x84C1, 0.0F, 10.0F); // GL_TEXTURE1: the overlay unit
        assertEquals(240.0F, GlFixed1165.currentTexCoordS(2));
        assertEquals(176.0F, GlFixed1165.currentTexCoordT(2));
        assertEquals(10.0F, GlFixed1165.currentTexCoordT(1));
        assertEquals(0.0F, GlFixed1165.currentTexCoordS(7), "a unit the layer does not track reads GL's initial 0");
    }
}
