package org.kylebeep.legacyconnector.core.glsl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import java.util.List;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

/**
 * User clip planes ({@code glClipPlane}, {@code GL_CLIP_PLANE0..5}) for a legacy draw that no fixed-function program draws: a core shader (a
 * vanilla render type a mod wraps with a clip plane, Mahou Tsukai's clip type) or, under a shader pack, the pack's program in its place. GL kept
 * the part of each primitive where {@code plane . eye >= 0} ({@code eye}: the position times the model-view matrix); the fixed-function programs
 * discard per fragment by the same test. Here each primitive is cut on the CPU before the upload (Sutherland-Hodgman), in eye space before the
 * projection, so the result is exact: every attribute is interpolated linearly along a cut edge, as GL's clipping did. Triangles, quads, strips and
 * fans become {@code TRIANGLES} (same order and winding, so sorted quads stay sorted); {@code DEBUG_LINES}/{@code DEBUG_LINE_STRIP} become
 * {@code DEBUG_LINES}; other modes are left alone. A draw cut away entirely is drawn as one degenerate triangle (no fragment).
 * <p>
 * The planes are read at the upload, with the state current then: a display list or a kept buffer the mod replays is clipped by the planes on at
 * the replay, as GL did. With no plane on, {@link #prepare} answers the mesh as it is, without a pass over it and without allocating. Render thread
 * only.
 */
public final class ClipMesh {
    private ClipMesh() {}

    /** The eye-space planes that are on. */
    @FunctionalInterface
    public interface Planes {
        /** Writes the planes that are on into {@code out} ({@code out[i]} = a, b, c, d) and answers how many; 0: none. Must not allocate. */
        int planes(float[][] out);
    }

    private static Planes source;
    private static final float[][] PLANES = new float[6][4];
    /** Holds clipped copies until their upload (render thread; each result is freed by the upload). */
    private static ByteBufferBuilder memory;
    private static long clipped;

    /** Sets where the planes come from (one per legacy version's GL state; null: none). */
    public static void source(Planes planes) {
        source = planes;
    }

    /** Draws clipped so far (diagnostics and client scenarios). */
    public static long clipped() {
        return clipped;
    }

    /** Whether any plane is on now (a cheap test before a draw prepares anything for {@link #clipKept}). No allocation. */
    public static boolean on() {
        return active(source, PLANES) > 0;
    }

    /** The planes that are on now, written to {@code out} (six of four numbers); answers how many. */
    public static int active(float[][] out) {
        return active(source, out);
    }

    /** How many planes are on now (written to {@code out}); 0 without a source. No allocation. */
    static int active(Planes planes, float[][] out) {
        return planes == null ? 0 : planes.planes(out);
    }

    /** The draw's mesh cut by the planes that are on (a new mesh; {@code mesh} is then closed), or {@code mesh} as it is. */
    public static MeshData prepare(MeshData mesh) {
        if (mesh == null) return null;
        int n = active(source, PLANES);
        if (n == 0) return mesh;
        if (FixedFunctionPrograms.isProgram(RenderSystem.getShader())) return mesh; // the program clips per fragment
        MeshData out = clip(mesh, PLANES, n, new Matrix4f(RenderSystem.getModelViewMatrix()));
        if (out == null) return mesh;
        mesh.close();
        clipped++;
        return out;
    }

