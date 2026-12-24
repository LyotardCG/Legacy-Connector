package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.18.2's {@code BufferUploader._end(buffer, mode, format, vertexCount, indexType, indexCount, sequentialIndex)} drew every immediate buffer; mods
 * injected where it set up the shader's lights (locals: the byte count, the GL index type, the shader) to set their own uniforms before the draw
 * (DarkModeEverywhere's divide factor). 1.21.1 draws a {@code MeshData} through {@code VertexBuffer}. {@code lc$legacyEnd} is the old method's state at
 * that point (mixin-targets S row moves those injections here), run at the head of each immediate draw, so a uniform set there reaches the shader's
 * {@code apply()} as before. Applied before mods' mixins (priority).
 */
@Mixin(value = BufferUploader.class, priority = 100)
public abstract class BufferUploaderLegacy1182Mixin {
    @Inject(method = "_drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V", at = @At("HEAD"))
    private static void lc$legacyEndPoint(MeshData mesh, CallbackInfo ci) {
        MeshData.DrawState state = mesh.drawState();
        lc$legacyEnd(mesh.vertexBuffer(), state.mode(), state.format(), state.vertexCount(), state.indexType(), state.indexCount(), mesh.indexBuffer() == null);
    }

    /** The old {@code _end} up to {@code RenderSystem.setupShaderLights(shader)}, with its locals in the old order (setting the lights twice is harmless). */
    private static void lc$legacyEnd(ByteBuffer buffer, VertexFormat.Mode mode, VertexFormat format, int vertexCount, VertexFormat.IndexType indexType,
            int indexCount, boolean sequentialIndex) {
        if (vertexCount <= 0) return;
        int bytes = vertexCount * format.getVertexSize();
        int glIndexType = indexType.asGLType;
        ShaderInstance shader = RenderSystem.getShader();
        if (shader == null) return;
        RenderSystem.setupShaderLights(shader);
        if (bytes < 0 || glIndexType < 0) return;   // keeps both locals live at the point above
    }
}
