package org.kylepitcock.legacyconnector.client.renderoracle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * A small CPU implementation of the OpenGL 1.x fixed-function pipeline: the reference side of the render oracle. It knows what legacy
 * rendering code relied on and nothing of the emulation: matrix stacks (model-view, projection, texture per unit), immediate mode and
 * client-side draws (points are not drawn; lines one pixel wide, or the line width), every filled primitive mode, texturing (nearest or
 * linear, repeat or clamp, GL_MODULATE), texture coordinate generation (object and eye linear, with the projective q coordinate divided per
 * fragment), the current colour, smooth and flat shading, back-face culling, linear/exp/exp2 fog, the alpha test, blending (factors,
 * separate alpha factors, equations, the constant colour), colour and depth masks, depth test and function, scissor, viewport, clears,
 * display lists (compile, compile and execute, nested calls) and glPushAttrib/glPopAttrib. Targets are RGBA8 images with a depth buffer.
 *
 * <p>What it does not emulate is reported through {@link #unsupported} (lighting, stencil, logic ops, other texture environments, sphere
 * maps, clip planes, programs, polygon line mode); a scenario that needs any of it is skipped instead of compared.</p>
 *
 * <p>A GLSL program is modelled only when the scenario that made it registered a {@link ProgramModel} for its id (the shader's fragment
 * stage written in Java; its vertex stage is the fixed-function transform, {@code ftransform()} and {@code gl_TextureMatrix[0] *
 * gl_MultiTexCoord0}): the model replaces texturing and fog, the per-fragment operations after it (alpha test, depth, blending, masks)
 * stay. Any other bound program is unsupported.</p>
 */
final class RefGl {
    // ---------------------------------------------------------------- constants (GL 1.x / 1.4 / 3.0 enums)
    static final int GL_TEXTURE_2D = 0x0DE1, GL_BLEND = 0x0BE2, GL_ALPHA_TEST = 0x0BC0, GL_DEPTH_TEST = 0x0B71, GL_CULL_FACE = 0x0B44,
            GL_FOG = 0x0B60, GL_LIGHTING = 0x0B50, GL_SCISSOR_TEST = 0x0C11, GL_STENCIL_TEST = 0x0B90, GL_COLOR_LOGIC_OP = 0x0BF2,
            GL_TEXTURE_GEN_S = 0x0C60, GL_POLYGON_OFFSET_FILL = 0x8037, GL_LINE_STIPPLE = 0x0B24, GL_CLIP_PLANE0 = 0x3000;
    static final int GL_MODELVIEW = 0x1700, GL_PROJECTION = 0x1701, GL_TEXTURE = 0x1702;
    static final int GL_POINTS = 0, GL_LINES = 1, GL_LINE_LOOP = 2, GL_LINE_STRIP = 3, GL_TRIANGLES = 4, GL_TRIANGLE_STRIP = 5,
            GL_TRIANGLE_FAN = 6, GL_QUADS = 7, GL_QUAD_STRIP = 8, GL_POLYGON = 9;
    static final int GL_ZERO = 0, GL_ONE = 1, GL_SRC_COLOR = 0x300, GL_ONE_MINUS_SRC_COLOR = 0x301, GL_SRC_ALPHA = 0x302,
            GL_ONE_MINUS_SRC_ALPHA = 0x303, GL_DST_ALPHA = 0x304, GL_ONE_MINUS_DST_ALPHA = 0x305, GL_DST_COLOR = 0x306,
            GL_ONE_MINUS_DST_COLOR = 0x307, GL_SRC_ALPHA_SATURATE = 0x308, GL_CONSTANT_COLOR = 0x8001, GL_ONE_MINUS_CONSTANT_COLOR = 0x8002,
            GL_CONSTANT_ALPHA = 0x8003, GL_ONE_MINUS_CONSTANT_ALPHA = 0x8004;
    static final int GL_FUNC_ADD = 0x8006, GL_MIN = 0x8007, GL_MAX = 0x8008, GL_FUNC_SUBTRACT = 0x800A, GL_FUNC_REVERSE_SUBTRACT = 0x800B;
    static final int GL_NEVER = 0x200, GL_LESS = 0x201, GL_EQUAL = 0x202, GL_LEQUAL = 0x203, GL_GREATER = 0x204, GL_NOTEQUAL = 0x205,
            GL_GEQUAL = 0x206, GL_ALWAYS = 0x207;
    static final int GL_FOG_DENSITY = 0x0B62, GL_FOG_START = 0x0B63, GL_FOG_END = 0x0B64, GL_FOG_MODE = 0x0B65, GL_FOG_COLOR = 0x0B66,
            GL_LINEAR = 0x2601, GL_EXP = 0x0800, GL_EXP2 = 0x0801;
    static final int GL_S = 0x2000, GL_TEXTURE_GEN_MODE = 0x2500, GL_OBJECT_PLANE = 0x2501, GL_EYE_PLANE = 0x2502, GL_EYE_LINEAR = 0x2400,
            GL_OBJECT_LINEAR = 0x2401, GL_SPHERE_MAP = 0x2402;
    static final int GL_TEXTURE_MAG_FILTER = 0x2800, GL_TEXTURE_MIN_FILTER = 0x2801, GL_TEXTURE_WRAP_S = 0x2802, GL_TEXTURE_WRAP_T = 0x2803,
            GL_NEAREST = 0x2600, GL_REPEAT = 0x2901, GL_CLAMP = 0x2900, GL_CLAMP_TO_EDGE = 0x812F, GL_MIRRORED_REPEAT = 0x8370;
    static final int GL_FRONT = 0x404, GL_BACK = 0x405, GL_FRONT_AND_BACK = 0x408, GL_CW = 0x900, GL_CCW = 0x901, GL_FLAT = 0x1D00,
            GL_SMOOTH = 0x1D01, GL_LINE = 0x1B01, GL_FILL = 0x1B02;
    static final int GL_COLOR_BUFFER_BIT = 0x4000, GL_DEPTH_BUFFER_BIT = 0x100;
    static final int GL_TEXTURE_ENV_MODE = 0x2200, GL_MODULATE = 0x2100, GL_TEXTURE_ENV = 0x2300;
    static final int GL_COMPILE = 0x1300, GL_COMPILE_AND_EXECUTE = 0x1301;
    static final int GL_TEXTURE0 = 0x84C0;

    // ---------------------------------------------------------------- targets and textures

    /** An RGBA8 colour buffer (row 0 is the bottom row, as GL's window coordinates) with an optional depth buffer. */
    static final class Target {
        final String name;
        final int w, h;
        final float[] c;
        final float[] d;

        Target(String name, int w, int h, boolean depth) {
            this.name = name;
            this.w = w;
            this.h = h;
            this.c = new float[w * h * 4];
            this.d = depth ? new float[w * h] : null;
            if (d != null) Arrays.fill(d, 1.0F);
        }

        void fill(float r, float g, float b, float a) {
            float qr = q8(r), qg = q8(g), qb = q8(b), qa = q8(a);
            for (int i = 0; i < w * h; i++) {
                c[i * 4] = qr;
                c[i * 4 + 1] = qg;
                c[i * 4 + 2] = qb;
                c[i * 4 + 3] = qa;
            }
        }
    }

