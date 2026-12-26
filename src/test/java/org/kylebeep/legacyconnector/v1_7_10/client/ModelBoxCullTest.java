package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Model boxes in the world follow GL_CULL_FACE: the two faces of a box without thickness lie in one plane and flickered through each other (#151). */
class ModelBoxCullTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** Vertices drawn with and without culling by {@code draw} in a world context. */
    private static Map<String, Integer> drawn(Runnable draw) {
        Map<String, Integer> count = new TreeMap<>();
        MultiBufferSource buffers = type -> new Counter(count, type.toString().contains("legacy_cull_1029_2305") ? "culled" : "both");
        RenderContext.beginWorld(new PoseStack(), buffers, 0, OverlayTexture.NO_OVERLAY);
        try {
            draw.run();
        } finally {
            RenderContext.end();
        }
        return count;
    }

    private static void part1710() {
        var part = new legacyconnector.v1_7_10.net.minecraft.client.model.ModelRenderer(new legacyconnector.v1_7_10.net.minecraft.client.model.ModelBase() {});
        part.addBox(-7, 0, -14, 14, 0, 14);
        part.addBox(0, 0, 0, 1, 1, 1);
        part.render(0.0625F);
    }

    private static void part1122() {
        var part = new legacyconnector.v1_12_2.net.minecraft.client.model.ModelRenderer(new legacyconnector.v1_12_2.net.minecraft.client.model.ModelBase() {});
        part.addBox(-7, 0, -14, 14, 0, 14);
        part.addBox(0, 0, 0, 1, 1, 1);
        part.render(0.0625F);
    }

    private static final List<Runnable> PARTS = List.of(ModelBoxCullTest::part1710, ModelBoxCullTest::part1122);

    @Test
    void boxesFollowTheStateTheRendererSet() {
        for (Runnable part : PARTS) {
            assertEquals(Map.of("culled", 48), drawn(() -> {
                RenderContext.setCull(true);
                part.run();
                RenderContext.setCull(false);
            }));
            assertEquals(Map.of("both", 48), drawn(part));
        }
    }

    @Test
    void aTileRendererThatSetsNothingShowsOneFaceOfAFlatBox() {
        for (Runnable part : PARTS) {
            assertEquals(Map.of("both", 24, "culled", 24), drawn(() -> {
                RenderContext.startCulled();
                part.run();
            }));
            // saved and put back between
            assertEquals(Map.of("both", 24, "culled", 24), drawn(() -> {
                RenderContext.startCulled();
                RenderContext.pushAttrib(0x2000 /* GL_ENABLE_BIT */);
                RenderContext.setCull(false);
                RenderContext.popAttrib();
                part.run();
            }));
            // glDisable(GL_CULL_FACE), as a living entity's renderer does: both faces, as the old game drew them
            assertEquals(Map.of("both", 48), drawn(() -> {
                RenderContext.startCulled();
                RenderContext.setCull(false);
                part.run();
            }));
            // nothing of it outlives the context
            assertEquals(Map.of("both", 48), drawn(part));
        }
    }

    /** The far side of a blended box would shine through its near one; a renderer that switched culling off (a living entity's) keeps both. */
    @Test
    void blendedBoxesShowTheirNearFacesOnly() {
        for (Runnable part : PARTS) {
            for (int dst : new int[] {1 /* GL_ONE */, 771 /* GL_ONE_MINUS_SRC_ALPHA */}) {
                Runnable blended = () -> {
                    RenderContext.setBlend(true);
                    RenderContext.setBlendFunc(770, dst);
                    part.run();
                    RenderContext.setBlend(false);
                };
                assertEquals(Map.of("culled", 48), drawn(() -> {
                    RenderContext.startCulled();
                    blended.run();
                }));
                assertEquals(Map.of("both", 48), drawn(() -> {
                    RenderContext.startCulled();
                    RenderContext.setCull(false);
                    blended.run();
                }));
            }
        }
    }

    private record Counter(Map<String, Integer> count, String key) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            count.merge(key, 1, Integer::sum);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}
