package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

/**
 * GL 1.x immediate mode from a 1.16 mod's raw calls ({@code GL11.glBegin}, {@code glVertex*}, {@code glColor*}, {@code glTexCoord*}, {@code glNormal*},
 * {@code glEnd}). The core profile has none of these: LWJGL aborted the JVM at the first {@code glBegin}. The vertices are collected with GL's
 * current colour, texture coordinate and normal at each {@code glVertex}, as GL took them, and {@code glEnd} draws them as client arrays
 * ({@link ClientArrays1165}: the legacy render state set up around the draw, else the fixed-function program configured from GL's state).
 *
 * <p>GL's current colour ({@link org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour}) colours the vertices given before a {@code glColor}
 * inside {@code glBegin}/{@code glEnd}; inside, a {@code glColor} sets the colour of the vertices that follow. The vertices carry their colour, so
 * the draw runs with a white shader colour, and the colour set last is the current colour afterwards, as in GL. A display list being compiled records the batch instead ({@link DisplayLists1165}).
 * Render thread only.
 */
public final class Immediate1165 {
    private Immediate1165() {}

    /** Floats per vertex: position 3, colour 4, texture 2, normal 3. */
    static final int FLOATS = 12;
    static final int STRIDE = FLOATS * 4;

    private static boolean inside;
    private static int mode;
    private static float[] data = new float[FLOATS * 64];
    private static int count;
    private static boolean textured, normals, colored;
    /** The vertices given before the first {@code glColor} inside the batch: they take GL's current colour. */
    private static int inherited;
    /** GL's current colour inside the batch (set from the shader colour at glBegin), texture coordinate and normal. */
    private static final float[] color = new float[4];
    private static float s, t;
    private static float nx, ny = 0, nz = 1;

    /** Whether a {@code glBegin} is open. */
    public static boolean inside() {
        return inside;
    }

    public static void glBegin(int glMode) {
        inside = true;
        mode = glMode;
        count = 0;
        inherited = -1;
        textured = normals = colored = false;
        float[] c = org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour.get();
        System.arraycopy(c, 0, color, 0, 4);
    }

    /** A {@code glColor} inside {@code glBegin}: the colour of the vertices that follow; false outside (the caller sets the shader colour). */
    public static boolean color(float r, float g, float b, float a) {
        if (!inside) return false;
        color[0] = r;
        color[1] = g;
        color[2] = b;
        color[3] = a;
        if (!colored) inherited = count;
        colored = true;
        return true;
    }

    public static void glTexCoord2f(float u, float v) {
        s = u;
        t = v;
        if (inside) textured = true;
    }

    public static void glTexCoord2d(double u, double v) {
        glTexCoord2f((float) u, (float) v);
    }

    public static void glNormal3f(float x, float y, float z) {
        nx = x;
        ny = y;
        nz = z;
        if (inside) normals = true;
    }

    public static void glVertex3f(float x, float y, float z) {
        if (!inside) return; // GL ignores a vertex outside glBegin/glEnd
        if ((count + 1) * FLOATS > data.length) data = java.util.Arrays.copyOf(data, data.length * 2);
        int o = count * FLOATS;
        data[o] = x;
        data[o + 1] = y;
        data[o + 2] = z;
        System.arraycopy(color, 0, data, o + 3, 4);
        data[o + 7] = s;
        data[o + 8] = t;
        data[o + 9] = nx;
        data[o + 10] = ny;
        data[o + 11] = nz;
        count++;
    }

    public static void glVertex3d(double x, double y, double z) {
        glVertex3f((float) x, (float) y, (float) z);
    }

    public static void glVertex2f(float x, float y) {
        glVertex3f(x, y, 0.0F);
    }

    public static void glVertex2d(double x, double y) {
        glVertex3f((float) x, (float) y, 0.0F);
    }

    public static void glVertex2i(int x, int y) {
        glVertex3f(x, y, 0.0F);
    }

    public static void glVertex3i(int x, int y, int z) {
        glVertex3f(x, y, z);
    }

    private static final int GL_LINES = 1, GL_LINE_LOOP = 2, GL_LINE_STRIP = 3, GL_TRIANGLES = 4, GL_TRIANGLE_STRIP = 5, GL_TRIANGLE_FAN = 6,
            GL_QUADS = 7, GL_QUAD_STRIP = 8, GL_POLYGON = 9;

