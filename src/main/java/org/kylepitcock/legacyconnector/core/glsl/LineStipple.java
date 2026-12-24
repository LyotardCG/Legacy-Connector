package org.kylepitcock.legacyconnector.core.glsl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

/**
 * GL 1.x line stipple ({@code glEnable(GL_LINE_STIPPLE)} with {@code glLineStipple(factor, pattern)}), gone from the core profile. GL kept a counter
 * {@code s} of the fragments a line produced, reset at the start of each independent segment ({@code GL_LINES}) or once per strip
 * ({@code GL_LINE_STRIP}), and drew a fragment only when bit {@code (s / factor) mod 16} of the pattern was set. A non-antialiased line produces one
 * fragment per pixel along its major window axis. So a line draw made while stipple is on is rewritten before upload: each segment is cut into the
 * pieces whose fragments GL drew, as independent lines, whichever shader then draws them. Window positions come from the matrices and viewport the
 * draw uses; the cut points are mapped back to the segment perspective-correctly. Vertex colours and texture coordinates are interpolated as GL
 * interpolated them (under flat shading every piece takes the segment's provoking colour, its second vertex's). Lines drawn as quads (the
 * {@code LINES} mode with normals) are left as they are. Render thread only.
 */
public final class LineStipple {
    private LineStipple() {}

    private static boolean enabled;
    private static int factor = 1;
    private static int pattern = 0xFFFF;
    /** Holds rewritten lines until their upload (render thread; each result is freed by the upload). */
    private static ByteBufferBuilder pieces;

    /** {@code glEnable}/{@code glDisable(GL_LINE_STIPPLE)}. */
    public static void enable(boolean on) {
        enabled = on;
    }

    /** {@code glLineStipple}: GL clamps the factor to 1..256 and keeps the low 16 bits of the pattern. */
    public static void set(int factor, short pattern) {
        LineStipple.factor = Math.max(1, Math.min(256, factor));
        LineStipple.pattern = pattern & 0xFFFF;
    }

    public static boolean enabled() {
        return enabled;
    }

    /** The mesh to upload: {@code mesh} itself, or when stipple applies a new mesh of the drawn pieces ({@code mesh} is then closed). */
    public static MeshData prepare(MeshData mesh) {
        if (!enabled || pattern == 0xFFFF || mesh == null || mesh.indexBuffer() != null) return mesh;
        MeshData.DrawState state = mesh.drawState();
        VertexFormat.Mode mode = state.mode();
        boolean strip = mode == VertexFormat.Mode.DEBUG_LINE_STRIP;
        if (mode != VertexFormat.Mode.DEBUG_LINES && !strip) return mesh;
        VertexFormat format = state.format();
        if (!format.contains(VertexFormatElement.POSITION)) return mesh;
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        Matrix4f toClip = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
        MeshData cut = cut(mesh.vertexBuffer(), state.vertexCount(), format, strip, toClip, viewport[2], viewport[3], FlatShading.armed());
        if (cut == null) return mesh;
        mesh.close();
        return cut;
    }

