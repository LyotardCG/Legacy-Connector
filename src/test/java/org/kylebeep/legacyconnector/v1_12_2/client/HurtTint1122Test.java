package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.OpenGlHelper;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** 1.12.2 reddened what was drawn between setBrightness and unsetBrightness, by the entity the renderer was called with, and nothing else. */
class HurtTint1122Test {
    private static final int RED = OverlayTexture.pack(0, OverlayTexture.v(true)), NONE = OverlayTexture.NO_OVERLAY;

    abstract static class Mob extends EntityLivingBase {
        Mob() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }
    }

    static class Body extends Mob {}

    static class Renderer extends RenderLivingBase<EntityLivingBase> {
        int colour;

        Renderer() {
            super(null, null, 0);
        }

        @Override
        public int getColorMultiplier(EntityLivingBase entity, float light, float partialTicks) {
            return colour;
        }

        @Override
        public ResourceLocation getEntityTexture(EntityLivingBase entity) {
            return null;
        }

        boolean begin(EntityLivingBase entity, boolean combine) {
            return setBrightness(entity, 0.0F, combine);
        }

        void end() {
            unsetBrightness();
        }
    }

    private Renderer renderer;
    private EntityLivingBase entity;

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @BeforeEach
    void frame() throws ReflectiveOperationException {
        renderer = Allocated.of(Renderer.class);
        entity = Allocated.of(Body.class);
        RenderContext.beginWorld(new PoseStack(), type -> null, 0, NONE);
    }

    @AfterEach
    void close() {
        RenderContext.resetState();
        RenderContext.end();
    }

    @Test
    void theEntityTheRendererDrawsDecides() {
        assertEquals(false, renderer.begin(entity, true));
        assertEquals(NONE, RenderContext.overlay());
        EntityLivingBase.mcc$set$hurtTime(entity, 5);
        assertEquals(true, renderer.begin(entity, true));
        assertEquals(RED, RenderContext.overlay(), "whatever is drawn now, also by hand");
        renderer.end();
        assertEquals(NONE, RenderContext.overlay(), "a glow drawn after the tint ended keeps its colours");
    }

    @Test
    void aDyingOneIsRedToo() {
        EntityLivingBase.mcc$set$deathTime(entity, 1);
        renderer.begin(entity, true);
        assertEquals(RED, RenderContext.overlay());
    }

    @Test
    void aLayerThatDoesNotCombineIsNotReddened() {
        EntityLivingBase.mcc$set$hurtTime(entity, 5);
        assertEquals(false, renderer.begin(entity, false));
        assertEquals(NONE, RenderContext.overlay());
    }

    @Test
    void aColourMultiplierGivesWayToTheRedAndCountsByItsMissingAlpha() {
        renderer.colour = 51 << 24 | 0xFFFFFF;
        assertEquals(true, renderer.begin(entity, false), "a colour is laid over every layer");
        assertEquals(OverlayTexture.pack(15, OverlayTexture.v(false)), RenderContext.overlay(), "0.8 white, of which the overlay texture has 0.75");
        renderer.end();
        EntityLivingBase.mcc$set$hurtTime(entity, 5);
        renderer.begin(entity, false);
        assertEquals(RED, RenderContext.overlay());
    }

    /** The calls of RenderLivingBase.setBrightness, copied by renderers that are none. */
    @Test
    void aRendererWithTheCombinerCallsOfItsOwnFlashes() {
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.glTexEnvi(8960, 8704, OpenGlHelper.GL_COMBINE);
        GlStateManager.glTexEnvi(8960, OpenGlHelper.GL_COMBINE_RGB, OpenGlHelper.GL_INTERPOLATE);
        GlStateManager.glTexEnvi(8960, OpenGlHelper.GL_SOURCE0_RGB, OpenGlHelper.GL_CONSTANT);
        GlStateManager.glTexEnvi(8960, OpenGlHelper.GL_SOURCE1_RGB, OpenGlHelper.GL_PREVIOUS);
        GlStateManager.glTexEnvi(8960, OpenGlHelper.GL_SOURCE2_RGB, OpenGlHelper.GL_CONSTANT);
        FloatBuffer red = ByteBuffer.allocateDirect(16).order(ByteOrder.nativeOrder()).asFloatBuffer().put(new float[] {1.0F, 0.0F, 0.0F, 0.3F}).flip();
        assertEquals(NONE, RenderContext.overlay());
        GlStateManager.glTexEnv(8960, 8705, red);
        assertEquals(RED, RenderContext.overlay());
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.glTexEnvi(8960, OpenGlHelper.GL_COMBINE_RGB, 8448);
        assertEquals(RED, RenderContext.overlay(), "another unit's combiner changes nothing");
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.glTexEnvi(8960, OpenGlHelper.GL_COMBINE_RGB, 8448);
        assertEquals(NONE, RenderContext.overlay());
    }

    @Test
    void anotherRecipeIsNoTint() {
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.glTexEnvi(8960, OpenGlHelper.GL_COMBINE_RGB, 8448);
        GlStateManager.glTexEnvi(8960, OpenGlHelper.GL_SOURCE0_RGB, OpenGlHelper.GL_CONSTANT);
        GlStateManager.glTexEnv(8960, 8705, FloatBuffer.wrap(new float[] {1.0F, 0.0F, 0.0F, 0.3F}));
        assertEquals(NONE, RenderContext.overlay());
    }
}