    /**
     * GL 1.x flat shading of a batch: every vertex of a primitive takes the colour and normal of the primitive's provoking vertex, GL's table for
     * each mode (0-based): line {@code i} its vertex {@code 2i + 1}, strip or loop segment {@code i} its vertex {@code i + 1} (the closing segment of a
     * loop vertex 0), triangle {@code i} {@code 3i + 2}, strip and fan triangle {@code i} {@code i + 2}, quad {@code i} {@code 4i + 3}, quad strip
     * quad {@code i} {@code 2i + 3}, a polygon its first vertex. Connected primitives share vertices that need different colours, so they become
     * independent ones (lines, triangles in GL's winding, quads). Points and an empty batch are left as they are.
     */
    static Batch flat(Batch b) {
        int n = b.count, mode = b.mode;
        int[][] prims; // each: the source vertices in order, then the provoking one
        int outMode;
        switch (mode) {
            case GL_LINES -> {
                outMode = GL_LINES;
                prims = new int[n / 2][];
                for (int i = 0; i < prims.length; i++) prims[i] = new int[] {2 * i, 2 * i + 1, 2 * i + 1};
            }
            case GL_LINE_STRIP, GL_LINE_LOOP -> {
                outMode = GL_LINES;
                int segments = Math.max(0, n - 1) + (mode == GL_LINE_LOOP && n > 1 ? 1 : 0);
                prims = new int[segments][];
                for (int i = 0; i < segments; i++) {
                    int a = i, c = (i + 1) % n;
                    prims[i] = new int[] {a, c, i + 1 < n ? i + 1 : 0};
                }
            }
            case GL_TRIANGLES -> {
                outMode = GL_TRIANGLES;
                prims = new int[n / 3][];
                for (int i = 0; i < prims.length; i++) prims[i] = new int[] {3 * i, 3 * i + 1, 3 * i + 2, 3 * i + 2};
            }
            case GL_TRIANGLE_STRIP -> {
                outMode = GL_TRIANGLES;
                prims = new int[Math.max(0, n - 2)][];
                for (int i = 0; i < prims.length; i++) {
                    boolean odd = (i & 1) != 0;
                    prims[i] = new int[] {odd ? i + 1 : i, odd ? i : i + 1, i + 2, i + 2};
                }
            }
            case GL_TRIANGLE_FAN -> {
                outMode = GL_TRIANGLES;
                prims = new int[Math.max(0, n - 2)][];
                for (int i = 0; i < prims.length; i++) prims[i] = new int[] {0, i + 1, i + 2, i + 2};
            }
            case GL_QUADS -> {
                outMode = GL_QUADS;
                prims = new int[n / 4][];
                for (int i = 0; i < prims.length; i++) prims[i] = new int[] {4 * i, 4 * i + 1, 4 * i + 2, 4 * i + 3, 4 * i + 3};
            }
            case GL_QUAD_STRIP -> {
                outMode = GL_QUADS;
                prims = new int[Math.max(0, n / 2 - 1)][];
                for (int i = 0; i < prims.length; i++) prims[i] = new int[] {2 * i, 2 * i + 1, 2 * i + 3, 2 * i + 2, 2 * i + 3};
            }
            case GL_POLYGON -> {
                outMode = GL_POLYGON;
                int[] all = new int[n + 1];
                for (int i = 0; i < n; i++) all[i] = i;
                all[n] = 0;
                prims = n >= 3 ? new int[][] {all} : new int[0][];
            }
            default -> {
                return b;
            }
        }
        int total = 0;
        for (int[] p : prims) total += p.length - 1;
        float[] out = new float[total * FLOATS];
        int o = 0;
        for (int[] p : prims) {
            int provoking = p[p.length - 1] * FLOATS;
            for (int k = 0; k < p.length - 1; k++, o += FLOATS) {
                System.arraycopy(b.vertices, p[k] * FLOATS, out, o, FLOATS);
                System.arraycopy(b.vertices, provoking + 3, out, o + 3, 4); // colour
                System.arraycopy(b.vertices, provoking + 9, out, o + 9, 3); // normal
            }
        }
        return new Batch(outMode, out, total, b.textured, b.normals, b.colorAfter, b.colored);
    }