    /**
     * A buffer a mod keeps and draws again (its own vertex buffer), read back from GL: its vertices cut by the planes that are on now, drawn with
     * {@code modelView}; null when no plane is on, a fixed-function program draws it, or its mode is not cut (draw the buffer as it is).
     * {@code vertices}/{@code indices} are asked for only when a plane is on ({@code indices} answers null for sequential indices).
     */
    public static MeshData clipKept(VertexFormat format, VertexFormat.Mode mode, java.util.function.Supplier<ByteBuffer> vertices,
            java.util.function.Supplier<int[]> indices, Matrix4f modelView, net.minecraft.client.renderer.ShaderInstance shader) {
        int n = active(source, PLANES);
        if (n == 0 || FixedFunctionPrograms.isProgram(shader) || !format.contains(VertexFormatElement.POSITION)) return null;
        ByteBuffer v = vertices.get();
        if (v == null) return null;
        int count = v.remaining() / format.getVertexSize();
        int[] own = indices.get();
        int[] order;
        if (own != null) {
            if (mode != VertexFormat.Mode.QUADS && mode != VertexFormat.Mode.TRIANGLES) return null;
            order = java.util.Arrays.copyOf(own, own.length - own.length % 3);
        } else {
            order = primitives(mode, count);
        }
        if (order == null) return null;
        MeshData out = clip(MemoryUtil.memAddress(v), format, mode, own != null, order, count, PLANES, n, modelView);
        if (out != null) clipped++;
        return out;
    }

    // ------------------------------------------------------------------ meshes

    private static MeshData clip(MeshData mesh, float[][] planes, int n, Matrix4f modelView) {
        MeshData.DrawState state = mesh.drawState();
        VertexFormat format = state.format();
        if (!format.contains(VertexFormatElement.POSITION)) return null;
        VertexFormat.Mode mode = state.mode();
        int[] order = primitives(mesh, mode);
        if (order == null) return null;
        return clip(MemoryUtil.memAddress(mesh.vertexBuffer()), format, mode, mesh.indexBuffer() != null, order, state.vertexCount(), planes, n, modelView);
    }

    /** Cuts the primitives {@code order} lists (see {@link #primitives}; {@code indexed}: triangles of an index buffer) of the vertices at {@code base}. */
    private static MeshData clip(long base, VertexFormat format, VertexFormat.Mode mode, boolean indexed, int[] order, int vertexCount, float[][] planes,
            int n, Matrix4f modelView) {
        boolean lines = mode == VertexFormat.Mode.DEBUG_LINES || mode == VertexFormat.Mode.DEBUG_LINE_STRIP;
        int corners = lines ? 2 : mode == VertexFormat.Mode.QUADS && !indexed ? 4 : 3;
        Layout layout = Layout.of(format);
        int stride = format.getVertexSize();
        float[][] poly = new float[corners + 6][layout.floats], spare = new float[corners + 6][layout.floats];
        int size = 0;
        long dst = 0;
        if (memory == null) memory = new ByteBufferBuilder(Math.max(256, vertexCount * stride * 2));
        for (int p = 0; p + corners <= order.length; p += corners) {
            for (int c = 0; c < corners; c++) layout.read(base + (long) order[p + c] * stride, poly[c]);
            int m = lines ? clipSegment(poly, planes, n, modelView) : clipPolygon(poly, corners, planes, n, modelView, spare);
            if (lines) {
                if (m == 0) continue;
                for (int c = 0; c < 2; c++) {
                    dst = memory.reserve(stride);
                    layout.write(poly[c], dst);
                    size++;
                }
                continue;
            }
            // the polygon as a fan of triangles, starting at its first corner (the winding of the primitive)
            for (int t = 1; t + 1 < m; t++) {
                for (int k = 0; k < 3; k++) {
                    dst = memory.reserve(stride);
                    layout.write(poly[k == 0 ? 0 : t + k - 1], dst);
                    size++;
                }
            }
        }
        if (size == 0) {
            // everything cut away: one degenerate triangle of the first vertex draws no fragment
            layout.read(base, poly[0]);
            for (int c = 0; c < 3; c++) layout.write(poly[0], memory.reserve(stride));
            size = 3;
            lines = false;
        }
        ByteBufferBuilder.Result result = memory.build();
        if (result == null) return null;
        VertexFormat.Mode to = lines ? VertexFormat.Mode.DEBUG_LINES : VertexFormat.Mode.TRIANGLES;
        return new MeshData(result, new MeshData.DrawState(format, size, to.indexCount(size), to, VertexFormat.IndexType.least(size)));
    }

