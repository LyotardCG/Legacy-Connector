package org.kylepitcock.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.kylepitcock.legacyconnector.core.glsl.LegacyProgramShader;
import org.kylepitcock.legacyconnector.core.glsl.LegacyPrograms;

/**
 * Draws with the legacy shader program bound now ({@link LegacyPrograms}) where no render type is involved: a framebuffer's full-screen draw
 * (post-processing passes) and a chunk section drawn as a 1.7.10 display list. Geometry legacy code builds itself is drawn with the program
 * through its render type ({@link org.kylepitcock.legacyconnector.core.glsl.LegacyProgramTypes}). Render thread only.
 */
public final class LegacyProgramDraw {
    private static final VertexFormat FORMAT = DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL;
    private static ByteBufferBuilder bytes;
    private static VertexBuffer buffer;

    private LegacyProgramDraw() {}

    private static LegacyProgramShader shader(VertexFormat format) {
        if (!RenderSystem.isOnRenderThread()) return null;
        LegacyPrograms.Program program = LegacyPrograms.currentUsable();
        return program == null ? null : LegacyPrograms.shaderFor(program, format);
    }

    /**
     * Draws a texture over a w x h target with the bound program, the way 1.7.10's {@code Framebuffer.framebufferRender} did: an orthographic
     * projection of the window, the quad pushed to z -2000, UVs over the used part of the texture, no blending, no depth, alpha not written.
     * False when no program is bound or it cannot be used (the caller draws the plain way).
     */
    public static boolean fullscreen(int textureId, int width, int height, float uMax, float vMax) {
        LegacyProgramShader shader = shader(FORMAT);
        if (shader == null) return false;
        if (bytes == null) bytes = new ByteBufferBuilder(1 << 10);
        BufferBuilder b = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, FORMAT);
        b.addVertex(0, height, 0).setUv(0, 0).setColor(-1).setNormal(0, 0, 1);
        b.addVertex(width, height, 0).setUv(uMax, 0).setColor(-1).setNormal(0, 0, 1);
        b.addVertex(width, 0, 0).setUv(uMax, vMax).setColor(-1).setNormal(0, 0, 1);
        b.addVertex(0, 0, 0).setUv(0, vMax).setColor(-1).setNormal(0, 0, 1);
        MeshData mesh = b.build();
        if (mesh == null) return true;
        if (buffer == null) buffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
        RenderSystem.viewport(0, 0, width, height);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.colorMask(true, true, true, false);
        RenderSystem.disableCull();
        int texture = RenderSystem.getShaderTexture(0);
        RenderSystem.setShaderTexture(0, textureId);
        shader.alphaRef(-1.0F);
        try {
            buffer.bind();
            buffer.upload(mesh);
            buffer.drawWithShader(new Matrix4f().translation(0, 0, -2000), new Matrix4f().setOrtho(0, width, height, 0, 1000, 3000), shader);
        } finally {
            VertexBuffer.unbind();
            RenderSystem.setShaderTexture(0, texture);
            // the state the modern render types expect to find
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            RenderSystem.depthMask(true);
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.enableCull();
        }
        return true;
    }

    /**
     * Draws a chunk section's bound buffer (block vertex format) with the bound program: the block atlas on unit 0, the lightmap on unit 1 as
     * 1.7.10 had them. The terrain shader is applied again afterwards for the next section. False when no program is bound or usable.
     */
    static boolean section(VertexBuffer section, Matrix4f modelView, Matrix4f projection, float alphaRef) {
        LegacyProgramShader shader = shader(DefaultVertexFormat.BLOCK);
        if (shader == null) return false;
        ShaderInstance terrain = RenderSystem.getShader();
        shader.alphaRef(alphaRef);
        try {
            section.drawWithShader(modelView, projection, shader);
        } finally {
            if (terrain != null) terrain.apply();
        }
        return true;
    }
}