    /**
     * The batch with its first {@code inherited} vertices in GL's current colour {@code current}: GL took a vertex's colour from the current one
     * unless a {@code glColor} inside the batch set it, so a display list's batch drawn later takes the colour current then (a {@code glColor} the
     * list recorded before it included). The batch itself when that changes nothing.
     */
    static Batch currentColour(Batch b, float[] current) {
        boolean same = true;
        for (int i = 0; i < b.inherited && same; i++)
            for (int k = 0; k < 4; k++) same &= b.vertices[i * FLOATS + 3 + k] == current[k];
        if (same) return b;
        float[] v = b.vertices.clone();
        for (int i = 0; i < b.inherited; i++) System.arraycopy(current, 0, v, i * FLOATS + 3, 4);
        return new Batch(b.mode, v, b.count, b.textured, b.normals, b.colorAfter, b.colored, 0);
    }

    /** A finished batch: its mode, vertices, which attributes it set and how many of its first vertices took GL's current colour. */
    record Batch(int mode, float[] vertices, int count, boolean textured, boolean normals, float[] colorAfter, boolean colored, int inherited) {
        Batch(int mode, float[] vertices, int count, boolean textured, boolean normals, float[] colorAfter, boolean colored) {
            this(mode, vertices, count, textured, normals, colorAfter, colored, 0);
        }
    }

    public static void glEnd() {
        if (!inside) return;
        inside = false;
        Batch batch = new Batch(mode, java.util.Arrays.copyOf(data, count * FLOATS), count, textured, normals, color.clone(), colored,
                inherited < 0 ? count : inherited);
        if (DisplayLists1165.record(batch)) return;
        draw(batch);
    }

    /** {@code b}'s lines drawn wide when the line width asks for it (the vertices carry the colour: the shader colour is white meanwhile). */
    private static boolean wideLines(Batch b) {
        float[] shaderColor = RenderSystem.getShaderColor().clone();
        org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour.shaderColour(1.0F, 1.0F, 1.0F, 1.0F);
        try {
            return org.kylepitcock.legacyconnector.core.glsl.WideLines.drawVertices(b.vertices, b.count, FLOATS, 3, b.mode == GL_LINE_STRIP);
        } finally {
            org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour.shaderColour(shaderColor[0], shaderColor[1], shaderColor[2], shaderColor[3]);
        }
    }

    /** Draws a batch as client arrays (also a display list's batch when the list is called), flat when GL's shade model is ({@link ShadeModel1165}). */
    static void draw(Batch b) {
        b = currentColour(b, org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour.get());
        if (ShadeModel1165.flat()) b = flat(b);
        // a line wider than a pixel, as the compatibility profile drew it: quads of that width (WideLines)
        if (!b.textured && (b.mode == GL_LINES || b.mode == GL_LINE_STRIP) && RawPrograms1165.currentProgram() == 0 && wideLines(b)) {
            if (b.colored) org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour.set(b.colorAfter[0], b.colorAfter[1], b.colorAfter[2], b.colorAfter[3]);
            return;
        }
        if (b.count > 0) {
            ByteBuffer buf = MemoryUtil.memAlloc(b.count * STRIDE);
            ClientArrays1165.Pointer[] saved = ClientArrays1165.save();
            float[] shaderColor = RenderSystem.getShaderColor().clone();
            try {
                buf.asFloatBuffer().put(b.vertices, 0, b.count * FLOATS);
                long address = MemoryUtil.memAddress(buf);
                ClientArrays1165.clientArrays(address, STRIDE, b.textured, b.normals);
                org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour.shaderColour(1.0F, 1.0F, 1.0F, 1.0F); // the vertices carry the colour
                ClientArrays1165.drawArrays(b.mode, 0, b.count);
            } finally {
                org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour.shaderColour(shaderColor[0], shaderColor[1], shaderColor[2], shaderColor[3]);
                ClientArrays1165.restore(saved);
                MemoryUtil.memFree(buf);
            }
        }
        // the colour set last in the batch stays GL's current colour (not the shader colour: GL's colour did not tint draws with colours per vertex)
        if (b.colored) org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour.set(b.colorAfter[0], b.colorAfter[1], b.colorAfter[2], b.colorAfter[3]);
    }
}