    /** A texture: level 0 pixels (row 0 is the first row of the image data, t = 0) or a live render target, and its sampling parameters. */
    static final class Tex {
        final String name;
        final int w, h;
        final float[] rgba;
        final Target live;
        int minFilter = GL_NEAREST, magFilter = GL_NEAREST, wrapS = GL_REPEAT, wrapT = GL_REPEAT;

        Tex(String name, int w, int h, float[] rgba) {
            this.name = name;
            this.w = w;
            this.h = h;
            this.rgba = rgba;
            this.live = null;
        }

        Tex(String name, Target live) {
            this.name = name;
            this.w = live.w;
            this.h = live.h;
            this.rgba = live.c;
            this.live = live;
            wrapS = wrapT = GL_CLAMP_TO_EDGE;
        }
    }

    /** One vertex of a draw: object position, colour (null: the current colour), texture coordinates (null: the current ones). */
    record Draw(int mode, double[] pos, float[] color, float[] uv) {
        int count() {
            return pos.length / 3;
        }
    }

    final Target main;
    Target target;
    /** Features met that this reference does not emulate (the scenario is skipped). */
    final Set<String> unsupported = new LinkedHashSet<>();
    /** Notes about what was approximated. */
    final Set<String> notes = new LinkedHashSet<>();
    long primitives, fragments;

    // ---------------------------------------------------------------- state

    private static final int UNITS = 8;
    int matrixMode = GL_MODELVIEW;
    double[] modelView = identity(), projection = identity();
    final double[][] textureMatrix = new double[UNITS][];
    final ArrayDeque<double[]> modelViewStack = new ArrayDeque<>(), projectionStack = new ArrayDeque<>();
    final List<ArrayDeque<double[]>> textureStacks = new ArrayList<>();
    int activeUnit;
    final boolean[] texture2d = new boolean[UNITS];
    final Tex[] bound = new Tex[UNITS];
    final boolean[][] texGen = new boolean[UNITS][4];
    final int[][] texGenMode = new int[UNITS][4];
    final double[][][] objectPlane = new double[UNITS][4][];
    final double[][][] eyePlane = new double[UNITS][4][];
    int texEnvMode = GL_MODULATE;
    float[] color = {1, 1, 1, 1};
    float[] texCoord = {0, 0, 0, 1};
    float[] normal = {0, 0, 1};
    boolean blend, alphaTest, depthTest, cull, fog, lighting, scissorTest, stencilTest, logicOp, lineStipple;
    final boolean[] clipPlanes = new boolean[6];
    int srcRgb = GL_ONE, dstRgb = GL_ZERO, srcAlpha = GL_ONE, dstAlpha = GL_ZERO, eqRgb = GL_FUNC_ADD, eqAlpha = GL_FUNC_ADD;
    float[] blendColor = {0, 0, 0, 0};
    int alphaFunc = GL_ALWAYS;
    float alphaRef;
    int depthFunc = GL_LESS;
    boolean depthMask = true;
    double clearDepth = 1.0;
    final boolean[] colorMask = {true, true, true, true};
    float[] clearColor = {0, 0, 0, 0};
    int cullFace = GL_BACK, frontFace = GL_CCW, shadeModel = GL_SMOOTH, polygonMode = GL_FILL;
    int fogMode = GL_EXP;
    float fogDensity = 1, fogStart = 0, fogEnd = 1;
    float[] fogColor = {0, 0, 0, 0};
    int[] viewport;
    int[] scissor;
    float lineWidth = 1;
    /** A program without a model is bound (unsupported when drawing). */
    boolean program;
    /** The model of the bound program, null for none. */
    ProgramModel shader;

    /**
     * A program's fragment stage in Java: the colour of a fragment from its texture coordinates (unit 0's, after the texture matrix) and its
     * interpolated colour; it samples the units it reads through {@link #sampleUnit}.
     */
    interface ProgramModel {
        double[] shade(RefGl gl, double s, double t, double r, double g, double b, double a);
    }

    /** Models of the scenarios' programs by program id (ids are never reused, so the map only grows by the oracle's own programs). */
    static final Map<Integer, ProgramModel> PROGRAM_MODELS = new java.util.concurrent.ConcurrentHashMap<>();

    /** texture2D(sampler of unit {@code unit}, (s, t)) with the texture's magnification filter; (0, 0, 0, 1) without a texture. */
    double[] sampleUnit(int unit, double s, double t) {
        Tex tex = unit >= 0 && unit < UNITS ? bound[unit] : null;
        if (tex == null) return new double[] {0, 0, 0, 1};
        sample(tex, s, t, tex.magFilter);
        return texel.clone();
    }

    // immediate mode
    private int beginMode = -1;
    private final List<double[]> immPos = new ArrayList<>();
    private final List<float[]> immColor = new ArrayList<>(), immUv = new ArrayList<>();

    // display lists
    private final Map<Integer, List<Consumer<RefGl>>> lists = new HashMap<>();
    private List<Consumer<RefGl>> compiling;
    private int compilingId, compileMode;
    private int callDepth;
    int listBase;

    private final ArrayDeque<Saved> attribs = new ArrayDeque<>();

    RefGl(int width, int height) {
        main = new Target("main", width, height, true);
        target = main;
        viewport = new int[] {0, 0, width, height};
        scissor = new int[] {0, 0, width, height};
        for (int u = 0; u < UNITS; u++) {
            textureMatrix[u] = identity();
            textureStacks.add(new ArrayDeque<>());
            for (int i = 0; i < 4; i++) {
                texGenMode[u][i] = GL_EYE_LINEAR;
                objectPlane[u][i] = new double[] {i == 0 ? 1 : 0, i == 1 ? 1 : 0, 0, 0};
                eyePlane[u][i] = new double[] {i == 0 ? 1 : 0, i == 1 ? 1 : 0, 0, 0};
            }
        }
    }

    // ---------------------------------------------------------------- command dispatch (display lists)

    /** A GL command: compiled into the list being built, executed now, or both. */
    void cmd(Consumer<RefGl> c) {
        if (compiling != null) {
            compiling.add(c);
            if (compileMode == GL_COMPILE_AND_EXECUTE) c.accept(this);
        } else {
            c.accept(this);
        }
    }

    void newList(int id, int mode) {
        if (compiling != null) {
            unsupported.add("glNewList inside glNewList");
            return;
        }
        compiling = new ArrayList<>();
        compilingId = id;
        compileMode = mode == GL_COMPILE_AND_EXECUTE ? GL_COMPILE_AND_EXECUTE : GL_COMPILE;
    }

    void endList() {
        if (compiling == null) return;
        lists.put(compilingId, compiling);
        compiling = null;
    }

    void deleteLists(int id, int range) {
        for (int i = 0; i < range; i++) lists.remove(id + i);
    }

    void callList(int id) {
        List<Consumer<RefGl>> l = lists.get(id);
        if (l == null || callDepth > 64) return;
        callDepth++;
        try {
            for (Consumer<RefGl> c : List.copyOf(l)) c.accept(this);
        } finally {
            callDepth--;
        }
    }

    // ---------------------------------------------------------------- capabilities

