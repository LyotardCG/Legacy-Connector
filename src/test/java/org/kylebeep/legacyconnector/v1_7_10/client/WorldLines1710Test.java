package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Lines in the world as GL drew them: with the bound texture along them, glLineWidth pixels wide, and blended as light when the mod asked for that. */
class WorldLines1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final int W = 800, H = 600;

    private static double[] vertex(double x, double y, double z, double v) {
        double[] a = new double[LegacyVertices.STRIDE];
        a[0] = x;
        a[1] = y;
        a[2] = z;
        a[4] = v;
        return a;
    }

    private static double[] pixel(Matrix4f view, Matrix4f projection, double[] v) {
        Vector4f c = projection.transform(view.transform(new Vector4f((float) v[0], (float) v[1], (float) v[2], 1)));
        return new double[] {c.x / c.w * W / 2, c.y / c.w * H / 2};
    }

    @Test
    void aStripIsAsWideAsTheLineAtBothEndsAndKeepsTheTexture() {
        Matrix4f view = new Matrix4f().rotateY(0.4F).rotateX(0.2F).scale(0.5F), projection = new Matrix4f().perspective(1.2F, (float) W / H, 0.05F, 100);
        double[] a = vertex(0, 0, -3, 0), b = vertex(2, 5, -14, 1);
        double[][] c = new LineStrip(view, projection, 5, W, H).corners(a, b);
        for (int end = 0; end < 2; end++) {
            double[] p = pixel(view, projection, c[end * 2]), q = pixel(view, projection, c[end * 2 + 1]);
            assertEquals(5, Math.hypot(p[0] - q[0], p[1] - q[1]), 0.05, "pixels across end " + end);
        }
        assertArrayEquals(new double[] {0, 0, 1, 1}, new double[] {c[0][4], c[1][4], c[2][4], c[3][4]});
    }

    @Test
    void aLineThatStartsBehindTheEyeIsCut() {
        Matrix4f view = new Matrix4f(), projection = new Matrix4f().perspective(1.2F, (float) W / H, 0.05F, 100);
        LineStrip strip = new LineStrip(view, projection, 1, W, H);
        double[][] c = strip.corners(vertex(0, 1, 5, 0), vertex(1, 1, -5, 1));
        assertNotNull(c);
        assertTrue(c[0][2] < 0 && c[1][2] < 0, "the near end lies before the eye");
        assertEquals(0.505, c[0][4], 0.001);
        assertNull(strip.corners(vertex(0, 1, 5, 0), vertex(1, 1, 2, 1)));
    }

    /** The render types a line goes to; {@code lastV}: how far the texture runs along it. */
    private static Set<String> types(boolean additive, double lastV) {
        Set<String> types = new TreeSet<>();
        VertexConsumer nowhere = (VertexConsumer) java.lang.reflect.Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(), new Class<?>[] {VertexConsumer.class},
                (proxy, method, args) -> VertexConsumer.class.isAssignableFrom(method.getReturnType()) ? proxy : null);
        MultiBufferSource buffers = type -> {
            types.add(type.toString());
            return nowhere;
        };
        RenderContext.beginWorld(new PoseStack(), buffers, 0, OverlayTexture.NO_OVERLAY);
        try {
            RenderContext.bindTexture(ResourceLocation.withDefaultNamespace("textures/block/stone.png"));
            RenderContext.setBlend(true);
            RenderContext.setBlendFunc(770, additive ? 1 : 771);
            var st = RenderContext.class.getDeclaredMethod("st");
            st.setAccessible(true);
            List<double[]> ends = List.of(vertex(0, 0, -3, 0), vertex(1, 0, -3, lastV));
            LineStrip camera = new LineStrip(new Matrix4f(), new Matrix4f().perspective(1.2F, (float) W / H, 0.05F, 100), 1, W, H);
            LegacyVertices.line((RenderContext.State) st.invoke(null), new LegacyVertices.Snapshot(LegacyVertices.GL_LINES, ends, 0, 1, 0, false),
                    ends.get(0), ends.get(1), camera);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        } finally {
            RenderContext.setBlend(false);
            RenderContext.setBlendFunc(770, 771);
            RenderContext.end();
        }
        return types;
    }

    @Test
    void aTextureAlongTheLineIsDrawn() {
        assertTrue(types(false, 1).toString().contains("stone.png"), () -> types(false, 1).toString());
        assertTrue(types(false, 0).toString().contains("legacyconnector_lines"), () -> types(false, 0).toString());
    }

    @Test
    void anAdditiveLineIsLight() {
        assertTrue(types(true, 0).toString().contains("lightning_transparency"), () -> types(true, 0).toString());
        assertTrue(types(false, 0).toString().contains("translucent_transparency"));
    }
}
