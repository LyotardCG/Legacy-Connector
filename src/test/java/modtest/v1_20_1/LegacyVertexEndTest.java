package modtest.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MixinTargetCompat;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.VertexCompat;

/**
 * A legacy mod's own vertex consumer, in a package outside the layer (as a translated mod's class is): 1.20.1 methods plus the bridges the loader
 * adds (VertexConsumerBridge1201), whose {@code setNormal} ends the vertex for 1.21.1 callers.
 */
class LegacyVertexEndTest {
    public static final class ModConsumer implements VertexConsumer {
        int started;
        int ended;
        float nx;

        public VertexConsumer vertex(double x, double y, double z) { started++; return this; }
        public VertexConsumer normal(float x, float y, float z) { nx = x; return this; }
        public void endVertex() { ended++; }

        // bridges as the loader adds them
        @Override public VertexConsumer addVertex(float x, float y, float z) { return vertex(x, y, z); }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { normal(x, y, z); endVertex(); return this; }
    }

    @Test
    void aLegacyCallerEndsEachVertexOnce() {
        ModConsumer c = new ModConsumer();
        for (int i = 0; i < 4; i++) {
            VertexCompat.vertex(c, 0, 0, 0);
            VertexCompat.normal(c, 0.5F, 0, 1);
            VertexCompat.endVertex(c);
        }
        assertEquals(4, c.started);
        assertEquals(4, c.ended, "the bridge ending the vertex after the normal and the caller's endVertex() each counted one");
        assertEquals(0.5F, c.nx);
    }

    @Test
    void aModernCallerStillGetsItsVerticesEnded() {
        ModConsumer c = new ModConsumer();
        c.addVertex(0, 0, 0).setNormal(0, 1, 0);
        assertEquals(1, c.ended);
    }

    @Test
    void sequentialIndexUntilTheQuadsAreSorted() {
        MeshData.DrawState state = new MeshData.DrawState(DefaultVertexFormat.BLOCK, 4, 6, VertexFormat.Mode.QUADS, VertexFormat.IndexType.SHORT);
        MeshData.DrawState equal = new MeshData.DrawState(DefaultVertexFormat.BLOCK, 4, 6, VertexFormat.Mode.QUADS, VertexFormat.IndexType.SHORT);
        assertTrue(MixinTargetCompat.sequentialIndex(state));
        MixinTargetCompat.markSortedIndices(state);
        assertFalse(MixinTargetCompat.sequentialIndex(state));
        assertTrue(MixinTargetCompat.sequentialIndex(equal), "by identity: an equal draw state of an unsorted mesh stays sequential");
    }
}
