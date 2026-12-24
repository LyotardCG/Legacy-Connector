package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.jupiter.api.Test;

/**
 * 1.17-1.18 {@code BufferUploader._end}: a buffer with its own index list (the indices after the vertices) draws with that list, the draw state
 * carrying its count and type; a sequential one (or one that is cut short) draws with its mode's sequential indices.
 */
class Render1182EndTest {
    private static final VertexFormat FORMAT = DefaultVertexFormat.POSITION_COLOR;   // 16 bytes a vertex

    /** Eight quad vertices, then a reversed index list of the two quads (12 short indices), as 1.18's sorted translucent buffers held them. */
    private static ByteBuffer sortedQuads() {
        ByteBuffer b = ByteBuffer.allocateDirect(8 * 16 + 12 * 2).order(ByteOrder.nativeOrder());
        for (int i = 0; i < 8 * 16; i++) b.put((byte) i);
        short[] reversed = {4, 5, 6, 6, 7, 4, 0, 1, 2, 2, 3, 0};
        for (short s : reversed) b.putShort(s);
        return b.flip();
    }

    @Test
    void ownIndexListIsKept() {
        ByteBuffer b = sortedQuads();
        Render1182.Layout l = Render1182.layout(b, VertexFormat.Mode.QUADS, FORMAT, 8, VertexFormat.IndexType.SHORT, 12, false);
        assertEquals(8, l.state().vertexCount());
        assertEquals(12, l.state().indexCount());
        assertEquals(VertexFormat.IndexType.SHORT, l.state().indexType());
        assertEquals(VertexFormat.Mode.QUADS, l.state().mode());
        assertEquals(128, l.vertexBytes());
        assertEquals(24, l.indexBytes());
        // the bytes end() copies into the mesh's index buffer are the caller's list, right after the vertices
        ByteBuffer indices = b.duplicate().order(ByteOrder.nativeOrder()).position(l.vertexBytes()).limit(l.vertexBytes() + l.indexBytes()).slice()
                .order(ByteOrder.nativeOrder());
        assertEquals(4, indices.getShort(0));
        assertEquals(0, indices.getShort(6 * 2));
        assertEquals(0, indices.getShort(11 * 2));
    }

    @Test
    void sequentialOrShortBuffersUseTheModesIndices() {
        Render1182.Layout seq = Render1182.layout(sortedQuads(), VertexFormat.Mode.QUADS, FORMAT, 8, VertexFormat.IndexType.SHORT, 12, true);
        assertEquals(0, seq.indexBytes());
        assertEquals(12, seq.state().indexCount());   // QUADS: 6 per 4 vertices
        assertEquals(VertexFormat.IndexType.least(8), seq.state().indexType());
        // the buffer ends before the index list: the vertices draw, with sequential indices
        ByteBuffer cut = sortedQuads().limit(8 * 16 + 4);
        assertEquals(0, Render1182.layout(cut, VertexFormat.Mode.QUADS, FORMAT, 8, VertexFormat.IndexType.SHORT, 12, false).indexBytes());
        // fewer whole vertices than announced: the caller's indices would point past them
        ByteBuffer few = sortedQuads().limit(6 * 16);
        Render1182.Layout l = Render1182.layout(few, VertexFormat.Mode.QUADS, FORMAT, 8, VertexFormat.IndexType.SHORT, 12, false);
        assertEquals(6, l.state().vertexCount());
        assertEquals(0, l.indexBytes());
        assertNull(Render1182.layout(ByteBuffer.allocateDirect(8), VertexFormat.Mode.QUADS, FORMAT, 8, VertexFormat.IndexType.SHORT, 12, false));
    }

    @Test
    void accessorSetsTheMeshsIndexBufferAndIsAClientMixin() throws Exception {
        var m = org.kylepitcock.legacyconnector.mixin.MeshDataIndexAccess.class.getDeclaredMethod("legacyconnector$setIndexBuffer",
                com.mojang.blaze3d.vertex.ByteBufferBuilder.Result.class);
        assertEquals("indexBuffer", m.getAnnotation(org.spongepowered.asm.mixin.gen.Accessor.class).value());
        String json = new String(Render1182EndTest.class.getClassLoader().getResourceAsStream("legacyconnector.mixins.json").readAllBytes());
        String client = json.substring(json.indexOf("\"client\""));
        assertTrue(client.contains("\"MeshDataIndexAccess\""), "listed with the client mixins");
    }
}
