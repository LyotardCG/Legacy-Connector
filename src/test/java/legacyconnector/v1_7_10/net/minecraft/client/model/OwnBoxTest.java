package legacyconnector.v1_7_10.net.minecraft.client.model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A box whose class draws it (Tabula 5 models: an empty box with quads of its own) shows those quads, recorded once per scale. */
class OwnBoxTest {
    @BeforeAll
    static void client() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
    }

    private static final ModelBase MODEL = new ModelBase() {};

    private static ModelRenderer part() {
        return new ModelRenderer(MODEL, 0, 0);
    }

    /** One quad of 1.5 x 1 pixels, like a box with fractional sizes; counts its draws. */
    private static class Own extends ModelBox {
        int renders;

        Own() {
            super(part(), 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }

        @Override
        public void render(Tessellator t, float scale) {
            renders++;
            t.startDrawingQuads();
            t.setNormal(0, 0, 1);
            t.addVertexWithUV(0, 0, 0, 0, 0);
            t.addVertexWithUV(1.5 * scale, 0, 0, 1, 0);
            t.addVertexWithUV(1.5 * scale, scale, 0, 1, 1);
            t.addVertexWithUV(0, scale, 0, 0, 1);
            t.draw();
        }
    }

    private static final class Coloured extends Own {
        @Override
        public void render(Tessellator t, float scale) {
            t.startDrawingQuads();
            t.setColorOpaque(255, 0, 0);
            for (int i = 0; i < 4; i++) t.addVertexWithUV(i, 0, 0, 0, 0);
            t.draw();
        }
    }

    @Test
    void thePlainBoxIsDrawnAsBefore() {
        assertFalse(new ModelBox(part(), 0, 0, 0, 0, 0, 4, 4, 4, 0).mcc$drawsItself());
        assertTrue(new Own().mcc$drawsItself());
    }

    @Test
    void aBoxIsRecordedOncePerScale() {
        Own box = new Own();
        assertTrue(box.mcc$record(0.0625F));
        assertTrue(box.mcc$record(0.0625F));
        assertEquals(1, box.renders);
        assertEquals(1.5F * 0.0625F, widest(box), 1e-6F);
        assertTrue(box.mcc$record(1.0F));
        assertEquals(2, box.renders);
        assertEquals(1.5F, widest(box), 1e-6F);
    }

    @Test
    void aBoxWithItsOwnColoursIsNotRecorded() {
        assertFalse(new Coloured().mcc$record(1.0F));
    }

    @Test
    void theRecorderKeepsPositionTextureAndNormal() {
        var recorder = new Tessellator.mcc$Recorder();
        assertNull(recorder.quads(), "nothing drawn");
        new Own().render(recorder, 1.0F);
        float[] q = recorder.quads();
        assertEquals(32, q.length);
        assertArrayEquals(new float[] {1.5F, 1, 0, 1, 1, 0, 0, 1}, java.util.Arrays.copyOfRange(q, 16, 24), 1e-6F);
    }

    private static float widest(ModelBox box) {
        List<Float> xs = new ArrayList<>();
        box.mcc$drawRecorded(new PoseStack().last(), new VertexConsumer() {
            @Override public VertexConsumer addVertex(float x, float y, float z) { xs.add(x); return this; }
            @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
            @Override public VertexConsumer setUv(float u, float v) { return this; }
            @Override public VertexConsumer setUv1(int u, int v) { return this; }
            @Override public VertexConsumer setUv2(int u, int v) { return this; }
            @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        }, 0, 0, -1);
        assertEquals(4, xs.size());
        return xs.stream().max(Float::compare).get();
    }
}
