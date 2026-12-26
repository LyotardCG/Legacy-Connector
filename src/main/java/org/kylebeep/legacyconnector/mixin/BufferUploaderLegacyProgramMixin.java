package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import org.kylebeep.legacyconnector.core.glsl.FlatShading;
import org.kylebeep.legacyconnector.core.glsl.LegacyDrawHook;
import org.kylebeep.legacyconnector.core.glsl.LegacyProgramShader;
import org.kylebeep.legacyconnector.core.glsl.LegacyPrograms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A draw made while a 1.16 mod's own shader program is bound (the mod binds it in its render type's setup, as 1.16 drew with the bound program) uses
 * that program's translated shader for the draw's vertex format instead of the render type's shader; see
 * {@link org.kylebeep.legacyconnector.v1_16_5.client.Shaders1165}. Nothing changes when no such program is bound. A draw a legacy render state
 * armed for flat shading is made flat first, and the legacy render state drawing now sets its draw-time state ({@link LegacyDrawHook}) before a bound
 * program's shader is picked ({@link FlatShading}; a strip or fan is drawn as the independent primitives it is rewritten into).
 */
@Mixin(BufferUploader.class)
public abstract class BufferUploaderLegacyProgramMixin {
    /**
     * A legacy render state with flat shading armed it for this draw: made flat before the upload, whichever shader draws; a lit legacy state a core
     * shader draws takes the lights a mod recoloured through its vertex colours ({@code LightTint}), and the texture coordinates GL's texture
     * coordinate generation and texture matrix give ({@code TexGenMesh}); a legacy type's mesh first takes the format of the shader its setup
     * bound ({@code FormatBridge}); a line draw made while a legacy line stipple is on is cut into the pieces GL drew ({@code LineStipple}); a
     * pre-1.17 mod's own line draw wider than a pixel becomes quads of its width ({@code WideLines}); a draw no fixed-function program draws is cut by
     * the legacy clip planes that are on ({@code ClipMesh}).
     */
    @ModifyVariable(method = "drawWithShader", at = @At("HEAD"), argsOnly = true, require = 0)
    private static MeshData legacyconnector$flatShading(MeshData mesh) {
        if (org.kylebeep.legacyconnector.v1_7_10.client.DrawStats.ON && RenderSystem.isOnRenderThread()) {
            org.kylebeep.legacyconnector.v1_7_10.client.DrawStats.uploaded();
            org.kylebeep.legacyconnector.client.WorldLastCount.drawn(mesh.drawState().vertexCount());
        }
        return RenderSystem.isOnRenderThread() ? org.kylebeep.legacyconnector.core.glsl.WideLines.prepare(
                org.kylebeep.legacyconnector.core.glsl.ClipMesh.prepare(
                org.kylebeep.legacyconnector.core.glsl.TexGenMesh.prepare(
                org.kylebeep.legacyconnector.core.glsl.LightTint.prepare(FlatShading.prepare(
                org.kylebeep.legacyconnector.core.glsl.LineStipple.prepare(
                org.kylebeep.legacyconnector.core.glsl.FormatBridge.prepare(mesh))))))) : mesh;
    }

    /** The legacy render state drawing now sets the shader and the GL state its own setup set after its shards ({@link LegacyDrawHook}). */
    @Inject(method = "drawWithShader", at = @At("HEAD"), require = 0)
    private static void legacyconnector$legacyState(MeshData mesh, CallbackInfo ci) {
        if (RenderSystem.isOnRenderThread()) LegacyDrawHook.beforeDraw(mesh.drawState().format());
    }

    /** A legacy mod's own draw without colours per vertex takes GL's current colour ({@code GlCurrentColour}); restored after the draw. */
    @Inject(method = "drawWithShader", at = @At("HEAD"), require = 0)
    private static void legacyconnector$currentColour(MeshData mesh, CallbackInfo ci) {
        if (RenderSystem.isOnRenderThread()) org.kylebeep.legacyconnector.core.glsl.GlCurrentColour.beforeDraw(mesh.drawState().format());
    }

    @Inject(method = "drawWithShader", at = @At("RETURN"), require = 0)
    private static void legacyconnector$currentColourAfter(MeshData mesh, CallbackInfo ci) {
        if (RenderSystem.isOnRenderThread()) org.kylebeep.legacyconnector.core.glsl.GlCurrentColour.afterDraw();
    }

    @Inject(method = "drawWithShader", at = @At("HEAD"), require = 0)
    private static void legacyconnector$legacyProgram(MeshData mesh, CallbackInfo ci) {
        if (!RenderSystem.isOnRenderThread()) return;
        if (!LegacyPrograms.anyCurrent()) return;
        LegacyProgramShader shader = LegacyPrograms.shaderForUploaderDraw(mesh.drawState().format());
        if (shader != null) RenderSystem.setShader(() -> shader);
    }

    /** A line draw {@code WideLines} rewrote is drawn by the game's line shader, after the hooks above chose the draw's shader. */
    @Inject(method = "drawWithShader", at = @At("HEAD"), require = 0)
    private static void legacyconnector$wideLines(MeshData mesh, CallbackInfo ci) {
        if (RenderSystem.isOnRenderThread()) org.kylebeep.legacyconnector.core.glsl.WideLines.shader();
    }
}
