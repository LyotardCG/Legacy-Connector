package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class CompatBufferBuilderTest {

    private static final class CapturingDraw implements Consumer<MeshData> {
        private MeshData drawn;

        @Override
        public void accept(MeshData mesh) {
            drawn = mesh;
        }
    }

    @Test
    void renderTypeCompatibilityPathSortsTranslucentQuadsBeforeDrawing() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        CapturingDraw draw = new CapturingDraw();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        builder.vertex(0.0, 0.0, 0.0);
        builder.vertex(1.0, 0.0, 0.0);
        builder.vertex(1.0, 1.0, 0.0);
        builder.vertex(0.0, 1.0, 0.0);

        try {
            CompatBufferBuilder.drawWithRenderType(builder, true, VertexSorting.DISTANCE_TO_ORIGIN, draw);

            assertNotNull(draw.drawn, "the draw callback must receive the built mesh");
            assertNotNull(draw.drawn.indexBuffer(), "translucent quad indices must be sorted before draw");
        } finally {
            if (draw.drawn != null) draw.drawn.close();
            builder.discard();
        }
    }

    @Test
    void nonSortingRenderTypeDrawsWithoutCreatingSortedIndices() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        CapturingDraw draw = new CapturingDraw();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        builder.vertex(0.0, 0.0, 0.0);
        builder.vertex(1.0, 0.0, 0.0);
        builder.vertex(1.0, 1.0, 0.0);
        builder.vertex(0.0, 1.0, 0.0);

        try {
            CompatBufferBuilder.drawWithRenderType(builder, false, VertexSorting.DISTANCE_TO_ORIGIN, draw);

            assertNotNull(draw.drawn, "the draw callback must receive the built mesh");
            org.junit.jupiter.api.Assertions.assertNull(draw.drawn.indexBuffer(),
                    "non-translucent layers should not allocate sorted quad indices");
        } finally {
            if (draw.drawn != null) draw.drawn.close();
            builder.discard();
        }
    }

    /** A mod builder that halves every vertex's alpha through 1.20.1's {@code color(r, g, b, a)} (a ghost-block renderer). */
    private static final class HalfAlpha extends CompatBufferBuilder {
        int fullVertices;

        HalfAlpha() {
            super(256);
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer color(int r, int g, int b, int a) {
            return super.color(r, g, b, a / 2);
        }

        @Override
        public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            fullVertices++;
            super.vertex(x, y, z, r, g, b, a / 2, u, v, overlay, light, nx, ny, nz);
        }
    }

    private static int alphaOfFirstVertex(MeshData mesh) {
        java.nio.ByteBuffer data = mesh.vertexBuffer();
        return data.get(data.position() + 15) & 0xFF;
    }

    @Test
    void aSubclassOverrideOfColorSeesTheModernColorCalls() {
        HalfAlpha builder = new HalfAlpha();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 4; i++) builder.addVertex(i, 0, 0).setColor(255, 255, 255, 200);
        MeshData mesh = builder.end();
        try {
            assertNotNull(mesh);
            org.junit.jupiter.api.Assertions.assertEquals(100, alphaOfFirstVertex(mesh), "setColor reaches the override of color(r, g, b, a)");
        } finally {
            mesh.close();
            builder.discard();
        }
    }

    @Test
    void theBlockRenderersPackedVertexGoesThroughTheFullLegacyVertex() {
        HalfAlpha builder = new HalfAlpha();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 4; i++) builder.addVertex(i, 0, 0, 0xC8FFFFFF, 0, 0, 0, 0, 0, 1, 0);
        MeshData mesh = builder.end();
        try {
            org.junit.jupiter.api.Assertions.assertEquals(4, builder.fullVertices, "putBulkData's vertices reach vertex(x, y, z, r, g, b, a, ...)");
            assertTrue(Math.abs(alphaOfFirstVertex(mesh) - 100) <= 1, "half of 200 (float colour, as 1.20.1 wrote it)");
        } finally {
            mesh.close();
            builder.discard();
        }
    }

    @Test
    void legacyBuildingAliasTracksTheActiveBuffer() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);

        assertFalse(builder.building());
        assertFalse(builder.isBuilding());

        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);

        assertTrue(builder.building());
        assertTrue(builder.isBuilding());

        builder.discard();

        assertFalse(builder.building());
        assertFalse(builder.isBuilding());
    }

    /** A 1.20.1 subclass that draws its quads front to back: it reverses the order the sorting gives (an override of putSortedQuadIndices). */
    private static final class FrontToBack extends CompatBufferBuilder {
        FrontToBack(int capacity) {
            super(capacity);
        }

        @Override
        public void putSortedQuadIndices(VertexFormat.IndexType indexType) {
            int[] order = sorting.sort(sortingPoints);
            it.unimi.dsi.fastutil.ints.IntConsumer out = intConsumer(nextElementByte, indexType);
            for (int i = order.length - 1; i >= 0; i--) {
                int q = order[i] * mode.primitiveStride;
                out.accept(q);
                out.accept(q + 1);
                out.accept(q + 2);
                out.accept(q + 2);
                out.accept(q + 3);
                out.accept(q);
            }
        }
    }

    /** Two quads facing the origin: quad 0 at z = 1, quad 1 at z = 10. */
    private static void twoQuads(CompatBufferBuilder builder) {
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (double z : new double[] {1.0, 10.0}) {
            builder.vertex(0.0, 0.0, z);
            builder.vertex(1.0, 0.0, z);
            builder.vertex(1.0, 1.0, z);
            builder.vertex(0.0, 1.0, z);
        }
    }

    private static int firstIndex(MeshData mesh) {
        assertNotNull(mesh.indexBuffer(), "a sorted batch has an index buffer");
        return mesh.drawState().indexType() == VertexFormat.IndexType.SHORT ? mesh.indexBuffer().getShort(0) : mesh.indexBuffer().getInt(0);
    }

    @Test
    void aSortedBatchIsSortedWhenItEnds() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        twoQuads(builder);
        builder.setQuadSorting(VertexSorting.DISTANCE_TO_ORIGIN);
        MeshData mesh = builder.end();
        try {
            assertEquals(4, firstIndex(mesh), "the far quad is drawn first");
        } finally {
            mesh.close();
            builder.discard();
        }
    }

    @Test
    void aSubclassOverrideOfPutSortedQuadIndicesDecidesTheOrder() {
        CompatBufferBuilder builder = new FrontToBack(256);
        twoQuads(builder);
        builder.setQuadSorting(VertexSorting.DISTANCE_TO_ORIGIN);
        MeshData mesh = builder.end();
        try {
            assertEquals(0, firstIndex(mesh), "the override draws the near quad first");
        } finally {
            mesh.close();
            builder.discard();
        }
    }

    @Test
    void aRestoredSortStateEndsAsTheSameQuadsSortedAgain() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        twoQuads(builder);
        builder.setQuadSorting(VertexSorting.DISTANCE_TO_ORIGIN);
        CompatBufferBuilder.SortState state = builder.getSortState();
        MeshData first = builder.end();
        assertEquals(4, firstIndex(first));
        first.close();

        builder.restoreSortState(state);
        builder.setQuadSorting(VertexSorting.byDistance(0.0F, 0.0F, 20.0F));
        CompatBufferBuilder.SortState next = builder.getSortState();
        MeshData again = builder.end();
        try {
            assertNotNull(again, "a restored state ends as a mesh");
            assertEquals(8, again.drawState().vertexCount(), "the same vertices");
            assertEquals(0, firstIndex(again), "seen from z = 20 the quad at z = 1 is the far one");
            assertNotNull(next.vertices, "the state asked for after the restore holds the batch again");
        } finally {
            again.close();
            builder.discard();
        }
    }

    @Test
    void unsortedBatchesKeepSequentialIndices() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        twoQuads(builder);
        MeshData mesh = builder.end();
        try {
            org.junit.jupiter.api.Assertions.assertNull(mesh.indexBuffer());
        } finally {
            mesh.close();
            builder.discard();
        }
    }

    @Test
    void indicesOfAnotherShapeGiveNoQuadOrder() {
        assertArrayEquals(new int[] {1, 0}, CompatBufferBuilder.quadOrder(it.unimi.dsi.fastutil.ints.IntArrayList.of(4, 5, 6, 6, 7, 4, 0, 1, 2, 2, 3, 0), 2, 4));
        assertNull(CompatBufferBuilder.quadOrder(it.unimi.dsi.fastutil.ints.IntArrayList.of(0, 1, 2, 0, 2, 3, 4, 5, 6, 4, 6, 7), 2, 4));
        assertNull(CompatBufferBuilder.quadOrder(it.unimi.dsi.fastutil.ints.IntArrayList.of(0, 1, 2, 2, 3, 0), 2, 4));
    }

    /**
     * 1.16.5's opened members a mod uses next to its raw writes: {@code vertices} counts what was written (the mod takes {@code vertices - 1} as the
     * index of the vertex it just wrote), {@code ensureCapacity} has nothing to grow, and Forge's {@code getVertexBuilder()} is the builder itself.
     */
    @Test
    void the1165VertexCounterCapacityAndVertexBuilderAnswerAs1165Did() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        builder.ensureCapacity(DefaultVertexFormat.POSITION.getVertexSize());
        builder.vertex(0.0, 0.0, 0.0);
        builder.endVertex();
        assertEquals(1, builder.vertices);
        builder.vertex(1.0, 0.0, 0.0);
        builder.endVertex();
        assertEquals(2, builder.vertices);
        assertSame(builder, builder.getVertexBuilder());
        builder.discard();
    }
}
