package org.kylepitcock.legacyconnector.core.glsl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.GameRenderer;
import org.lwjgl.system.MemoryUtil;

/**
 * Wide lines of GL 1.x ({@code glLineWidth} above 1 before a {@code GL_LINES} or {@code GL_LINE_STRIP} draw). Minecraft up to 1.16 ran on a
 * compatibility profile, where GL drew such lines that many pixels wide; since 1.17 the game runs a forward-compatible core profile, where a width
 * above 1 is an error and lines are one pixel. 1.21.1 draws its own wide lines as quads: its {@code LINES} mode carries each vertex's line
 * direction as a normal and the line shader ({@code rendertype_lines}) offsets the two copies of each vertex across the line by the line width in
 * pixels. So a line draw of a pre-1.17 mod's own code made with a width above 1 is rewritten before upload into that mode and drawn by that shader.
 * Only draws the layer armed as such a mod's own ({@link #arm}), with per-vertex colours and no texture coordinates (a textured or uncoloured line
 * stays a one-pixel GL line), and not while a mod's own program is bound; lines such a mod draws in immediate mode come through
 * {@link #drawVertices}. Render thread only.
 */
public final class WideLines {
    private WideLines() {}

    private static boolean armed;
    /** The mesh being drawn was rewritten here: the line shader draws it ({@link #shader}). */
    private static boolean widened;
    /** A line draw of client vertices ({@link #drawVertices}) is being uploaded: the line shader draws it. */
    private static boolean drawing;
    /** Holds rewritten lines until their upload (render thread; each result is freed by the upload). */
    private static ByteBufferBuilder memory;
    /** Line draws rewritten so far (diagnostics and client scenarios). */
    private static long rewritten;

    public static long rewritten() {
        return rewritten;
    }

    /** Arms (or disarms) the rewrite for the draws a pre-1.17 mod's own code makes; answers what was armed before. */
    public static boolean arm(boolean on) {
        boolean before = armed;
        armed = on;
        return before;
    }

    /** The mesh to upload: {@code mesh} itself, or when a wide line draw applies a new mesh of quads in the {@code LINES} mode ({@code mesh} is closed). */
    public static MeshData prepare(MeshData mesh) {
        widened = false;
        if (!armed || mesh == null || mesh.indexBuffer() != null || RenderSystem.getShaderLineWidth() <= 1.0f || LegacyPrograms.anyCurrent()) return mesh;
        MeshData.DrawState state = mesh.drawState();
        VertexFormat.Mode mode = state.mode();
        boolean strip = mode == VertexFormat.Mode.DEBUG_LINE_STRIP;
        if (mode != VertexFormat.Mode.DEBUG_LINES && !strip) return mesh;
        VertexFormat format = state.format();
        if (!format.contains(VertexFormatElement.POSITION) || !format.contains(VertexFormatElement.COLOR) || format.contains(VertexFormatElement.UV0))
            return mesh;
        MeshData wide = widen(MemoryUtil.memAddress(mesh.vertexBuffer()), state.vertexCount(), format, strip);
        if (wide == null) return mesh;
        mesh.close();
        widened = true;
        rewritten++;
        return wide;
    }

    /** After the other draw hooks chose the draw's shader: a rewritten line draw is drawn by the game's line shader. */
    public static void shader() {
        if (!widened && !drawing) return;
        widened = false;
        RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
    }

    /**
     * Draws GL 1.x lines collected on the client ({@code glBegin(GL_LINES)} ... {@code glEnd}, JEI 1.16's ghost drag line) as wide lines when the
     * line width is above 1 and no program of the mod's own is bound: {@code count} vertices of {@code floats} floats each, the position at 0
     * and the colour (0-1) at {@code colour}. Answers whether it drew them (else the caller draws its one-pixel GL lines).
     */
    public static boolean drawVertices(float[] v, int count, int floats, int colour, boolean strip) {
        if (count < 2 || RenderSystem.getShaderLineWidth() <= 1.0f || LegacyPrograms.anyCurrent()) return false;
        int segments = strip ? count - 1 : count / 2;
        if (memory == null) memory = new ByteBufferBuilder(segments * 4 * DefaultVertexFormat.POSITION_COLOR_NORMAL.getVertexSize());
        BufferBuilder out = new BufferBuilder(memory, VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        int written = 0;
        for (int seg = 0; seg < segments; seg++) {
            int a = (strip ? seg : seg * 2) * floats, b = a + floats;
            float dx = v[b] - v[a], dy = v[b + 1] - v[a + 1], dz = v[b + 2] - v[a + 2];
            float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length == 0) continue;
            dx /= length;
            dy /= length;
            dz /= length;
            for (int at : new int[] {a, b}) {
                out.addVertex(v[at], v[at + 1], v[at + 2])
                        .setColor(v[at + colour], v[at + colour + 1], v[at + colour + 2], v[at + colour + 3])
                        .setNormal(dx, dy, dz);
            }
            written++;
        }
        MeshData mesh = out.build();
        if (mesh == null) return true;   // only zero-length lines: GL drew nothing either
        drawing = true;
        try {
            com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);
        } finally {
            drawing = false;
        }
        rewritten++;
        return true;
    }

    /** Each segment as one line of the {@code LINES} mode: both ends with the segment's direction as their normal. Null when no segment has length. */
    static MeshData widen(long base, int count, VertexFormat format, boolean strip) {
        int stride = format.getVertexSize();
        int position = format.getOffset(VertexFormatElement.POSITION);
        int color = format.getOffset(VertexFormatElement.COLOR);
        int segments = strip ? count - 1 : count / 2;
        if (segments <= 0) return null;
        if (memory == null) memory = new ByteBufferBuilder(segments * 4 * DefaultVertexFormat.POSITION_COLOR_NORMAL.getVertexSize());
        BufferBuilder out = new BufferBuilder(memory, VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        int written = 0;
        for (int seg = 0; seg < segments; seg++) {
            long a = base + (long) (strip ? seg : seg * 2) * stride, b = a + stride;
            float ax = MemoryUtil.memGetFloat(a + position), ay = MemoryUtil.memGetFloat(a + position + 4), az = MemoryUtil.memGetFloat(a + position + 8);
            float bx = MemoryUtil.memGetFloat(b + position), by = MemoryUtil.memGetFloat(b + position + 4), bz = MemoryUtil.memGetFloat(b + position + 8);
            float dx = bx - ax, dy = by - ay, dz = bz - az;
            float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length == 0) continue;   // GL drew no fragment for a zero-length line
            dx /= length;
            dy /= length;
            dz /= length;
            vertex(out, ax, ay, az, a + color, dx, dy, dz);
            vertex(out, bx, by, bz, b + color, dx, dy, dz);
            written++;
        }
        if (written == 0) {
            // BufferBuilder.build answers null for no vertices; the draw then keeps its own mesh
            out.build();
            return null;
        }
        return out.build();
    }

    private static void vertex(BufferBuilder out, float x, float y, float z, long rgba, float nx, float ny, float nz) {
        out.addVertex(x, y, z)
                .setColor(MemoryUtil.memGetByte(rgba) & 0xFF, MemoryUtil.memGetByte(rgba + 1) & 0xFF, MemoryUtil.memGetByte(rgba + 2) & 0xFF,
                        MemoryUtil.memGetByte(rgba + 3) & 0xFF)
                .setNormal(nx, ny, nz);
    }
}
