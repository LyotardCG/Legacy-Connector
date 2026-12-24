package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.kylepitcock.legacyconnector.compat.IrisState;

/**
 * Immediate draws in {@code POSITION_TEX_LIGHTMAP_COLOR}, the format of the 1.17-1.20.4 core program {@code position_tex_lightmap_color} (1.16.5's
 * Tesselator draws and 1.18.2/1.20.1 mods' own). That program is {@code position_tex_color}'s code: texture times vertex colour, below alpha 0.1
 * dropped, times {@code ColorModulator}; it reads the lightmap coordinates and does not apply them. Two cases draw it as a {@code POSITION_TEX_COLOR}
 * mesh (the same vertices without the lightmap element) with vanilla's {@code position_tex_color} getter instead:
 * <ul>
 * <li>the layer's own program while an Iris shader pack replaces the core shaders: Iris skips every draw whose program it did not make there
 * ({@code MixinShaderInstance.iris$shouldSkipThis}) and answers its own program for that getter
 * ({@code MixinGameRenderer.iris$overridePositionTexColorShader}); no vanilla program takes this format's element order;</li>
 * <li>a program of {@code POSITION_TEX_COLOR} (the getter's last resort when the layer's program did not load): a program binds its attributes in
 * its own format's order and a draw feeds them in the mesh's, so the uv would be read as lightmap and the lightmap as colour.</li>
 * </ul>
 */
public final class LightmapColorDraws1201 {
    private static ByteBufferBuilder bytes; // render thread only

    private LightmapColorDraws1201() {}

    /** {@code BufferUploader.drawWithShader(mesh)}, repacked first when the current program would not draw the mesh's format as 1.20.1 did. */
    public static void drawWithShader(MeshData mesh) {
        if (!repacked(mesh)) BufferUploader.drawWithShader(mesh);
    }

    private static boolean repacked(MeshData mesh) {
        MeshData.DrawState state = mesh.drawState();
        if (state.format() != DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR || mesh.indexBuffer() != null) return false;
        ShaderInstance current = RenderSystem.getShader();
        if (current == null) return false;
        boolean own = current == PositionTexLightmapColorClient1201.loaded()
                || current == org.kylepitcock.legacyconnector.v1_16_5.client.CoreShaders1165.positionTexLightmapColor();
        if (!needsRepack(own, own && IrisState.overridingShaders(), current.getVertexFormat())) return false;
        ShaderInstance target = own ? GameRenderer.getPositionTexColorShader() : current;
        if (target == null) return false;
        if (bytes == null) bytes = new ByteBufferBuilder(1536);
        BufferBuilder out = new BufferBuilder(bytes, state.mode(), DefaultVertexFormat.POSITION_TEX_COLOR);
        try {
            repack(mesh.vertexBuffer(), state.format(), state.vertexCount(), out);
        } finally {
            mesh.close();
        }
        MeshData converted = out.build();
        if (converted == null) return true;
        RenderSystem.setShader(() -> target);
        try {
            BufferUploader.drawWithShader(converted);
        } finally {
            RenderSystem.setShader(() -> current);
        }
        return true;
    }

    /** The rule: the layer's program under a pack that replaces the core shaders, or a program of the format without the lightmap. */
    static boolean needsRepack(boolean ownProgram, boolean packOverrides, VertexFormat programFormat) {
        return ownProgram ? packOverrides : programFormat == DefaultVertexFormat.POSITION_TEX_COLOR;
    }

    /** Writes position, uv and colour of each vertex of {@code source} (in {@code format}) to {@code out}; the lightmap element is left out. */
    static void repack(ByteBuffer source, VertexFormat format, int vertexCount, VertexConsumer out) {
        ByteBuffer in = source.duplicate().order(ByteOrder.nativeOrder()); // BufferBuilder writes through MemoryUtil, in native order
        int stride = format.getVertexSize(), base = source.position();
        int pos = format.getOffset(VertexFormatElement.POSITION), uv = format.getOffset(VertexFormatElement.UV0),
                color = format.getOffset(VertexFormatElement.COLOR);
        for (int i = 0; i < vertexCount; i++) {
            int v = base + i * stride;
            out.addVertex(in.getFloat(v + pos), in.getFloat(v + pos + 4), in.getFloat(v + pos + 8));
            out.setUv(in.getFloat(v + uv), in.getFloat(v + uv + 4));
            // ColorElement: ABGR as an int, so red, green, blue, alpha in memory order (little-endian hosts, as the game itself assumes)
            out.setColor(in.get(v + color) & 255, in.get(v + color + 1) & 255, in.get(v + color + 2) & 255, in.get(v + color + 3) & 255);
        }
    }
}
