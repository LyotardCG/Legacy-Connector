package org.kylepitcock.legacyconnector.core.glsl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

/**
 * Texture coordinate generation ({@code glTexGen}) and the texture matrix for a legacy draw that a core shader draws instead of a fixed-function
 * program (under a shader pack, whose programs replace the core shaders, or with the programs switched off). A core shader, and a pack's program
 * in its place, reads the vertex's texture coordinates as they are; the fixed-function programs generate them per fragment
 * ({@code LegacyTexA}/{@code LegacyTexB}). Here they are generated on the CPU before the upload, the same way:
 * {@code (s, t, r, q) = A * (u, v, 0, 1) + B * (position, 1)}, divided by {@code q}. A format with texture coordinates gets them in place; a format
 * without them (an end-portal-like draw of coloured positions) is copied into the vanilla format with texture coordinates added (sorted quads
 * sorted again), drawn by that format's core shader (a pack's textured program in its place). The division by {@code q} is per vertex, where GL divides per fragment: the same
 * for affine generation ({@code q} constant over a primitive, as for the planes mods use), an approximation for a projective texture matrix.
 * Armed by a legacy render state from its setup to its clear, with the state's projection for a format (null: leave the draw alone). Render
 * thread only.
 */
public final class TexGenMesh {
    private TexGenMesh() {}

    private static Function<VertexFormat, Matrix4f[]> armed;
    /** Holds copies with texture coordinates added until their upload (render thread; each result is freed by the upload). */
    private static ByteBufferBuilder widened;

    /**
     * {@code projection}: for the format of a draw, the texture projection {@code {A, B}} when a core shader draws it, texturing is on and unit 0
     * generates coordinates or has a texture matrix, else null.
     */
    public static void arm(Function<VertexFormat, Matrix4f[]> projection) {
        armed = projection;
    }

    public static void disarm(Function<VertexFormat, Matrix4f[]> projection) {
        if (armed == projection) armed = null;
    }

    /** The draw's mesh with its texture coordinates generated (in place, or a widened copy; {@code mesh} is then closed), or {@code mesh} as it is. */
    public static MeshData prepare(MeshData mesh) {
        Function<VertexFormat, Matrix4f[]> f = armed;
        if (f == null || mesh == null) return mesh;
        MeshData.DrawState state = mesh.drawState();
        VertexFormat format = state.format();
        if (!format.contains(VertexFormatElement.POSITION)) return mesh;
        boolean hasUv = format.contains(VertexFormatElement.UV0);
        VertexFormat to = hasUv ? format : widen(format);
        boolean sorted = mesh.indexBuffer() != null;
        if (to == null || !hasUv && sorted && state.mode() != VertexFormat.Mode.QUADS) return mesh;
        Matrix4f[] p = f.apply(format);
        if (p == null) return mesh;
        if (hasUv) {
            generate(mesh.vertexBuffer(), state.vertexCount(), format.getVertexSize(), format.getOffset(VertexFormatElement.POSITION),
                    format.getOffset(VertexFormatElement.UV0), p[0], p[1]);
            return mesh;
        }
        MeshData copy = copy(mesh, format, to, p[0], p[1]);
        if (copy == null) return mesh;
        // sorted (translucent) quads: sorted again the way the caller sorted them, their centres unchanged, so the order is the same
        if (sorted) copy.sortQuads(widened, RenderSystem.getVertexSorting());
        mesh.close();
        Supplier<ShaderInstance> shader = shaderFor(to);
        RenderSystem.setShader(shader);
        return copy;
    }

    /** The vanilla format that adds texture coordinates to {@code format} (same elements otherwise), or null when there is none. */
    static VertexFormat widen(VertexFormat format) {
        if (format == DefaultVertexFormat.POSITION) return DefaultVertexFormat.POSITION_TEX;
        if (format == DefaultVertexFormat.POSITION_COLOR) return DefaultVertexFormat.POSITION_TEX_COLOR;
        if (format == DefaultVertexFormat.POSITION_COLOR_LIGHTMAP) return DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP;
        return null;
    }

    private static Supplier<ShaderInstance> shaderFor(VertexFormat to) {
        if (to == DefaultVertexFormat.POSITION_TEX) return GameRenderer::getPositionTexShader;
        if (to == DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP) return GameRenderer::getPositionColorTexLightmapShader;
        return GameRenderer::getPositionTexColorShader;
    }

    /** Writes each vertex's generated {@code (s / q, t / q)} over its texture coordinates (floats at {@code uv}), from them and its position. */
    static void generate(ByteBuffer buf, int count, int stride, int pos, int uv, Matrix4f a, Matrix4f b) {
        Vector4f out = new Vector4f(), tmp = new Vector4f();
        for (int v = 0; v < count; v++) {
            int base = v * stride;
            project(buf.getFloat(base + uv), buf.getFloat(base + uv + 4), buf.getFloat(base + pos), buf.getFloat(base + pos + 4),
                    buf.getFloat(base + pos + 8), a, b, out, tmp);
            buf.putFloat(base + uv, out.x);
            buf.putFloat(base + uv + 4, out.y);
        }
    }

    /** GL's generated coordinates for one vertex, divided by {@code q} (left undivided when {@code q} is 0, as GL's result is then undefined). */
    static void project(float u, float v, float x, float y, float z, Matrix4f a, Matrix4f b, Vector4f out, Vector4f tmp) {
        a.transform(tmp.set(u, v, 0.0F, 1.0F), out);
        b.transform(tmp.set(x, y, z, 1.0F));
        out.add(tmp);
        if (out.w != 0.0F) {
            out.x /= out.w;
            out.y /= out.w;
        }
    }

    private static MeshData copy(MeshData mesh, VertexFormat from, VertexFormat to, Matrix4f a, Matrix4f b) {
        MeshData.DrawState state = mesh.drawState();
        int n = state.vertexCount(), fromStride = from.getVertexSize(), toStride = to.getVertexSize();
        if (widened == null) widened = new ByteBufferBuilder(Math.max(256, n * toStride));
        long dst = widened.reserve(n * toStride);
        long src = MemoryUtil.memAddress(mesh.vertexBuffer());
        int pos = from.getOffset(VertexFormatElement.POSITION), uv = to.getOffset(VertexFormatElement.UV0);
        Vector4f out = new Vector4f(), tmp = new Vector4f();
        for (int i = 0; i < n; i++) {
            long s = src + (long) i * fromStride, d = dst + (long) i * toStride;
            for (VertexFormatElement e : to.getElements()) {
                if (e == VertexFormatElement.UV0) continue;
                MemoryUtil.memCopy(s + from.getOffset(e), d + to.getOffset(e), e.byteSize());
            }
            project(0.0F, 0.0F, MemoryUtil.memGetFloat(s + pos), MemoryUtil.memGetFloat(s + pos + 4), MemoryUtil.memGetFloat(s + pos + 8), a, b, out, tmp);
            MemoryUtil.memPutFloat(d + uv, out.x);
            MemoryUtil.memPutFloat(d + uv + 4, out.y);
        }
        ByteBufferBuilder.Result result = widened.build();
        if (result == null) return null;
        // the same vertices in the same order: the same index count and type (a sorted mesh gets its sorted indices back in prepare)
        return new MeshData(result, new MeshData.DrawState(to, n, state.indexCount(), state.mode(), state.indexType()));
    }
}