    static MeshData cut(ByteBuffer from, int count, VertexFormat format, boolean strip, Matrix4f toClip, int width, int height, boolean flat) {
        int stride = format.getVertexSize();
        long base = MemoryUtil.memAddress(from);
        int position = format.getOffset(VertexFormatElement.POSITION);
        int color = format.contains(VertexFormatElement.COLOR) ? format.getOffset(VertexFormatElement.COLOR) : -1;
        int uv = format.contains(VertexFormatElement.UV0) ? format.getOffset(VertexFormatElement.UV0) : -1;
        java.util.List<float[]> spans = new java.util.ArrayList<>(); // segment index, u0, u1
        int segments = strip ? count - 1 : count / 2;
        long counter = 0;
        for (int seg = 0; seg < segments; seg++) {
            int a = strip ? seg : seg * 2, b = a + 1;
            if (!strip) counter = 0;
            Vector4f ca = clip(base + (long) a * stride + position, toClip), cb = clip(base + (long) b * stride + position, toClip);
            if (ca.w <= 0 || cb.w <= 0) { // crosses the eye plane: drawn whole, as the clipped part cannot be counted here
                spans.add(new float[] {seg, 0, 1});
                continue;
            }
            float ax = (ca.x / ca.w * 0.5f + 0.5f) * width, ay = (ca.y / ca.w * 0.5f + 0.5f) * height;
            float bx = (cb.x / cb.w * 0.5f + 0.5f) * width, by = (cb.y / cb.w * 0.5f + 0.5f) * height;
            int n = Math.round(Math.max(Math.abs(bx - ax), Math.abs(by - ay)));
            if (n <= 0) continue;
            int i = 0;
            while (i < n) {
                if (!on(counter + i)) {
                    i++;
                    continue;
                }
                int start = i;
                while (i < n && on(counter + i)) i++;
                spans.add(new float[] {seg, objectParam((float) start / n, ca.w, cb.w), objectParam((float) i / n, ca.w, cb.w)});
            }
            counter += n;
        }
        int vertices = spans.size() * 2;
        if (pieces == null) pieces = new ByteBufferBuilder(Math.max(1, vertices) * stride);
        if (vertices == 0) {
            // nothing drawn: an empty mesh is not uploadable, so a zero-length line at the first vertex stands in (no fragment)
            long to = pieces.reserve(2 * stride);
            MemoryUtil.memCopy(base, to, stride);
            MemoryUtil.memCopy(base, to + stride, stride);
            vertices = 2;
        } else {
            long to = pieces.reserve(vertices * stride);
            for (int k = 0; k < spans.size(); k++) {
                float[] s = spans.get(k);
                int seg = (int) s[0];
                int a = strip ? seg : seg * 2, b = a + 1;
                long va = base + (long) a * stride, vb = base + (long) b * stride;
                for (int end = 0; end < 2; end++) {
                    float u = s[1 + end];
                    long out = to + (long) (k * 2 + end) * stride;
                    MemoryUtil.memCopy(u < 0.5f ? va : vb, out, stride);
                    lerpFloats(va + position, vb + position, out + position, 3, u);
                    if (uv >= 0) lerpFloats(va + uv, vb + uv, out + uv, 2, u);
                    if (color >= 0) {
                        if (flat) MemoryUtil.memCopy(vb + color, out + color, 4);
                        else lerpBytes(va + color, vb + color, out + color, 4, u);
                    }
                }
            }
        }
        ByteBufferBuilder.Result result = pieces.build();
        if (result == null) return null;
        VertexFormat.Mode lines = VertexFormat.Mode.DEBUG_LINES;
        return new MeshData(result, new MeshData.DrawState(format, vertices, lines.indexCount(vertices), lines, VertexFormat.IndexType.least(vertices)));
    }

    /** Whether fragment {@code s} of a line is drawn: bit {@code (s / factor) mod 16} of the pattern. */
    static boolean on(long s) {
        return (pattern >> (int) ((s / factor) & 15) & 1) != 0;
    }

    /** The segment parameter whose window position lies at window fraction {@code t} between endpoints with clip {@code w} {@code wa} and {@code wb}. */
    static float objectParam(float t, float wa, float wb) {
        float d = t * wa + (1 - t) * wb;
        return d == 0 ? t : t * wa / d;
    }

    private static Vector4f clip(long at, Matrix4f toClip) {
        return toClip.transform(new Vector4f(MemoryUtil.memGetFloat(at), MemoryUtil.memGetFloat(at + 4), MemoryUtil.memGetFloat(at + 8), 1));
    }

    private static void lerpFloats(long a, long b, long out, int n, float u) {
        for (int i = 0; i < n; i++) {
            float x = MemoryUtil.memGetFloat(a + i * 4L), y = MemoryUtil.memGetFloat(b + i * 4L);
            MemoryUtil.memPutFloat(out + i * 4L, x + (y - x) * u);
        }
    }

    private static void lerpBytes(long a, long b, long out, int n, float u) {
        for (int i = 0; i < n; i++) {
            int x = MemoryUtil.memGetByte(a + i) & 0xFF, y = MemoryUtil.memGetByte(b + i) & 0xFF;
            MemoryUtil.memPutByte(out + i, (byte) Math.round(x + (y - x) * u));
        }
    }
}