    void enable(int cap, boolean on) {
        switch (cap) {
            case GL_TEXTURE_2D -> texture2d[activeUnit] = on;
            case GL_BLEND -> blend = on;
            case GL_ALPHA_TEST -> alphaTest = on;
            case GL_DEPTH_TEST -> depthTest = on;
            case GL_CULL_FACE -> cull = on;
            case GL_FOG -> fog = on;
            case GL_LIGHTING -> lighting = on;
            case GL_SCISSOR_TEST -> scissorTest = on;
            case GL_STENCIL_TEST -> stencilTest = on;
            case GL_COLOR_LOGIC_OP -> logicOp = on;
            case GL_LINE_STIPPLE -> lineStipple = on;
            case 0x0C60, 0x0C61, 0x0C62, 0x0C63 -> texGen[activeUnit][cap - GL_TEXTURE_GEN_S] = on;
            default -> {
                if (cap >= GL_CLIP_PLANE0 && cap < GL_CLIP_PLANE0 + 6) clipPlanes[cap - GL_CLIP_PLANE0] = on;
                // lights, colour material, normalize, rescale normal, polygon offset, smoothing, dithering: no effect on this reference's output
            }
        }
    }

    // ---------------------------------------------------------------- matrices (column-major, as GL)

    static double[] identity() {
        double[] m = new double[16];
        m[0] = m[5] = m[10] = m[15] = 1;
        return m;
    }

    static double[] mul(double[] a, double[] b) {
        double[] r = new double[16];
        for (int c = 0; c < 4; c++) {
            for (int row = 0; row < 4; row++) {
                double s = 0;
                for (int k = 0; k < 4; k++) s += a[k * 4 + row] * b[c * 4 + k];
                r[c * 4 + row] = s;
            }
        }
        return r;
    }

    static double[] transform(double[] m, double x, double y, double z, double w) {
        return new double[] {m[0] * x + m[4] * y + m[8] * z + m[12] * w, m[1] * x + m[5] * y + m[9] * z + m[13] * w,
                m[2] * x + m[6] * y + m[10] * z + m[14] * w, m[3] * x + m[7] * y + m[11] * z + m[15] * w};
    }

    static double[] invert(double[] m) {
        double[] inv = new double[16];
        inv[0] = m[5] * m[10] * m[15] - m[5] * m[11] * m[14] - m[9] * m[6] * m[15] + m[9] * m[7] * m[14] + m[13] * m[6] * m[11] - m[13] * m[7] * m[10];
        inv[4] = -m[4] * m[10] * m[15] + m[4] * m[11] * m[14] + m[8] * m[6] * m[15] - m[8] * m[7] * m[14] - m[12] * m[6] * m[11] + m[12] * m[7] * m[10];
        inv[8] = m[4] * m[9] * m[15] - m[4] * m[11] * m[13] - m[8] * m[5] * m[15] + m[8] * m[7] * m[13] + m[12] * m[5] * m[11] - m[12] * m[7] * m[9];
        inv[12] = -m[4] * m[9] * m[14] + m[4] * m[10] * m[13] + m[8] * m[5] * m[14] - m[8] * m[6] * m[13] - m[12] * m[5] * m[10] + m[12] * m[6] * m[9];
        inv[1] = -m[1] * m[10] * m[15] + m[1] * m[11] * m[14] + m[9] * m[2] * m[15] - m[9] * m[3] * m[14] - m[13] * m[2] * m[11] + m[13] * m[3] * m[10];
        inv[5] = m[0] * m[10] * m[15] - m[0] * m[11] * m[14] - m[8] * m[2] * m[15] + m[8] * m[3] * m[14] + m[12] * m[2] * m[11] - m[12] * m[3] * m[10];
        inv[9] = -m[0] * m[9] * m[15] + m[0] * m[11] * m[13] + m[8] * m[1] * m[15] - m[8] * m[3] * m[13] - m[12] * m[1] * m[11] + m[12] * m[3] * m[9];
        inv[13] = m[0] * m[9] * m[14] - m[0] * m[10] * m[13] - m[8] * m[1] * m[14] + m[8] * m[2] * m[13] + m[12] * m[1] * m[10] - m[12] * m[2] * m[9];
        inv[2] = m[1] * m[6] * m[15] - m[1] * m[7] * m[14] - m[5] * m[2] * m[15] + m[5] * m[3] * m[14] + m[13] * m[2] * m[7] - m[13] * m[3] * m[6];
        inv[6] = -m[0] * m[6] * m[15] + m[0] * m[7] * m[14] + m[4] * m[2] * m[15] - m[4] * m[3] * m[14] - m[12] * m[2] * m[7] + m[12] * m[3] * m[6];
        inv[10] = m[0] * m[5] * m[15] - m[0] * m[7] * m[13] - m[4] * m[1] * m[15] + m[4] * m[3] * m[13] + m[12] * m[1] * m[7] - m[12] * m[3] * m[5];
        inv[14] = -m[0] * m[5] * m[14] + m[0] * m[6] * m[13] + m[4] * m[1] * m[14] - m[4] * m[2] * m[13] - m[12] * m[1] * m[6] + m[12] * m[2] * m[5];
        inv[3] = -m[1] * m[6] * m[11] + m[1] * m[7] * m[10] + m[5] * m[2] * m[11] - m[5] * m[3] * m[10] - m[9] * m[2] * m[7] + m[9] * m[3] * m[6];
        inv[7] = m[0] * m[6] * m[11] - m[0] * m[7] * m[10] - m[4] * m[2] * m[11] + m[4] * m[3] * m[10] + m[8] * m[2] * m[7] - m[8] * m[3] * m[6];
        inv[11] = -m[0] * m[5] * m[11] + m[0] * m[7] * m[9] + m[4] * m[1] * m[11] - m[4] * m[3] * m[9] - m[8] * m[1] * m[7] + m[8] * m[3] * m[5];
        inv[15] = m[0] * m[5] * m[10] - m[0] * m[6] * m[9] - m[4] * m[1] * m[10] + m[4] * m[2] * m[9] + m[8] * m[1] * m[6] - m[8] * m[2] * m[5];
        double det = m[0] * inv[0] + m[1] * inv[4] + m[2] * inv[8] + m[3] * inv[12];
        if (Math.abs(det) < 1e-300) return identity();
        for (int i = 0; i < 16; i++) inv[i] /= det;
        return inv;
    }

    private double[] current() {
        return switch (matrixMode) {
            case GL_PROJECTION -> projection;
            case GL_TEXTURE -> textureMatrix[activeUnit];
            default -> modelView;
        };
    }

    private void setCurrent(double[] m) {
        switch (matrixMode) {
            case GL_PROJECTION -> projection = m;
            case GL_TEXTURE -> textureMatrix[activeUnit] = m;
            default -> modelView = m;
        }
    }

    void matrixMode(int mode) {
        matrixMode = mode == GL_PROJECTION || mode == GL_TEXTURE ? mode : GL_MODELVIEW;
    }

    void loadIdentity() {
        setCurrent(identity());
    }

    void loadMatrix(double[] m) {
        setCurrent(m.clone());
    }

    void multMatrix(double[] m) {
        setCurrent(mul(current(), m));
    }

    void pushMatrix() {
        stack().push(current().clone());
    }

    void popMatrix() {
        ArrayDeque<double[]> s = stack();
        if (!s.isEmpty()) setCurrent(s.pop());
    }

    private ArrayDeque<double[]> stack() {
        return switch (matrixMode) {
            case GL_PROJECTION -> projectionStack;
            case GL_TEXTURE -> textureStacks.get(activeUnit);
            default -> modelViewStack;
        };
    }