    /** The vertex indices of the mesh's primitives in draw order ({@code corners} per primitive, see {@link #clip}), or null for an unsupported mode. */
    static int[] primitives(MeshData mesh, VertexFormat.Mode mode) {
        int count = mesh.drawState().vertexCount();
        ByteBuffer indices = mesh.indexBuffer();
        if (indices != null) {
            // sorted quads and triangles: their index buffer already lists triangles
            if (mode != VertexFormat.Mode.QUADS && mode != VertexFormat.Mode.TRIANGLES) return null;
            int n = mesh.drawState().indexCount();
            int[] out = new int[n - n % 3];
            boolean shorts = mesh.drawState().indexType() == VertexFormat.IndexType.SHORT;
            for (int i = 0; i < out.length; i++) out[i] = shorts ? indices.getShort(indices.position() + i * 2) & 0xFFFF : indices.getInt(indices.position() + i * 4);
            return out;
        }
        return primitives(mode, count);
    }

    static int[] primitives(VertexFormat.Mode mode, int count) {
        switch (mode) {
            case QUADS: {
                int[] out = new int[count - count % 4];
                for (int i = 0; i < out.length; i++) out[i] = i;
                return out;
            }
            case TRIANGLES:
            case DEBUG_LINES: {
                int per = mode == VertexFormat.Mode.TRIANGLES ? 3 : 2;
                int[] out = new int[count - count % per];
                for (int i = 0; i < out.length; i++) out[i] = i;
                return out;
            }
            case TRIANGLE_STRIP: {
                int tris = Math.max(0, count - 2);
                int[] out = new int[tris * 3];
                for (int i = 0; i < tris; i++) {
                    // every second triangle of a strip has its first two corners swapped, keeping the strip's winding
                    out[i * 3] = (i & 1) == 0 ? i : i + 1;
                    out[i * 3 + 1] = (i & 1) == 0 ? i + 1 : i;
                    out[i * 3 + 2] = i + 2;
                }
                return out;
            }
            case TRIANGLE_FAN: {
                int tris = Math.max(0, count - 2);
                int[] out = new int[tris * 3];
                for (int i = 0; i < tris; i++) {
                    out[i * 3] = 0;
                    out[i * 3 + 1] = i + 1;
                    out[i * 3 + 2] = i + 2;
                }
                return out;
            }
            case DEBUG_LINE_STRIP: {
                int segs = Math.max(0, count - 1);
                int[] out = new int[segs * 2];
                for (int i = 0; i < segs; i++) {
                    out[i * 2] = i;
                    out[i * 2 + 1] = i + 1;
                }
                return out;
            }
            default:
                return null; // LINES (quads the line shader widens) and others: left alone
        }
    }

    // ------------------------------------------------------------------ clipping (vertices as floats, the position first)

    /** {@code plane . (modelView * (x, y, z, 1))}: the vertex's distance to the plane in eye space (GL keeps >= 0). */
    static float distance(float[] v, float[] plane, Matrix4f m) {
        float ex = m.m00() * v[0] + m.m10() * v[1] + m.m20() * v[2] + m.m30();
        float ey = m.m01() * v[0] + m.m11() * v[1] + m.m21() * v[2] + m.m31();
        float ez = m.m02() * v[0] + m.m12() * v[1] + m.m22() * v[2] + m.m32();
        float ew = m.m03() * v[0] + m.m13() * v[1] + m.m23() * v[2] + m.m33();
        return plane[0] * ex + plane[1] * ey + plane[2] * ez + plane[3] * ew;
    }

