package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import org.junit.jupiter.api.Test;

/** 1.16's draw state mode (the GL constant) and usage names (Blaze1165). */
class Blaze1165Test {
    @Test
    void aDrawStateAnswersTheGlModeItsBuilderBeganWith() {
        for (int gl : new int[] {1, 3, 4, 5, 6, 7}) {
            VertexFormat.Mode mode = Render1165.mode(gl, DefaultVertexFormat.POSITION_COLOR);
            assertEquals(gl, Blaze1165.drawStateMode(new MeshData.DrawState(DefaultVertexFormat.POSITION_COLOR, 4, 6, mode, VertexFormat.IndexType.SHORT)));
        }
    }

    @Test
    void aUsageIsNamedAs116NamedIt() {
        assertEquals("Position", Blaze1165.usageName(VertexFormatElement.Usage.POSITION));
        assertEquals("Vertex Color", Blaze1165.usageName(VertexFormatElement.Usage.COLOR));
    }
}