    void translate(double x, double y, double z) {
        double[] t = identity();
        t[12] = x;
        t[13] = y;
        t[14] = z;
        multMatrix(t);
    }

    void scale(double x, double y, double z) {
        double[] t = identity();
        t[0] = x;
        t[5] = y;
        t[10] = z;
        multMatrix(t);
    }

    void rotate(double degrees, double x, double y, double z) {
        double len = Math.sqrt(x * x + y * y + z * z);
        if (len == 0) return;
        x /= len;
        y /= len;
        z /= len;
        double a = Math.toRadians(degrees), c = Math.cos(a), s = Math.sin(a), ic = 1 - c;
        double[] r = identity();
        r[0] = x * x * ic + c;
        r[1] = y * x * ic + z * s;
        r[2] = x * z * ic - y * s;
        r[4] = x * y * ic - z * s;
        r[5] = y * y * ic + c;
        r[6] = y * z * ic + x * s;
        r[8] = x * z * ic + y * s;
        r[9] = y * z * ic - x * s;
        r[10] = z * z * ic + c;
        multMatrix(r);
    }

    void ortho(double l, double r, double b, double t, double n, double f) {
        double[] m = identity();
        m[0] = 2 / (r - l);
        m[5] = 2 / (t - b);
        m[10] = -2 / (f - n);
        m[12] = -(r + l) / (r - l);
        m[13] = -(t + b) / (t - b);
        m[14] = -(f + n) / (f - n);
        multMatrix(m);
    }

    void frustum(double l, double r, double b, double t, double n, double f) {
        double[] m = new double[16];
        m[0] = 2 * n / (r - l);
        m[5] = 2 * n / (t - b);
        m[8] = (r + l) / (r - l);
        m[9] = (t + b) / (t - b);
        m[10] = -(f + n) / (f - n);
        m[11] = -1;
        m[14] = -2 * f * n / (f - n);
        multMatrix(m);
    }

    // ---------------------------------------------------------------- texture state

    void activeTexture(int unit) {
        activeUnit = Math.max(0, Math.min(UNITS - 1, unit >= GL_TEXTURE0 ? unit - GL_TEXTURE0 : unit));
    }

    void bindTexture(Tex t) {
        bound[activeUnit] = t;
    }

    void texParameter(int pname, double value) {
        Tex t = bound[activeUnit];
        if (t == null) return;
        int v = (int) value;
        switch (pname) {
            case GL_TEXTURE_MIN_FILTER -> t.minFilter = v;
            case GL_TEXTURE_MAG_FILTER -> t.magFilter = v;
            case GL_TEXTURE_WRAP_S -> t.wrapS = v;
            case GL_TEXTURE_WRAP_T -> t.wrapT = v;
            default -> {
            }
        }
    }

    void texGenMode(int coord, int mode) {
        int i = coord - GL_S;
        if (i >= 0 && i < 4) texGenMode[activeUnit][i] = mode;
    }

    /** glTexGen planes; an eye plane is multiplied by the inverse of the model-view matrix current now, as GL specifies. */
    void texGenPlane(int coord, int pname, double[] p) {
        int i = coord - GL_S;
        if (i < 0 || i > 3 || p.length < 4) return;
        if (pname == GL_OBJECT_PLANE) {
            objectPlane[activeUnit][i] = p.clone();
        } else if (pname == GL_EYE_PLANE) {
            double[] inv = invert(modelView);
            double[] e = new double[4];
            for (int j = 0; j < 4; j++) {
                double s = 0;
                for (int k = 0; k < 4; k++) s += p[k] * inv[j * 4 + k];
                e[j] = s;
            }
            eyePlane[activeUnit][i] = e;
        }
    }

    // ---------------------------------------------------------------- blending, depth, misc state

    void blendFunc(int sRgb, int dRgb, int sA, int dA) {
        srcRgb = sRgb;
        dstRgb = dRgb;
        srcAlpha = sA;
        dstAlpha = dA;
    }

    void blendEquation(int rgb, int alpha) {
        eqRgb = rgb;
        eqAlpha = alpha;
    }

    void fogParam(int pname, float[] v) {
        switch (pname) {
            case GL_FOG_MODE -> fogMode = (int) v[0];
            case GL_FOG_DENSITY -> fogDensity = v[0];
            case GL_FOG_START -> fogStart = v[0];
            case GL_FOG_END -> fogEnd = v[0];
            case GL_FOG_COLOR -> {
                if (v.length >= 4) fogColor = new float[] {clamp(v[0]), clamp(v[1]), clamp(v[2]), clamp(v[3])};
            }
            default -> {
            }
        }
    }