    /**
     * Cuts the polygon {@code poly[0..n)} by each plane in turn (Sutherland-Hodgman), in place; answers its corner count (0: nothing left).
     * {@code poly} and {@code spare} hold at least {@code n + planes} corners.
     */
    static int clipPolygon(float[][] poly, int n, float[][] planes, int planeCount, Matrix4f modelView, float[][] spare) {
        float[][] in = poly, out = spare;
        float[] d = new float[n + planeCount + 1];
        for (int p = 0; p < planeCount && n > 0; p++) {
            for (int i = 0; i < n; i++) d[i] = distance(in[i], planes[p], modelView);
            int m = 0;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                boolean inI = d[i] >= 0, inJ = d[j] >= 0;
                if (inI) System.arraycopy(in[i], 0, out[m++], 0, in[i].length);
                if (inI != inJ) lerp(in[i], in[j], d[i] / (d[i] - d[j]), out[m++]);
            }
            n = m;
            float[][] t = in;
            in = out;
            out = t;
        }
        if (in != poly) for (int i = 0; i < n; i++) System.arraycopy(in[i], 0, poly[i], 0, in[i].length);
        return n;
    }

    /** Cuts the segment {@code seg[0]}-{@code seg[1]} by each plane, in place; answers 2, or 0 when nothing is left. */
    static int clipSegment(float[][] seg, float[][] planes, int planeCount, Matrix4f modelView) {
        for (int p = 0; p < planeCount; p++) {
            float da = distance(seg[0], planes[p], modelView), db = distance(seg[1], planes[p], modelView);
            if (da < 0 && db < 0) return 0;
            if (da < 0) lerp(seg[0], seg[1], da / (da - db), seg[0]);
            else if (db < 0) lerp(seg[1], seg[0], db / (db - da), seg[1]);
        }
        return 2;
    }

    private static void lerp(float[] a, float[] b, float t, float[] out) {
        for (int k = 0; k < out.length; k++) out[k] = a[k] + (b[k] - a[k]) * t;
    }

    // ------------------------------------------------------------------ vertex layout

    /** A format's elements read as floats (each component's numeric value, the position first) and written back (integers rounded). */
    record Layout(List<VertexFormatElement> elements, int[] offsets, int floats) {
        static Layout of(VertexFormat format) {
            List<VertexFormatElement> all = new java.util.ArrayList<>(format.getElements());
            all.remove(VertexFormatElement.POSITION);
            all.add(0, VertexFormatElement.POSITION);
            int[] offsets = new int[all.size()];
            int floats = 0;
            for (int i = 0; i < all.size(); i++) {
                offsets[i] = format.getOffset(all.get(i));
                floats += all.get(i).count();
            }
            return new Layout(List.copyOf(all), offsets, floats);
        }

        void read(long vertex, float[] out) {
            int k = 0;
            for (int i = 0; i < elements.size(); i++) {
                VertexFormatElement e = elements.get(i);
                long at = vertex + offsets[i];
                int size = e.type().size();
                for (int c = 0; c < e.count(); c++, at += size) {
                    out[k++] = switch (e.type()) {
                        case FLOAT -> MemoryUtil.memGetFloat(at);
                        case UBYTE -> MemoryUtil.memGetByte(at) & 0xFF;
                        case BYTE -> MemoryUtil.memGetByte(at);
                        case USHORT -> MemoryUtil.memGetShort(at) & 0xFFFF;
                        case SHORT -> MemoryUtil.memGetShort(at);
                        case UINT, INT -> MemoryUtil.memGetInt(at);
                    };
                }
            }
        }

        void write(float[] v, long vertex) {
            int k = 0;
            for (int i = 0; i < elements.size(); i++) {
                VertexFormatElement e = elements.get(i);
                long at = vertex + offsets[i];
                int size = e.type().size();
                for (int c = 0; c < e.count(); c++, at += size) {
                    float f = v[k++];
                    switch (e.type()) {
                        case FLOAT -> MemoryUtil.memPutFloat(at, f);
                        case UBYTE, BYTE -> MemoryUtil.memPutByte(at, (byte) Math.round(f));
                        case USHORT, SHORT -> MemoryUtil.memPutShort(at, (short) Math.round(f));
                        case UINT, INT -> MemoryUtil.memPutInt(at, Math.round(f));
                    }
                }
            }
            // padding bytes between elements (none in the game's formats) are left as reserved
        }
    }
}
