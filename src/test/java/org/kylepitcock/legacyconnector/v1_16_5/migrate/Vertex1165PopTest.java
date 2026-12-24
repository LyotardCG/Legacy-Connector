package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.datafixers.util.Pair;
import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Render1182;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;

/** 1.16's builder.end() then builder.popNextBuffer(): the pop hands over what end() finished (a mod that builds its own vertex buffers). */
class Vertex1165PopTest {
    @Test
    void popAfterEndReturnsTheFinishedVertices() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        builder.vertex(0.0, 0.0, 0.0);
        builder.vertex(1.0, 0.0, 0.0);
        builder.vertex(1.0, 1.0, 0.0);
        builder.vertex(0.0, 1.0, 0.0);
        Render1182.end(builder);
        Pair<MeshData.DrawState, ByteBuffer> popped = Vertex1165.popNextBuffer(builder);
        assertEquals(4, popped.getFirst().vertexCount());
        assertEquals(4 * DefaultVertexFormat.POSITION.getVertexSize(), popped.getSecond().remaining());
        // nothing left: a second pop is empty, as 1.16's was with no buffer queued
        assertEquals(0, Vertex1165.popNextBuffer(builder).getFirst().vertexCount());
    }

    /**
     * VoxelMap's mesh: end(), the last entry of vertexCounts (count and format), the buffer sliced from 0 for count * stride bytes, then
     * discard(). An end() with no vertices still queues a draw of 0.
     */
    @Test
    void theQueueAndTheBufferShowWhatEndFinishedUntilDiscard() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int i = 0; i < 4; i++) builder.vertex(i, 2.0 * i, 0.5);
        Render1182.end(builder);
        java.util.List<MeshData.DrawState> queue = Vertex1165.vertexCounts(builder);
        MeshData.DrawState last = queue.get(queue.size() - 1);
        assertEquals(4, last.vertexCount());
        assertEquals(DefaultVertexFormat.POSITION, last.format());
        ByteBuffer slice = org.lwjgl.system.MemoryUtil.memSlice(Vertex1165.buffer(builder), 0, last.vertexCount() * last.format().getVertexSize());
        assertEquals(3.0F, slice.order(java.nio.ByteOrder.nativeOrder()).getFloat(3 * 12), 0.0F); // the 4th vertex's x
        builder.discard();
        assertNull(Render1182.peekEnded(builder));

        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        Render1182.end(builder);
        queue = Vertex1165.vertexCounts(builder);
        assertEquals(0, queue.get(queue.size() - 1).vertexCount());
        assertEquals(0, Vertex1165.buffer(builder).remaining());
    }

    /**
     * Xaero's MultiTextureRenderTypeRenderer: one builder finishes a draw per texture (end, begin again), then draws them one by one, a texture bound
     * before each. 1.16's builder queued the finished draws: each upload takes the oldest.
     */
    @Test
    void finishedDrawsQueueAndAreTakenOldestFirst() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        for (int draw = 1; draw <= 3; draw++) {
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            for (int i = 0; i < 4 * draw; i++) builder.vertex(draw, i, 0.0);
            Render1182.end(builder);
        }
        java.util.List<MeshData.DrawState> queue = Vertex1165.vertexCounts(builder);
        assertEquals(java.util.List.of(4, 8, 12), queue.stream().map(MeshData.DrawState::vertexCount).toList());
        for (int draw = 1; draw <= 3; draw++) {
            Pair<MeshData.DrawState, ByteBuffer> popped = Vertex1165.popNextBuffer(builder);
            assertEquals(4 * draw, popped.getFirst().vertexCount());
            assertEquals((float) draw, popped.getSecond().order(java.nio.ByteOrder.nativeOrder()).getFloat(0), 0.0F, "draw " + draw + "'s vertices");
        }
        assertEquals(0, Vertex1165.vertexCounts(builder).size());
    }
}