    void clear(int mask) {
        Target t = target;
        int x0 = 0, y0 = 0, x1 = t.w, y1 = t.h;
        if (scissorTest) {
            x0 = Math.max(0, scissor[0]);
            y0 = Math.max(0, scissor[1]);
            x1 = Math.min(t.w, scissor[0] + scissor[2]);
            y1 = Math.min(t.h, scissor[1] + scissor[3]);
        }
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int i = y * t.w + x;
                if ((mask & GL_COLOR_BUFFER_BIT) != 0) {
                    for (int k = 0; k < 4; k++) if (colorMask[k]) t.c[i * 4 + k] = q8(clearColor[k]);
                }
                if ((mask & GL_DEPTH_BUFFER_BIT) != 0 && t.d != null && depthMask) t.d[i] = (float) Math.max(0, Math.min(1, clearDepth));
            }
        }
    }

    // ---------------------------------------------------------------- attribute stack

    private static final int GL_CURRENT_BIT = 0x1, GL_POLYGON_BIT = 0x8, GL_LIGHTING_BIT = 0x40, GL_FOG_BIT = 0x80, GL_DEPTH_BIT = 0x100,
            GL_VIEWPORT_BIT = 0x800, GL_TRANSFORM_BIT = 0x1000, GL_ENABLE_BIT = 0x2000, GL_COLOR_BIT = 0x4000, GL_SCISSOR_BIT = 0x80000,
            GL_TEXTURE_BIT = 0x40000;

    private record Saved(int mask, float[] color, float[] texCoord, boolean[] enables, boolean[] texture2d, boolean[][] texGen, int srcRgb,
            int dstRgb, int srcAlpha, int dstAlpha, int eqRgb, int eqAlpha, float[] blendColor, int alphaFunc, float alphaRef, int depthFunc,
            boolean depthMask, double clearDepth, boolean[] colorMask, float[] clearColor, int cullFace, int frontFace, int shadeModel,
            int polygonMode, int fogMode, float fogDensity, float fogStart, float fogEnd, float[] fogColor, int[] viewport, int[] scissor,
            int matrixMode, Tex[] bound, int[][] texGenMode, double[][][] objectPlane, double[][][] eyePlane, int texEnvMode, int activeUnit) {}

    void pushAttrib(int mask) {
        boolean[] en = {blend, alphaTest, depthTest, cull, fog, lighting, scissorTest, stencilTest, logicOp, lineStipple};
        boolean[][] tg = new boolean[UNITS][];
        int[][] tgm = new int[UNITS][];
        double[][][] op = new double[UNITS][4][], ep = new double[UNITS][4][];
        for (int u = 0; u < UNITS; u++) {
            tg[u] = texGen[u].clone();
            tgm[u] = texGenMode[u].clone();
            for (int i = 0; i < 4; i++) {
                op[u][i] = objectPlane[u][i].clone();
                ep[u][i] = eyePlane[u][i].clone();
            }
        }
        attribs.push(new Saved(mask, color.clone(), texCoord.clone(), en, texture2d.clone(), tg, srcRgb, dstRgb, srcAlpha, dstAlpha, eqRgb,
                eqAlpha, blendColor.clone(), alphaFunc, alphaRef, depthFunc, depthMask, clearDepth, colorMask.clone(), clearColor.clone(),
                cullFace, frontFace, shadeModel, polygonMode, fogMode, fogDensity, fogStart, fogEnd, fogColor.clone(), viewport.clone(),
                scissor.clone(), matrixMode, bound.clone(), tgm, op, ep, texEnvMode, activeUnit));
    }

    void popAttrib() {
        Saved s = attribs.poll();
        if (s == null) return;
        int m = s.mask();
        if ((m & GL_CURRENT_BIT) != 0) {
            color = s.color().clone();
            texCoord = s.texCoord().clone();
        }
        boolean[] en = s.enables();
        if ((m & GL_ENABLE_BIT) != 0) {
            blend = en[0];
            alphaTest = en[1];
            depthTest = en[2];
            cull = en[3];
            fog = en[4];
            lighting = en[5];
            scissorTest = en[6];
            stencilTest = en[7];
            logicOp = en[8];
            lineStipple = en[9];
            System.arraycopy(s.texture2d(), 0, texture2d, 0, UNITS);
            for (int u = 0; u < UNITS; u++) texGen[u] = s.texGen()[u].clone();
        }
        if ((m & GL_COLOR_BIT) != 0) {
            alphaTest = en[1];
            alphaFunc = s.alphaFunc();
            alphaRef = s.alphaRef();
            blend = en[0];
            srcRgb = s.srcRgb();
            dstRgb = s.dstRgb();
            srcAlpha = s.srcAlpha();
            dstAlpha = s.dstAlpha();
            eqRgb = s.eqRgb();
            eqAlpha = s.eqAlpha();
            blendColor = s.blendColor().clone();
            System.arraycopy(s.colorMask(), 0, colorMask, 0, 4);
            clearColor = s.clearColor().clone();
            logicOp = en[8];
        }
        if ((m & GL_DEPTH_BIT) != 0) {
            depthTest = en[2];
            depthFunc = s.depthFunc();
            depthMask = s.depthMask();
            clearDepth = s.clearDepth();
        }
        if ((m & GL_POLYGON_BIT) != 0) {
            cull = en[3];
            cullFace = s.cullFace();
            frontFace = s.frontFace();
            polygonMode = s.polygonMode();
        }
        if ((m & GL_LIGHTING_BIT) != 0) {
            lighting = en[5];
            shadeModel = s.shadeModel();
        }
        if ((m & GL_FOG_BIT) != 0) {
            fog = en[4];
            fogMode = s.fogMode();
            fogDensity = s.fogDensity();
            fogStart = s.fogStart();
            fogEnd = s.fogEnd();
            fogColor = s.fogColor().clone();
        }
        if ((m & GL_VIEWPORT_BIT) != 0) viewport = s.viewport().clone();
        if ((m & GL_SCISSOR_BIT) != 0) {
            scissorTest = en[6];
            scissor = s.scissor().clone();
        }
        if ((m & GL_TRANSFORM_BIT) != 0) matrixMode = s.matrixMode();
        if ((m & GL_TEXTURE_BIT) != 0) {
            System.arraycopy(s.bound(), 0, bound, 0, UNITS);
            System.arraycopy(s.texture2d(), 0, texture2d, 0, UNITS);
            for (int u = 0; u < UNITS; u++) {
                texGen[u] = s.texGen()[u].clone();
                texGenMode[u] = s.texGenMode()[u].clone();
                for (int i = 0; i < 4; i++) {
                    objectPlane[u][i] = s.objectPlane()[u][i].clone();
                    eyePlane[u][i] = s.eyePlane()[u][i].clone();
                }
            }
            texEnvMode = s.texEnvMode();
            activeUnit = s.activeUnit();
        }
    }

    // ---------------------------------------------------------------- immediate mode

    void begin(int mode) {
        beginMode = mode;
        immPos.clear();
        immColor.clear();
        immUv.clear();
    }

    void vertex(double x, double y, double z) {
        if (beginMode < 0) return;
        immPos.add(new double[] {x, y, z});
        immColor.add(color.clone());
        immUv.add(new float[] {texCoord[0], texCoord[1]});
    }

    void end() {
        if (beginMode < 0) return;
        int n = immPos.size();
        double[] p = new double[n * 3];
        float[] c = new float[n * 4], uv = new float[n * 2];
        for (int i = 0; i < n; i++) {
            System.arraycopy(immPos.get(i), 0, p, i * 3, 3);
            System.arraycopy(immColor.get(i), 0, c, i * 4, 4);
            System.arraycopy(immUv.get(i), 0, uv, i * 2, 2);
        }
        int mode = beginMode;
        beginMode = -1;
        draw(new Draw(mode, p, c, uv));
    }

    boolean inBegin() {
        return beginMode >= 0;
    }

    // ---------------------------------------------------------------- drawing

    /** Per-vertex data after vertex processing: clip position, colour, texture coordinates (s, t, r, q of unit 0) and the fog distance. */
    private static final class V {
        double x, y, z, w;
        double r, g, b, a;
        double s, t, p, q;
        double fog;
        // window coordinates
        double wx, wy, wz, iw;

        V copy() {
            V v = new V();
            v.x = x;
            v.y = y;
            v.z = z;
            v.w = w;
            v.r = r;
            v.g = g;
            v.b = b;
            v.a = a;
            v.s = s;
            v.t = t;
            v.p = p;
            v.q = q;
            v.fog = fog;
            return v;
        }

        static V lerp(V a, V b, double f) {
            V v = new V();
            v.x = a.x + (b.x - a.x) * f;
            v.y = a.y + (b.y - a.y) * f;
            v.z = a.z + (b.z - a.z) * f;
            v.w = a.w + (b.w - a.w) * f;
            v.r = a.r + (b.r - a.r) * f;
            v.g = a.g + (b.g - a.g) * f;
            v.b = a.b + (b.b - a.b) * f;
            v.a = a.a + (b.a - a.a) * f;
            v.s = a.s + (b.s - a.s) * f;
            v.t = a.t + (b.t - a.t) * f;
            v.p = a.p + (b.p - a.p) * f;
            v.q = a.q + (b.q - a.q) * f;
            v.fog = a.fog + (b.fog - a.fog) * f;
            return v;
        }
    }

    void draw(Draw d) {
        int n = d.count();
        if (n == 0) return;
        if (lighting) unsupported.add("GL_LIGHTING enabled while drawing");
        if (stencilTest) unsupported.add("stencil test");
        if (logicOp) unsupported.add("colour logic op");
        if (program) unsupported.add("a GLSL program bound");
        if (polygonMode != GL_FILL) unsupported.add("glPolygonMode other than GL_FILL");
        for (boolean c : clipPlanes) if (c) unsupported.add("user clip planes");
        // a modelled program reads unit 0's coordinates whatever GL_TEXTURE_2D says (the fixed-function switch does not reach a program)
        boolean textured = shader != null || texture2d[0] && bound[0] != null;
        if (textured && texEnvMode != GL_MODULATE) unsupported.add("texture environment mode 0x" + Integer.toHexString(texEnvMode));
        for (int i = 0; i < 4; i++) if (textured && texGen[0][i] && texGenMode[0][i] == GL_SPHERE_MAP) unsupported.add("sphere map texgen");
        V[] vs = new V[n];
        for (int i = 0; i < n; i++) vs[i] = process(d, i, textured);
        int mode = d.mode();
        switch (mode) {
            case GL_POINTS -> notes.add("points are not drawn by the reference");
            case GL_LINES -> {
                for (int i = 0; i + 1 < n; i += 2) line(vs[i], vs[i + 1], textured);
            }
            case GL_LINE_STRIP, GL_LINE_LOOP -> {
                for (int i = 0; i + 1 < n; i++) line(vs[i], vs[i + 1], textured);
                if (mode == GL_LINE_LOOP && n > 2) line(vs[n - 1], vs[0], textured);
            }
            case GL_TRIANGLES -> {
                for (int i = 0; i + 2 < n; i += 3) triangle(vs[i], vs[i + 1], vs[i + 2], vs[i + 2], textured);
            }
            case GL_TRIANGLE_STRIP -> {
                for (int i = 0; i + 2 < n; i++) {
                    if ((i & 1) == 0) triangle(vs[i], vs[i + 1], vs[i + 2], vs[i + 2], textured);
                    else triangle(vs[i + 1], vs[i], vs[i + 2], vs[i + 2], textured);
                }
            }
            case GL_TRIANGLE_FAN -> {
                for (int i = 1; i + 1 < n; i++) triangle(vs[0], vs[i], vs[i + 1], vs[i + 1], textured);
            }
            case GL_POLYGON -> {
                for (int i = 1; i + 1 < n; i++) triangle(vs[0], vs[i], vs[i + 1], vs[0], textured);
            }
            case GL_QUADS -> {
                for (int i = 0; i + 3 < n; i += 4) polygon(new V[] {vs[i], vs[i + 1], vs[i + 2], vs[i + 3]}, vs[i + 3], textured);
            }
            case GL_QUAD_STRIP -> {
                for (int i = 0; i + 3 < n; i += 2) polygon(new V[] {vs[i], vs[i + 1], vs[i + 3], vs[i + 2]}, vs[i + 3], textured);
            }
            default -> unsupported.add("primitive mode " + mode);
        }
    }

    private V process(Draw d, int i, boolean textured) {
        double ox = d.pos()[i * 3], oy = d.pos()[i * 3 + 1], oz = d.pos()[i * 3 + 2];
        double[] eye = transform(modelView, ox, oy, oz, 1);
        double[] clip = transform(projection, eye[0], eye[1], eye[2], eye[3]);
        V v = new V();
        v.x = clip[0];
        v.y = clip[1];
        v.z = clip[2];
        v.w = clip[3];
        float[] c = d.color() != null ? Arrays.copyOfRange(d.color(), i * 4, i * 4 + 4) : color;
        v.r = clamp(c[0]);
        v.g = clamp(c[1]);
        v.b = clamp(c[2]);
        v.a = clamp(c[3]);
        double[] tc = {d.uv() != null ? d.uv()[i * 2] : texCoord[0], d.uv() != null ? d.uv()[i * 2 + 1] : texCoord[1],
                d.uv() != null ? 0 : texCoord[2], d.uv() != null ? 1 : texCoord[3]};
        if (textured) {
            for (int k = 0; k < 4; k++) {
                if (!texGen[0][k] || shader != null) continue; // a program reads gl_MultiTexCoord0, texgen is the fixed-function vertex stage's
                int m = texGenMode[0][k];
                if (m == GL_OBJECT_LINEAR) {
                    double[] p = objectPlane[0][k];
                    tc[k] = p[0] * ox + p[1] * oy + p[2] * oz + p[3];
                } else if (m == GL_EYE_LINEAR) {
                    double[] p = eyePlane[0][k];
                    tc[k] = p[0] * eye[0] + p[1] * eye[1] + p[2] * eye[2] + p[3] * eye[3];
                }
            }
            double[] t = transform(textureMatrix[0], tc[0], tc[1], tc[2], tc[3]);
            v.s = t[0];
            v.t = t[1];
            v.p = t[2];
            v.q = t[3];
        } else {
            v.q = 1;
        }
        v.fog = Math.abs(eye[3] != 0 ? eye[2] / eye[3] : eye[2]);
        return v;
    }

    private void triangle(V a, V b, V c, V provoking, boolean textured) {
        polygon(new V[] {a, b, c}, provoking, textured);
    }

    /** A convex polygon: clipped against the view volume, culled by its window-space winding, then rasterized as a fan. */
    private void polygon(V[] in, V provoking, boolean textured) {
        primitives++;
        List<V> poly = new ArrayList<>(List.of(in));
        for (int plane = 0; plane < 6 && !poly.isEmpty(); plane++) poly = clip(poly, plane);
        if (poly.size() < 3) return;
        for (V v : poly) toWindow(v);
        double area = 0;
        for (int i = 0; i < poly.size(); i++) {
            V p = poly.get(i), q = poly.get((i + 1) % poly.size());
            area += p.wx * q.wy - q.wx * p.wy;
        }
        if (area == 0) return;
        boolean front = (area > 0) == (frontFace == GL_CCW);
        if (cull && (cullFace == GL_FRONT_AND_BACK || cullFace == GL_FRONT && front || cullFace == GL_BACK && !front)) return;
        double[] flat = shadeModel == GL_FLAT ? new double[] {provoking.r, provoking.g, provoking.b, provoking.a} : null;
        Tex tex = textured ? bound[0] : null;
        boolean minified = false;
        if (tex != null) {
            double texArea = 0, scrArea = Math.abs(area) / 2;
            for (int i = 1; i + 1 < poly.size(); i++) {
                V p0 = poly.get(0), p1 = poly.get(i), p2 = poly.get(i + 1);
                double s0 = p0.s / nz(p0.q), t0 = p0.t / nz(p0.q), s1 = p1.s / nz(p1.q), t1 = p1.t / nz(p1.q), s2 = p2.s / nz(p2.q), t2 = p2.t / nz(p2.q);
                texArea += Math.abs((s1 - s0) * (t2 - t0) - (s2 - s0) * (t1 - t0)) / 2 * tex.w * tex.h;
            }
            minified = scrArea > 0 && texArea > scrArea * 1.01;
        }
        for (int i = 1; i + 1 < poly.size(); i++) raster(poly.get(0), poly.get(i), poly.get(i + 1), flat, tex, minified);
    }

    private static double nz(double q) {
        return Math.abs(q) < 1e-12 ? 1 : q;
    }

    private static List<V> clip(List<V> poly, int plane) {
        List<V> out = new ArrayList<>(poly.size() + 2);
        for (int i = 0; i < poly.size(); i++) {
            V cur = poly.get(i), next = poly.get((i + 1) % poly.size());
            double dc = dist(cur, plane), dn = dist(next, plane);
            if (dc >= 0) out.add(cur);
            if (dc >= 0 != dn >= 0) out.add(V.lerp(cur, next, dc / (dc - dn)));
        }
        return out;
    }

    private static double dist(V v, int plane) {
        return switch (plane) {
            case 0 -> v.w + v.x;
            case 1 -> v.w - v.x;
            case 2 -> v.w + v.y;
            case 3 -> v.w - v.y;
            case 4 -> v.w + v.z;
            default -> v.w - v.z;
        };
    }

    private void toWindow(V v) {
        double iw = 1.0 / v.w;
        v.iw = iw;
        v.wx = viewport[0] + (v.x * iw + 1) * 0.5 * viewport[2];
        v.wy = viewport[1] + (v.y * iw + 1) * 0.5 * viewport[3];
        v.wz = (v.z * iw + 1) * 0.5;
    }

    private void raster(V a, V b, V c, double[] flat, Tex tex, boolean minified) {
        Target t = target;
        double area = edge(a.wx, a.wy, b.wx, b.wy, c.wx, c.wy);
        if (area == 0) return;
        if (area < 0) {
            V tmp = b;
            b = c;
            c = tmp;
            area = -area;
        }
        int minX = (int) Math.max(0, Math.floor(Math.min(a.wx, Math.min(b.wx, c.wx))));
        int maxX = (int) Math.min(t.w - 1, Math.ceil(Math.max(a.wx, Math.max(b.wx, c.wx))));
        int minY = (int) Math.max(0, Math.floor(Math.min(a.wy, Math.min(b.wy, c.wy))));
        int maxY = (int) Math.min(t.h - 1, Math.ceil(Math.max(a.wy, Math.max(b.wy, c.wy))));
        if (scissorTest) {
            minX = Math.max(minX, scissor[0]);
            minY = Math.max(minY, scissor[1]);
            maxX = Math.min(maxX, scissor[0] + scissor[2] - 1);
            maxY = Math.min(maxY, scissor[1] + scissor[3] - 1);
        }
        for (int py = minY; py <= maxY; py++) {
            double cy = py + 0.5;
            for (int px = minX; px <= maxX; px++) {
                double cx = px + 0.5;
                double e0 = edge(b.wx, b.wy, c.wx, c.wy, cx, cy), e1 = edge(c.wx, c.wy, a.wx, a.wy, cx, cy), e2 = edge(a.wx, a.wy, b.wx, b.wy, cx, cy);
                if (!inside(e0, b, c) || !inside(e1, c, a) || !inside(e2, a, b)) continue;
                double l0 = e0 / area, l1 = e1 / area, l2 = e2 / area;
                // a triangle at one depth has that depth exactly (the weighted sum of three equal depths is not, in floating point)
                double z = a.wz == b.wz && b.wz == c.wz ? a.wz : l0 * a.wz + l1 * b.wz + l2 * c.wz;
                double pw = l0 * a.iw + l1 * b.iw + l2 * c.iw;
                double k0 = l0 * a.iw / pw, k1 = l1 * b.iw / pw, k2 = l2 * c.iw / pw;
                double r, g, bb, al;
                if (flat != null) {
                    r = flat[0];
                    g = flat[1];
                    bb = flat[2];
                    al = flat[3];
                } else {
                    r = k0 * a.r + k1 * b.r + k2 * c.r;
                    g = k0 * a.g + k1 * b.g + k2 * c.g;
                    bb = k0 * a.b + k1 * b.b + k2 * c.b;
                    al = k0 * a.a + k1 * b.a + k2 * c.a;
                }
                double fogDist = k0 * a.fog + k1 * b.fog + k2 * c.fog;
                double s = 0, tt = 0;
                if (tex != null || shader != null) {
                    double q = k0 * a.q + k1 * b.q + k2 * c.q;
                    s = (k0 * a.s + k1 * b.s + k2 * c.s) / nz(q);
                    tt = (k0 * a.t + k1 * b.t + k2 * c.t) / nz(q);
                }
                fragment(px, py, z, r, g, bb, al, tex, s, tt, minified, fogDist);
            }
        }
    }

    private static double edge(double ax, double ay, double bx, double by, double px, double py) {
        return (bx - ax) * (py - ay) - (by - ay) * (px - ax);
    }

    /** Pixel-centre inclusion with a tie rule (an edge shared by two triangles fills its pixels once). */
    private static boolean inside(double e, V from, V to) {
        if (e > 0) return true;
        if (e < 0) return false;
        double dy = to.wy - from.wy, dx = to.wx - from.wx;
        return dy < 0 || dy == 0 && dx > 0;
    }

    private void line(V a0, V b0, boolean textured) {
        primitives++;
        // clip the segment parametrically against the six planes
        double t0 = 0, t1 = 1;
        for (int p = 0; p < 6; p++) {
            double da = dist(a0, p), db = dist(b0, p);
            if (da < 0 && db < 0) return;
            if (da < 0) t0 = Math.max(t0, da / (da - db));
            else if (db < 0) t1 = Math.min(t1, da / (da - db));
        }
        if (t0 > t1) return;
        V a = V.lerp(a0, b0, t0), b = V.lerp(a0, b0, t1);
        toWindow(a);
        toWindow(b);
        double dx = b.wx - a.wx, dy = b.wy - a.wy;
        int steps = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)));
        if (steps == 0) return;
        Tex tex = textured ? bound[0] : null;
        int width = Math.max(1, Math.round(lineWidth));
        boolean xMajor = Math.abs(dx) >= Math.abs(dy);
        for (int i = 0; i < steps; i++) {
            double f = (i + 0.5) / steps;
            double x = a.wx + dx * f, y = a.wy + dy * f, z = a.wz + (b.wz - a.wz) * f;
            V v = V.lerp(a, b, f);
            double s = 0, tt = 0;
            if (tex != null || shader != null) {
                s = v.s / nz(v.q);
                tt = v.t / nz(v.q);
            }
            for (int k = 0; k < width; k++) {
                int off = k - (width - 1) / 2;
                int px = (int) Math.floor(x) + (xMajor ? 0 : off), py = (int) Math.floor(y) + (xMajor ? off : 0);
                if (px < 0 || py < 0 || px >= target.w || py >= target.h) continue;
                if (scissorTest && (px < scissor[0] || py < scissor[1] || px >= scissor[0] + scissor[2] || py >= scissor[1] + scissor[3])) continue;
                fragment(px, py, z, v.r, v.g, v.b, v.a, tex, s, tt, false, v.fog);
            }
        }
    }

    // ---------------------------------------------------------------- per fragment

    private final double[] texel = new double[4];

    private void fragment(int px, int py, double z, double r, double g, double b, double a, Tex tex, double s, double t, boolean minified, double fogDist) {
        Target tg = target;
        if (shader != null) {
            // the program's fragment stage replaces texturing and fog
            double[] o = shader.shade(this, s, t, r, g, b, a);
            r = o[0];
            g = o[1];
            b = o[2];
            a = o[3];
        } else if (tex != null) {
            sample(tex, s, t, minified ? tex.minFilter : tex.magFilter);
            r *= texel[0];
            g *= texel[1];
            b *= texel[2];
            a *= texel[3];
        }
        if (fog && shader == null) {
            double f = switch (fogMode) {
                case GL_LINEAR -> fogEnd == fogStart ? 1 : (fogEnd - fogDist) / (fogEnd - fogStart);
                case GL_EXP2 -> Math.exp(-Math.pow(fogDensity * fogDist, 2));
                default -> Math.exp(-fogDensity * fogDist);
            };
            f = Math.max(0, Math.min(1, f));
            r = f * r + (1 - f) * fogColor[0];
            g = f * g + (1 - f) * fogColor[1];
            b = f * b + (1 - f) * fogColor[2];
        }
        if (alphaTest && !compare(alphaFunc, a, Math.max(0, Math.min(1, alphaRef)))) return;
        int i = py * tg.w + px;
        if (depthTest && tg.d != null) {
            // stored as a 24 bit depth buffer stores it: two surfaces a rounding error apart compare equal, as on the GPU
            float zc = (float) (Math.rint(Math.max(0, Math.min(1, z)) * 0xFFFFFF) / 0xFFFFFF);
            if (!compare(depthFunc, zc, tg.d[i])) return;
            if (depthMask) tg.d[i] = zc;
        }
        fragments++;
        double sr = clamp(r), sg = clamp(g), sb = clamp(b), sa = clamp(a);
        double dr = tg.c[i * 4], dg = tg.c[i * 4 + 1], db = tg.c[i * 4 + 2], da = tg.c[i * 4 + 3];
        double or = sr, og = sg, ob = sb, oa = sa;
        if (blend) {
            or = blendChannel(eqRgb, sr, dr, factor(srcRgb, 0, sr, sg, sb, sa, dr, dg, db, da), factor(dstRgb, 0, sr, sg, sb, sa, dr, dg, db, da));
            og = blendChannel(eqRgb, sg, dg, factor(srcRgb, 1, sr, sg, sb, sa, dr, dg, db, da), factor(dstRgb, 1, sr, sg, sb, sa, dr, dg, db, da));
            ob = blendChannel(eqRgb, sb, db, factor(srcRgb, 2, sr, sg, sb, sa, dr, dg, db, da), factor(dstRgb, 2, sr, sg, sb, sa, dr, dg, db, da));
            oa = blendChannel(eqAlpha, sa, da, factor(srcAlpha, 3, sr, sg, sb, sa, dr, dg, db, da), factor(dstAlpha, 3, sr, sg, sb, sa, dr, dg, db, da));
        }
        if (colorMask[0]) tg.c[i * 4] = q8(or);
        if (colorMask[1]) tg.c[i * 4 + 1] = q8(og);
        if (colorMask[2]) tg.c[i * 4 + 2] = q8(ob);
        if (colorMask[3]) tg.c[i * 4 + 3] = q8(oa);
    }

    private static double blendChannel(int eq, double s, double d, double sf, double df) {
        double v = switch (eq) {
            case GL_FUNC_SUBTRACT -> s * sf - d * df;
            case GL_FUNC_REVERSE_SUBTRACT -> d * df - s * sf;
            case GL_MIN -> Math.min(s, d);
            case GL_MAX -> Math.max(s, d);
            default -> s * sf + d * df;
        };
        return Math.max(0, Math.min(1, v));
    }

    /** Blend factor for channel {@code ch} (0..2 colour, 3 alpha). */
    private double factor(int f, int ch, double sr, double sg, double sb, double sa, double dr, double dg, double db, double da) {
        double sc = ch == 0 ? sr : ch == 1 ? sg : ch == 2 ? sb : sa;
        double dc = ch == 0 ? dr : ch == 1 ? dg : ch == 2 ? db : da;
        double cc = blendColor[ch];
        return switch (f) {
            case GL_ZERO -> 0;
            case GL_ONE -> 1;
            case GL_SRC_COLOR -> sc;
            case GL_ONE_MINUS_SRC_COLOR -> 1 - sc;
            case GL_SRC_ALPHA -> sa;
            case GL_ONE_MINUS_SRC_ALPHA -> 1 - sa;
            case GL_DST_ALPHA -> da;
            case GL_ONE_MINUS_DST_ALPHA -> 1 - da;
            case GL_DST_COLOR -> dc;
            case GL_ONE_MINUS_DST_COLOR -> 1 - dc;
            case GL_SRC_ALPHA_SATURATE -> ch == 3 ? 1 : Math.min(sa, 1 - da);
            case GL_CONSTANT_COLOR -> cc;
            case GL_ONE_MINUS_CONSTANT_COLOR -> 1 - cc;
            case GL_CONSTANT_ALPHA -> blendColor[3];
            case GL_ONE_MINUS_CONSTANT_ALPHA -> 1 - blendColor[3];
            default -> {
                unsupported.add("blend factor 0x" + Integer.toHexString(f));
                yield 1;
            }
        };
    }

    private static boolean compare(int func, double v, double ref) {
        return switch (func) {
            case GL_NEVER -> false;
            case GL_LESS -> v < ref;
            case GL_EQUAL -> v == ref;
            case GL_LEQUAL -> v <= ref;
            case GL_GREATER -> v > ref;
            case GL_NOTEQUAL -> v != ref;
            case GL_GEQUAL -> v >= ref;
            default -> true;
        };
    }

    private void sample(Tex tex, double s, double t, int filter) {
        boolean linear = filter == GL_LINEAR || filter == 0x2701 || filter == 0x2703; // GL_LINEAR, LINEAR_MIPMAP_NEAREST, LINEAR_MIPMAP_LINEAR
        if (!linear) {
            int x = wrap((int) Math.floor(s * tex.w), tex.w, tex.wrapS), y = wrap((int) Math.floor(t * tex.h), tex.h, tex.wrapT);
            texelAt(tex, x, y, texel);
            return;
        }
        double u = s * tex.w - 0.5, v = t * tex.h - 0.5;
        int x0 = (int) Math.floor(u), y0 = (int) Math.floor(v);
        double fx = u - x0, fy = v - y0;
        double[] c00 = new double[4], c10 = new double[4], c01 = new double[4], c11 = new double[4];
        texelAt(tex, wrap(x0, tex.w, tex.wrapS), wrap(y0, tex.h, tex.wrapT), c00);
        texelAt(tex, wrap(x0 + 1, tex.w, tex.wrapS), wrap(y0, tex.h, tex.wrapT), c10);
        texelAt(tex, wrap(x0, tex.w, tex.wrapS), wrap(y0 + 1, tex.h, tex.wrapT), c01);
        texelAt(tex, wrap(x0 + 1, tex.w, tex.wrapS), wrap(y0 + 1, tex.h, tex.wrapT), c11);
        for (int k = 0; k < 4; k++) texel[k] = (c00[k] * (1 - fx) + c10[k] * fx) * (1 - fy) + (c01[k] * (1 - fx) + c11[k] * fx) * fy;
    }

    private static void texelAt(Tex tex, int x, int y, double[] out) {
        int i = (y * tex.w + x) * 4;
        out[0] = tex.rgba[i];
        out[1] = tex.rgba[i + 1];
        out[2] = tex.rgba[i + 2];
        out[3] = tex.rgba[i + 3];
    }

    private static int wrap(int i, int n, int mode) {
        if (mode == GL_REPEAT) return Math.floorMod(i, n);
        if (mode == GL_MIRRORED_REPEAT) {
            int m = Math.floorMod(i, 2 * n);
            return m < n ? m : 2 * n - 1 - m;
        }
        return Math.max(0, Math.min(n - 1, i)); // GL_CLAMP (no border here) and GL_CLAMP_TO_EDGE
    }

    static float clamp(double v) {
        return (float) Math.max(0, Math.min(1, v));
    }

    /** Quantized to an 8-bit channel, as an RGBA8 buffer stores it. */
    static float q8(double v) {
        return Math.round(Math.max(0, Math.min(1, v)) * 255.0) / 255.0F;
    }
}
