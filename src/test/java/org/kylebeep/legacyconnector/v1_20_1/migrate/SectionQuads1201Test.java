package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Vertex1165;
import org.kylebeep.legacyconnector.v1_18_2.migrate.Render1182;

/** The translucent quads of a compiled section, taken by a mod's builder and sorted for another view (1.16's getState / restoreState). */
class SectionQuads1201Test {
    @Test
    void theBuilderAnswersTheVerticesSortedFromTheModsPoint() {
        int stride = DefaultVertexFormat.POSITION.getVertexSize();
        ByteBuffer vertices = ByteBuffer.allocateDirect(2 * 4 * stride).order(ByteOrder.nativeOrder());
        for (int q = 0; q < 2; q++) for (int v = 0; v < 4; v++) vertices.putFloat(q * 10).putFloat(v).putFloat(0);
        vertices.flip();
        CompatBufferBuilder.SortState state = SectionQuads1201.state(vertices, DefaultVertexFormat.POSITION,
                new Vector3f[] {new Vector3f(0, 0, 0), new Vector3f(10, 0, 0)}, VertexFormat.IndexType.SHORT);
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        for (int turn = 0; turn < 2; turn++) { // the state is kept and used again each frame
            assertEquals(4, firstIndex(builder, state, 0), "the far quad first");
            assertEquals(0, firstIndex(builder, state, 10));
        }
        builder.memory().close();
    }

    private static int firstIndex(CompatBufferBuilder builder, CompatBufferBuilder.SortState state, float x) {
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        builder.restoreSortState(state);
        Vertex1165.sortQuads(builder, x, 0, 0);
        Render1182.end(builder);
        MeshData mesh = Render1182.takeEnded(builder);
        try {
            assertEquals(8, mesh.drawState().vertexCount());
            assertEquals(12, mesh.drawState().indexCount());
            assertEquals(10.0F, mesh.vertexBuffer().getFloat(4 * DefaultVertexFormat.POSITION.getVertexSize()));
            return mesh.indexBuffer().getShort(0);
        } finally {
            mesh.close();
        }
    }
}
