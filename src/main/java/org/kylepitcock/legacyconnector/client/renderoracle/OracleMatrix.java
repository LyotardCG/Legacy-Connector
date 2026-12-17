package org.kylepitcock.legacyconnector.client.renderoracle;

import static org.kylepitcock.legacyconnector.client.renderoracle.OracleScenarios.*;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL14;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.VertexCompat;

/**
 * The render oracle's generated scenarios: every value of each piece of fixed-function state the emulation translates (blend factors and
 * equations, separate alpha factors, depth and alpha functions with their masks and references, fog modes and their degenerate parameters,
 * texture generation modes and coordinates, wrap modes against filters, every primitive mode against shading, culling and line width, colour
 * masks, scissor and viewport limits, colour and depth range limits, matrices, the attribute stack bit by bit, display lists by recorded state,
 * framebuffer variants), written once against {@link Leg} and run through both legacy paths: 1.7.10 ({@code GL11} and the Tessellator) and
 * 1.12.2 ({@code GlStateManager} and {@code BufferBuilder}). Then the 1.20.1 vertex adapters for every vertex format, primitive mode and
 * writing style against the 1.21.1 API. Scenario names: {@code <version>.m.<matrix>_<value>}.
 */
final class OracleMatrix {
    private OracleMatrix() {}

    private static final List<Frame> WORLD = List.of(Frame.WORLD), MODERN = List.of(Frame.MODERN);

    static final int ONE_MINUS_DST_ALPHA = 0x305, SRC_ALPHA_SATURATE = 0x308, CONSTANT_COLOR = 0x8001, ONE_MINUS_CONSTANT_COLOR = 0x8002,
            MIN = 0x8007, EXP2 = 0x0801, LINEAR_FILTER = 0x2601;

    private static final int[] FACTORS = {ZERO, ONE, SRC_COLOR, ONE_MINUS_SRC_COLOR, DST_COLOR, ONE_MINUS_DST_COLOR, SRC_ALPHA, ONE_MINUS_SRC_ALPHA,
            DST_ALPHA, ONE_MINUS_DST_ALPHA, CONSTANT_COLOR, ONE_MINUS_CONSTANT_COLOR, CONSTANT_ALPHA, ONE_MINUS_CONSTANT_ALPHA, SRC_ALPHA_SATURATE};
    private static final String[] FACTOR_NAMES = {"zero", "one", "src_color", "one_minus_src_color", "dst_color", "one_minus_dst_color", "src_alpha",
            "one_minus_src_alpha", "dst_alpha", "one_minus_dst_alpha", "constant_color", "one_minus_constant_color", "constant_alpha",
            "one_minus_constant_alpha", "src_alpha_saturate"};
    private static final int[] ALPHA_FACTORS = {ZERO, ONE, SRC_ALPHA, ONE_MINUS_SRC_ALPHA, DST_ALPHA, ONE_MINUS_DST_ALPHA, CONSTANT_ALPHA,
            ONE_MINUS_CONSTANT_ALPHA};
    private static final int[] EQUATIONS = {FUNC_ADD, FUNC_SUBTRACT, FUNC_REVERSE_SUBTRACT, MIN, MAX};
    private static final String[] EQUATION_NAMES = {"add", "subtract", "reverse_subtract", "min", "max"};
    private static final int[] FUNCS = {NEVER, LESS, EQUAL, LEQUAL, GREATER, NOTEQUAL, GEQUAL, ALWAYS};
    private static final String[] FUNC_NAMES = {"never", "less", "equal", "lequal", "greater", "notequal", "gequal", "always"};
    private static final int[] WRAPS = {REPEAT, CLAMP, CLAMP_TO_EDGE, MIRRORED_REPEAT};
    private static final int[] MODES = {LINES, LINE_STRIP, LINE_LOOP, TRIANGLES, TRIANGLE_STRIP, TRIANGLE_FAN, QUADS, QUAD_STRIP, POLYGON};
    private static final String[] MODE_NAMES = {"lines", "line_strip", "line_loop", "triangles", "triangle_strip", "triangle_fan", "quads",
            "quad_strip", "polygon"};

    /** The calls a matrix body needs, through one legacy path. */
    interface Leg {
        String tag();

        void prologue(Ctx c, float r, float g, float b);

        void quad(double x0, double y0, double x1, double y1, double z, float r, float g, float b, float a);

        /** A quad in the current colour. */
        void quadPos(double x0, double y0, double x1, double y1, double z);

        void quadUv(double x0, double y0, double x1, double y1, double z, double u0, double v0, double u1, double v1);

        /** Any primitive mode, a colour per vertex. */
        void prim(int mode, double[][] xy, float[][] rgba);

        void enable(int cap, boolean on);

        void blendFunc(int s, int d);

        void blendSeparate(int s, int d, int sa, int da);

        void blendEquation(int e);

        void depthFunc(int f);

        void depthMask(boolean m);

        void alphaFunc(int f, float ref);

        void colorMask(boolean r, boolean g, boolean b, boolean a);

        void cullFace(int f);

        void frontFace(int f);

        void fogMode(int m);

        void fogStart(float v);

        void fogEnd(float v);

        void fogDensity(float v);

        void fogColor(float r, float g, float b, float a);

        void texGenMode(int coord, int mode);

        void texGenPlane(int coord, int pname, float a, float b, float c, float d);

        void texGenEnable(int coord, boolean on);

        void bind(int texture);

        void texParam(int pname, int value);

        void color(float r, float g, float b, float a);

        void shade(int mode);

        void lineWidth(float w);

        void viewport(int x, int y, int w, int h);

        void scissor(int x, int y, int w, int h);

        void matrixMode(int m);

        void identity();

        void push();

        void pop();

        void translate(float x, float y, float z);

        void rotate(float angle, float x, float y, float z);

        void scale(float x, float y, float z);

        void mult(org.joml.Matrix4f m);

        void clearColor(float r, float g, float b, float a);

        void clear(int mask);

        Object fb(Ctx c);

        void fbClear(Object fb, float r, float g, float b, float a);

        void fbBind(Object fb);

        void fbUnbind(Object fb);

        void fbBindTexture(Object fb);

        void fbUnbindTexture(Object fb);

        void fbResize(Object fb, int w, int h);

        void fbRender(Object fb, int w, int h);
    }

    // ---------------------------------------------------------------- 1.7.10

    static final class Leg7 implements Leg {
        private static legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator t() {
            return legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator.mcc$get$instance();
        }

        public String tag() {
            return "v7";
        }

        public void prologue(Ctx c, float r, float g, float b) {
            prologue7(c, r, g, b);
        }

        public void quad(double x0, double y0, double x1, double y1, double z, float r, float g, float b, float a) {
            quad7(x0, y0, x1, y1, z, r, g, b, a);
        }

        public void quadPos(double x0, double y0, double x1, double y1, double z) {
            quad7(x0, y0, x1, y1, z);
        }

        public void quadUv(double x0, double y0, double x1, double y1, double z, double u0, double v0, double u1, double v1) {
            quadUv7(x0, y0, x1, y1, z, u0, v0, u1, v1);
        }

        public void prim(int mode, double[][] xy, float[][] rgba) {
            var t = t();
            t.startDrawing(mode);
            for (int i = 0; i < xy.length; i++) {
                t.setColorRGBA_F(rgba[i][0], rgba[i][1], rgba[i][2], rgba[i][3]);
                t.addVertex(xy[i][0], xy[i][1], xy[i].length > 2 ? xy[i][2] : 0);
            }
            t.draw();
        }

        public void enable(int cap, boolean on) {
            if (on) GL11.glEnable(cap);
            else GL11.glDisable(cap);
        }

        public void blendFunc(int s, int d) {
            GL11.glBlendFunc(s, d);
        }

        public void blendSeparate(int s, int d, int sa, int da) {
            GL14.glBlendFuncSeparate(s, d, sa, da);
        }

        public void blendEquation(int e) {
            GL14.glBlendEquation(e);
        }

        public void depthFunc(int f) {
            GL11.glDepthFunc(f);
        }

        public void depthMask(boolean m) {
            GL11.glDepthMask(m);
        }

        public void alphaFunc(int f, float ref) {
            GL11.glAlphaFunc(f, ref);
        }

        public void colorMask(boolean r, boolean g, boolean b, boolean a) {
            GL11.glColorMask(r, g, b, a);
        }

        public void cullFace(int f) {
            GL11.glCullFace(f);
        }

        public void frontFace(int f) {
            GL11.glFrontFace(f);
        }

        public void fogMode(int m) {
            GL11.glFogi(FOG_MODE, m);
        }

        public void fogStart(float v) {
            GL11.glFogf(FOG_START, v);
        }

        public void fogEnd(float v) {
            GL11.glFogf(FOG_END, v);
        }

        public void fogDensity(float v) {
            GL11.glFogf(FOG_DENSITY, v);
        }

        public void fogColor(float r, float g, float b, float a) {
            GL11.glFog(FOG_COLOR, buf(r, g, b, a));
        }

        public void texGenMode(int coord, int mode) {
            GL11.glTexGeni(coord, GEN_MODE, mode);
        }

        public void texGenPlane(int coord, int pname, float a, float b, float c, float d) {
            GL11.glTexGen(coord, pname, buf(a, b, c, d));
        }

        public void texGenEnable(int coord, boolean on) {
            enable(GEN_S + (coord - S), on);
        }

        public void bind(int texture) {
            GL11.glBindTexture(TEXTURE_2D, texture);
        }

        public void texParam(int pname, int value) {
            GL11.glTexParameteri(TEXTURE_2D, pname, value);
        }

        public void color(float r, float g, float b, float a) {
            GL11.glColor4f(r, g, b, a);
        }

        public void shade(int mode) {
            GL11.glShadeModel(mode);
        }

        public void lineWidth(float w) {
            GL11.glLineWidth(w);
        }

        public void viewport(int x, int y, int w, int h) {
            GL11.glViewport(x, y, w, h);
        }

        public void scissor(int x, int y, int w, int h) {
            GL11.glScissor(x, y, w, h);
        }

        public void matrixMode(int m) {
            GL11.glMatrixMode(m);
        }

        public void identity() {
            GL11.glLoadIdentity();
        }

        public void push() {
            GL11.glPushMatrix();
        }

        public void pop() {
            GL11.glPopMatrix();
        }

        public void translate(float x, float y, float z) {
            GL11.glTranslatef(x, y, z);
        }

        public void rotate(float angle, float x, float y, float z) {
            GL11.glRotatef(angle, x, y, z);
        }

        public void scale(float x, float y, float z) {
            GL11.glScalef(x, y, z);
        }

        public void mult(org.joml.Matrix4f m) {
            float[] v = new float[16];
            m.get(v);
            GL11.glMultMatrix(buf(v));
        }

        public void clearColor(float r, float g, float b, float a) {
            GL11.glClearColor(r, g, b, a);
        }

        public void clear(int mask) {
            GL11.glClear(mask);
        }

        public Object fb(Ctx c) {
            return c.fb7();
        }

        private static legacyconnector.v1_7_10.net.minecraft.client.shader.Framebuffer f(Object fb) {
            return (legacyconnector.v1_7_10.net.minecraft.client.shader.Framebuffer) fb;
        }

        public void fbClear(Object fb, float r, float g, float b, float a) {
            f(fb).setFramebufferColor(r, g, b, a);
            f(fb).framebufferClear();
        }

        public void fbBind(Object fb) {
            f(fb).bindFramebuffer(true);
        }

        public void fbUnbind(Object fb) {
            f(fb).unbindFramebuffer();
        }

        public void fbBindTexture(Object fb) {
            f(fb).bindFramebufferTexture();
        }

        public void fbUnbindTexture(Object fb) {
            f(fb).unbindFramebufferTexture();
        }

        public void fbResize(Object fb, int w, int h) {
            f(fb).createBindFramebuffer(w, h);
        }

        public void fbRender(Object fb, int w, int h) {
            f(fb).framebufferRender(w, h);
        }
    }

    // ---------------------------------------------------------------- 1.12.2

    static final class Leg12 implements Leg {
        private static legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator t() {
            return legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator.getInstance();
        }

        public String tag() {
            return "v12";
        }

        public void prologue(Ctx c, float r, float g, float b) {
            prologue12(c, r, g, b);
            // GlStateManager caches the generation modes, as 1.12 did; the 1.7.10 scenarios set them through GL11 behind its back. Two
            // different modes in a row make the second call reach GL whatever the cache held: cache and GL both on the default again.
            for (GlStateManager.TexGen gen : GlStateManager.TexGen.values()) {
                GlStateManager.texGen(gen, OBJECT_LINEAR);
                GlStateManager.texGen(gen, EYE_LINEAR);
            }
        }

        public void quad(double x0, double y0, double x1, double y1, double z, float r, float g, float b, float a) {
            quad12(x0, y0, x1, y1, z, r, g, b, a);
        }

        public void quadPos(double x0, double y0, double x1, double y1, double z) {
            quadPos12(x0, y0, x1, y1, z);
        }

        public void quadUv(double x0, double y0, double x1, double y1, double z, double u0, double v0, double u1, double v1) {
            quadUv12(x0, y0, x1, y1, z, u0, v0, u1, v1);
        }

        public void prim(int mode, double[][] xy, float[][] rgba) {
            var t = t();
            BufferBuilder bb = t.getBuffer();
            bb.begin(mode, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < xy.length; i++) {
                bb.pos(xy[i][0], xy[i][1], xy[i].length > 2 ? xy[i][2] : 0).color(rgba[i][0], rgba[i][1], rgba[i][2], rgba[i][3]).endVertex();
            }
            t.draw();
        }

        public void enable(int cap, boolean on) {
            switch (cap) {
                case BLEND -> {
                    if (on) GlStateManager.enableBlend();
                    else GlStateManager.disableBlend();
                }
                case DEPTH_TEST -> {
                    if (on) GlStateManager.enableDepth();
                    else GlStateManager.disableDepth();
                }
                case ALPHA_TEST -> {
                    if (on) GlStateManager.enableAlpha();
                    else GlStateManager.disableAlpha();
                }
                case CULL_FACE -> {
                    if (on) GlStateManager.enableCull();
                    else GlStateManager.disableCull();
                }
                case FOG -> {
                    if (on) GlStateManager.enableFog();
                    else GlStateManager.disableFog();
                }
                case TEXTURE_2D -> {
                    if (on) GlStateManager.enableTexture2D();
                    else GlStateManager.disableTexture2D();
                }
                default -> {
                    if (on) legacyconnector.v1_12_2.org.lwjgl.opengl.GL11.glEnable(cap);
                    else legacyconnector.v1_12_2.org.lwjgl.opengl.GL11.glDisable(cap);
                }
            }
        }

        public void blendFunc(int s, int d) {
            GlStateManager.blendFunc(s, d);
        }

        public void blendSeparate(int s, int d, int sa, int da) {
            GlStateManager.tryBlendFuncSeparate(s, d, sa, da);
        }

        public void blendEquation(int e) {
            GlStateManager.glBlendEquation(e);
        }

        public void depthFunc(int f) {
            GlStateManager.depthFunc(f);
        }

        public void depthMask(boolean m) {
            GlStateManager.depthMask(m);
        }

        public void alphaFunc(int f, float ref) {
            GlStateManager.alphaFunc(f, ref);
        }

        public void colorMask(boolean r, boolean g, boolean b, boolean a) {
            GlStateManager.colorMask(r, g, b, a);
        }

        public void cullFace(int f) {
            GlStateManager.cullFace(f);
        }

        public void frontFace(int f) {
            legacyconnector.v1_12_2.org.lwjgl.opengl.GL11.glFrontFace(f);
        }

        public void fogMode(int m) {
            GlStateManager.setFog(m == EXP ? GlStateManager.FogMode.EXP : m == EXP2 ? GlStateManager.FogMode.EXP2 : GlStateManager.FogMode.LINEAR);
        }

        public void fogStart(float v) {
            GlStateManager.setFogStart(v);
        }

        public void fogEnd(float v) {
            GlStateManager.setFogEnd(v);
        }

        public void fogDensity(float v) {
            GlStateManager.setFogDensity(v);
        }

        public void fogColor(float r, float g, float b, float a) {
            GlStateManager.glFog(FOG_COLOR, buf(r, g, b, a));
        }

        private static GlStateManager.TexGen gen(int coord) {
            return GlStateManager.TexGen.values()[coord - S];
        }

        public void texGenMode(int coord, int mode) {
            GlStateManager.texGen(gen(coord), mode);
        }

        public void texGenPlane(int coord, int pname, float a, float b, float c, float d) {
            GlStateManager.texGen(gen(coord), pname, buf(a, b, c, d));
        }

        public void texGenEnable(int coord, boolean on) {
            if (on) GlStateManager.enableTexGenCoord(gen(coord));
            else GlStateManager.disableTexGenCoord(gen(coord));
        }

        public void bind(int texture) {
            GlStateManager.bindTexture(texture);
        }

        public void texParam(int pname, int value) {
            GlStateManager.glTexParameteri(TEXTURE_2D, pname, value);
        }

        public void color(float r, float g, float b, float a) {
            GlStateManager.color(r, g, b, a);
        }

        public void shade(int mode) {
            GlStateManager.shadeModel(mode);
        }

        public void lineWidth(float w) {
            GlStateManager.glLineWidth(w);
        }

        public void viewport(int x, int y, int w, int h) {
            GlStateManager.viewport(x, y, w, h);
        }

        public void scissor(int x, int y, int w, int h) {
            legacyconnector.v1_12_2.org.lwjgl.opengl.GL11.glScissor(x, y, w, h);
        }

        public void matrixMode(int m) {
            GlStateManager.matrixMode(m);
        }

        public void identity() {
            GlStateManager.loadIdentity();
        }

        public void push() {
            GlStateManager.pushMatrix();
        }

        public void pop() {
            GlStateManager.popMatrix();
        }

        public void translate(float x, float y, float z) {
            GlStateManager.translate(x, y, z);
        }

        public void rotate(float angle, float x, float y, float z) {
            GlStateManager.rotate(angle, x, y, z);
        }

        public void scale(float x, float y, float z) {
            GlStateManager.scale(x, y, z);
        }

        public void mult(org.joml.Matrix4f m) {
            float[] v = new float[16];
            m.get(v);
            GlStateManager.multMatrix(buf(v));
        }

        public void clearColor(float r, float g, float b, float a) {
            GlStateManager.clearColor(r, g, b, a);
        }

        public void clear(int mask) {
            GlStateManager.clear(mask);
        }

        public Object fb(Ctx c) {
            return c.fb12();
        }

        private static legacyconnector.v1_12_2.net.minecraft.client.shader.Framebuffer f(Object fb) {
            return (legacyconnector.v1_12_2.net.minecraft.client.shader.Framebuffer) fb;
        }

        public void fbClear(Object fb, float r, float g, float b, float a) {
            f(fb).setFramebufferColor(r, g, b, a);
            f(fb).framebufferClear();
        }

        public void fbBind(Object fb) {
            f(fb).bindFramebuffer(true);
        }

        public void fbUnbind(Object fb) {
            f(fb).unbindFramebuffer();
        }

        public void fbBindTexture(Object fb) {
            f(fb).bindFramebufferTexture();
        }

        public void fbUnbindTexture(Object fb) {
            f(fb).unbindFramebufferTexture();
        }

        public void fbResize(Object fb, int w, int h) {
            f(fb).createBindFramebuffer(w, h);
        }

        public void fbRender(Object fb, int w, int h) {
            f(fb).framebufferRenderExt(w, h, true);
        }
    }

    static FloatBuffer buf(float... v) {
        FloatBuffer b = ByteBuffer.allocateDirect(v.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        b.put(v).flip();
        return b;
    }

    // ---------------------------------------------------------------- the matrices

    static List<Scenario> all() {
        List<Scenario> s = new ArrayList<>();
        for (Leg l : new Leg[] {new Leg7(), new Leg12()}) {
            String p = l.tag() + ".m.";
            for (int i = 0; i < FACTORS.length; i++) {
                int src = FACTORS[i];
                s.add(new Scenario(p + "blend_src_" + FACTOR_NAMES[i], WORLD, c -> blendSrc(l, c, src)));
            }
            for (int i = 0; i < ALPHA_FACTORS.length; i++) {
                int sa = ALPHA_FACTORS[i];
                s.add(new Scenario(p + "blend_alpha_src_" + FACTOR_NAMES[indexOf(FACTORS, sa)], WORLD, c -> blendAlpha(l, c, sa)));
            }
            for (int i = 0; i < EQUATIONS.length; i++) {
                int eq = EQUATIONS[i];
                s.add(new Scenario(p + "blend_equation_" + EQUATION_NAMES[i], WORLD, c -> blendEquation(l, c, eq)));
            }
            for (int i = 0; i < FUNCS.length; i++) {
                int f = FUNCS[i];
                s.add(new Scenario(p + "depth_" + FUNC_NAMES[i], WORLD, c -> depth(l, c, f)));
                s.add(new Scenario(p + "alpha_" + FUNC_NAMES[i], WORLD, c -> alpha(l, c, f)));
            }
            s.add(new Scenario(p + "fog_linear", WORLD, c -> fog(l, c, LINEAR)));
            s.add(new Scenario(p + "fog_exp", WORLD, c -> fog(l, c, EXP)));
            s.add(new Scenario(p + "fog_exp2", WORLD, c -> fog(l, c, EXP2)));
            s.add(new Scenario(p + "fog_degenerate", WORLD, c -> fogDegenerate(l, c)));
            s.add(new Scenario(p + "texgen_object", WORLD, c -> texgen(l, c, OBJECT_LINEAR, false)));
            s.add(new Scenario(p + "texgen_eye", WORLD, c -> texgen(l, c, EYE_LINEAR, false)));
            s.add(new Scenario(p + "texgen_object_moved", WORLD, c -> texgen(l, c, OBJECT_LINEAR, true)));
            s.add(new Scenario(p + "texgen_eye_moved", WORLD, c -> texgen(l, c, EYE_LINEAR, true)));
            s.add(new Scenario(p + "wrap_mag_nearest", WORLD, c -> wrap(l, c, TEX_MAG, NEAREST, 0.5)));
            s.add(new Scenario(p + "wrap_mag_linear", WORLD, c -> wrap(l, c, TEX_MAG, LINEAR_FILTER, 0.5)));
            s.add(new Scenario(p + "wrap_min_nearest", WORLD, c -> wrap(l, c, TEX_MIN, NEAREST, 6)));
            s.add(new Scenario(p + "wrap_min_linear", WORLD, c -> wrap(l, c, TEX_MIN, LINEAR_FILTER, 6)));
            for (int i = 0; i < MODES.length; i++) {
                int m = MODES[i];
                s.add(new Scenario(p + "prim_" + MODE_NAMES[i], WORLD, c -> prim(l, c, m)));
            }
            s.add(new Scenario(p + "color_mask_all", WORLD, c -> colorMasks(l, c, false)));
            s.add(new Scenario(p + "color_mask_clear_all", WORLD, c -> colorMasks(l, c, true)));
            s.add(new Scenario(p + "scissor_limits", WORLD, c -> scissorLimits(l, c)));
            s.add(new Scenario(p + "viewport_limits", WORLD, c -> viewportLimits(l, c)));
            s.add(new Scenario(p + "color_range", WORLD, c -> colorRange(l, c)));
            s.add(new Scenario(p + "depth_range", WORLD, c -> depthRange(l, c)));
            s.add(new Scenario(p + "matrix_rotations", WORLD, c -> rotations(l, c)));
            s.add(new Scenario(p + "matrix_mirrors", WORLD, c -> mirrors(l, c)));
            s.add(new Scenario(p + "matrix_shear", WORLD, c -> shear(l, c)));
            s.add(new Scenario(p + "texture_matrix_combos", WORLD, c -> textureMatrix(l, c)));
            s.add(new Scenario(p + "fb_no_clear_depth", WORLD, c -> fbDepth(l, c)));
            s.add(new Scenario(p + "fb_resize", WORLD, c -> fbResize(l, c)));
            s.add(new Scenario(p + "fb_render_blend", WORLD, c -> fbRender(l, c)));
            s.add(new Scenario(p + "fb_alpha_zero_composite", WORLD, c -> fbAlphaZero(l, c)));
            s.add(new Scenario(p + "blend_with_alpha_test", WORLD, c -> blendWithAlphaTest(l, c)));
            s.add(new Scenario(p + "state_between_draws", WORLD, c -> stateBetweenDraws(l, c)));
        }
        // 1.7.10 only: the attribute stack with any mask, display lists recording each kind of state
        Leg7 l7 = new Leg7();
        int[] bits = {0x1, 0x8, 0x80, 0x100, 0x800, 0x1000, 0x2000, 0x4000, 0x40000, 0x80000, 0xFFFFF};
        String[] bitNames = {"current", "polygon", "fog", "depth", "viewport", "transform", "enable", "color_buffer", "texture", "scissor", "all"};
        for (int i = 0; i < bits.length; i++) {
            int bit = bits[i];
            s.add(new Scenario("v7.m.attrib_" + bitNames[i], WORLD, c -> attrib(l7, c, bit)));
        }
        String[] listKinds = {"blend", "depth", "color", "texture", "matrix", "fog", "texgen", "alpha", "cull", "color_mask", "viewport", "nested_state"};
        for (String k : listKinds) s.add(new Scenario("v7.m.list_" + k, WORLD, c -> listOf(l7, c, k)));
        v20Matrix(s);
        return s;
    }

    private static int indexOf(int[] a, int v) {
        for (int i = 0; i < a.length; i++) if (a[i] == v) return i;
        return -1;
    }

    /** Cell {@code k} of {@code n} columns across the screen. */
    private static double cx0(Ctx c, int k, int n) {
        return c.w * (0.01 + 0.98 * k / n);
    }

    private static double cx1(Ctx c, int k, int n) {
        return c.w * (0.01 + 0.98 * (k + 1) / n) - 2;
    }

    private static double cy0(Ctx c, int k, int n) {
        return c.h * (0.02 + 0.96 * k / n);
    }

    private static double cy1(Ctx c, int k, int n) {
        return c.h * (0.02 + 0.96 * (k + 1) / n) - 2;
    }

    /** A two-tone background with two destination alphas (blending off writes them). */
    private static void background(Leg l, Ctx c) {
        l.enable(BLEND, false);
        l.quad(0, 0, c.w, c.h * 0.5, 0, 0.8F, 0.3F, 0.1F, 0.6F);
        l.quad(0, c.h * 0.5, c.w, c.h, 0, 0.1F, 0.4F, 0.9F, 1);
    }

    private static void resetBlend(Leg l) {
        l.blendEquation(FUNC_ADD);
        l.blendFunc(SRC_ALPHA, ONE_MINUS_SRC_ALPHA);
        GL14.glBlendColor(0, 0, 0, 0);
        l.enable(BLEND, false);
    }

    /** One source factor against every destination factor (columns), over both background halves; constant colour set. */
    static void blendSrc(Leg l, Ctx c, int src) {
        l.prologue(c, 0, 0, 0);
        background(l, c);
        l.enable(BLEND, true);
        GL14.glBlendColor(0.2F, 0.6F, 0.9F, 0.4F);
        int n = FACTORS.length - 1; // SRC_ALPHA_SATURATE is a source factor only
        for (int k = 0; k < n; k++) {
            l.blendFunc(src, FACTORS[k]);
            l.quad(cx0(c, k, n), c.h * 0.1, cx1(c, k, n), c.h * 0.9, 0, 0.3F, 0.8F, 0.5F, 0.7F);
        }
        resetBlend(l);
    }

    /** Separate alpha factors (colour fixed) into a framebuffer cleared to half alpha, where the written alpha is compared too. */
    static void blendAlpha(Leg l, Ctx c, int srcAlpha) {
        l.prologue(c, 0, 0, 0);
        Object fb = l.fb(c);
        l.fbClear(fb, 0.5F, 0.5F, 0.5F, 0.5F);
        l.fbBind(fb);
        l.enable(BLEND, true);
        GL14.glBlendColor(0.2F, 0.6F, 0.9F, 0.3F);
        int n = ALPHA_FACTORS.length;
        for (int k = 0; k < n; k++) {
            l.blendSeparate(SRC_ALPHA, ONE_MINUS_SRC_ALPHA, srcAlpha, ALPHA_FACTORS[k]);
            l.quad(cx0(c, k, n), c.h * 0.1, cx1(c, k, n), c.h * 0.5, 0, 0.9F, 0.4F, 0.2F, 0.7F);
            l.quad(cx0(c, k, n), c.h * 0.55, cx1(c, k, n), c.h * 0.9, 0, 0.2F, 0.4F, 0.9F, 0.25F);
        }
        l.fbUnbind(fb);
        l.viewport(0, 0, c.w, c.h);
        resetBlend(l);
    }

    /** One equation against factor pairs (columns), with source colours above and below the destination. */
    static void blendEquation(Leg l, Ctx c, int eq) {
        l.prologue(c, 0, 0, 0);
        background(l, c);
        l.enable(BLEND, true);
        l.blendEquation(eq);
        int[][] pairs = {{ONE, ONE}, {SRC_ALPHA, ONE_MINUS_SRC_ALPHA}, {ONE, ZERO}, {DST_COLOR, SRC_COLOR}, {ZERO, ONE}, {SRC_ALPHA, ONE}};
        for (int k = 0; k < pairs.length; k++) {
            l.blendFunc(pairs[k][0], pairs[k][1]);
            l.quad(cx0(c, k, pairs.length), c.h * 0.1, cx1(c, k, pairs.length), c.h * 0.45, 0, 0.9F, 0.9F, 0.2F, 0.6F);
            l.quad(cx0(c, k, pairs.length), c.h * 0.55, cx1(c, k, pairs.length), c.h * 0.9, 0, 0.05F, 0.2F, 0.3F, 0.9F);
        }
        resetBlend(l);
    }

    /** One depth function: rows with the depth mask open and closed, columns a nearer, equal and farther quad; a probe shows what was written. */
    static void depth(Leg l, Ctx c, int func) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        l.enable(DEPTH_TEST, true);
        double[] zs = {5, 0, -5};
        for (int row = 0; row < 2; row++) {
            for (int k = 0; k < 3; k++) {
                double x0 = cx0(c, k, 3), x1 = cx1(c, k, 3), y0 = cy0(c, row, 2), y1 = cy1(c, row, 2);
                l.depthMask(true);
                l.depthFunc(ALWAYS);
                l.quad(x0, y0, x1, y1, 0, 0.4F, 0.4F, 0.4F, 1);
                l.depthFunc(func);
                l.depthMask(row == 0);
                l.quad(x0 + 4, y0 + 4, x1 - 4, y1 - 4, zs[k], k == 0 ? 0.9F : 0.2F, k == 1 ? 0.9F : 0.2F, k == 2 ? 0.9F : 0.2F, 1);
                l.depthMask(true);
                l.depthFunc(LESS);
                double mx = (x0 + x1) / 2, my = (y0 + y1) / 2;
                l.quad(mx - 10, my - 10, mx + 10, my + 10, 2.5, 1, 1, 1, 1); // hidden only where a nearer depth was written
            }
        }
        l.depthFunc(LEQUAL);
        l.enable(DEPTH_TEST, false);
    }

    /** One alpha function: rows of the ramp (alpha 8 to 248 out of 255) against references 0, 0.25, 0.5, 0.75 and 1, the last row blended. */
    static void alpha(Leg l, Ctx c, int func) {
        l.prologue(c, 0.2F, 0.1F, 0.3F);
        l.enable(TEXTURE_2D, true);
        l.bind(c.tex.ramp);
        l.enable(ALPHA_TEST, true);
        float[] refs = {0, 0.25F, 0.5F, 0.75F, 1};
        for (int k = 0; k < refs.length; k++) {
            l.alphaFunc(func, refs[k]);
            l.quadUv(c.w * 0.05, cy0(c, k, 6), c.w * 0.95, cy1(c, k, 6), 0, 0, 0, 1, 1);
        }
        l.enable(BLEND, true);
        l.alphaFunc(func, 0.5F);
        l.quadUv(c.w * 0.05, cy0(c, 5, 6), c.w * 0.95, cy1(c, 5, 6), 0, 0, 0, 1, 1);
        l.enable(BLEND, false);
        l.alphaFunc(GREATER, 0.1F);
        l.enable(ALPHA_TEST, false);
        l.enable(TEXTURE_2D, false);
    }

    /** One fog mode: rows untextured, textured, textured and blended; columns at growing distance, the last one in front of the eye. */
    static void fog(Leg l, Ctx c, int mode) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        l.enable(FOG, true);
        l.fogMode(mode);
        l.fogStart(10);
        l.fogEnd(90);
        l.fogDensity(mode == EXP2 ? 0.015F : 0.02F);
        l.fogColor(0.6F, 0.7F, 0.9F, 1);
        double[] zs = {0, -20, -40, -60, -80, -100, 30};
        for (int row = 0; row < 3; row++) {
            if (row >= 1) {
                l.enable(TEXTURE_2D, true);
                l.bind(c.tex.checker);
            }
            if (row == 2) l.enable(BLEND, true);
            for (int k = 0; k < zs.length; k++) {
                double x0 = cx0(c, k, zs.length), x1 = cx1(c, k, zs.length), y0 = cy0(c, row, 3), y1 = cy1(c, row, 3);
                if (row == 0) l.quad(x0, y0, x1, y1, zs[k], 0.9F, 0.2F, 0.3F, 1);
                else l.quadUv(x0, y0, x1, y1, zs[k], 0, 0, 1, 1);
            }
        }
        l.enable(BLEND, false);
        l.enable(TEXTURE_2D, false);
        l.enable(FOG, false);
    }

    /** Degenerate fog: linear with start equal to end, start beyond end, exponential with density zero. */
    static void fogDegenerate(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        l.enable(FOG, true);
        l.fogColor(0.9F, 0.8F, 0.2F, 1);
        double[] zs = {0, -30, -60, -90};
        for (int row = 0; row < 3; row++) {
            if (row == 0) {
                l.fogMode(LINEAR);
                l.fogStart(40);
                l.fogEnd(40);
            } else if (row == 1) {
                l.fogMode(LINEAR);
                l.fogStart(80);
                l.fogEnd(20);
            } else {
                l.fogMode(EXP);
                l.fogDensity(0);
            }
            for (int k = 0; k < zs.length; k++) l.quad(cx0(c, k, zs.length), cy0(c, row, 3), cx1(c, k, zs.length), cy1(c, row, 3), zs[k], 0.2F, 0.3F, 0.9F, 1);
        }
        l.fogMode(LINEAR);
        l.enable(FOG, false);
    }

    /** One generation mode, cells: S only (T from the vertex), S and T, S, T and Q (a projective divide); planes set under a moved model view or not. */
    static void texgen(Leg l, Ctx c, int mode, boolean moved) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        l.enable(TEXTURE_2D, true);
        l.bind(c.tex.checker);
        int pname = mode == OBJECT_LINEAR ? OBJECT_PLANE : EYE_PLANE;
        for (int k = 0; k < 3; k++) {
            l.push();
            if (moved) {
                l.translate(c.w * 0.1F, c.h * 0.05F, 0);
                l.rotate(15, 0, 0, 1);
            }
            l.texGenMode(S, mode);
            l.texGenPlane(S, pname, 1F / 48, 0, 0, 0);
            l.texGenEnable(S, true);
            if (k >= 1) {
                l.texGenMode(T, mode);
                l.texGenPlane(T, pname, 0, 1F / 40, 0, 0.1F);
                l.texGenEnable(T, true);
            }
            if (k == 2) {
                l.texGenMode(Q, mode);
                l.texGenPlane(Q, pname, 1F / c.w, 0, 0, 1);
                l.texGenEnable(Q, true);
            }
            l.pop();
            l.quadUv(cx0(c, k, 3), c.h * 0.1, cx1(c, k, 3), c.h * 0.9, 0, 0, 0, 1, 3);
            l.texGenEnable(S, false);
            l.texGenEnable(T, false);
            l.texGenEnable(Q, false);
        }
        l.enable(TEXTURE_2D, false);
    }

    /** Every wrap mode pair (S across, T down) under one filter; {@code repeats} &lt; 1 magnifies, &gt; 1 minifies. */
    static void wrap(Leg l, Ctx c, int filterParam, int filter, double repeats) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        l.enable(TEXTURE_2D, true);
        l.bind(c.tex.ramp);
        l.texParam(filterParam, filter);
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                l.texParam(WRAP_S, WRAPS[i]);
                l.texParam(WRAP_T, WRAPS[j]);
                double lo = 0.5 - repeats, hi = 0.5 + repeats;
                l.quadUv(cx0(c, i, 4), cy0(c, j, 4), cx1(c, i, 4), cy1(c, j, 4), 0, lo, lo, hi, hi);
            }
        }
        l.texParam(WRAP_S, REPEAT);
        l.texParam(WRAP_T, REPEAT);
        l.texParam(TEX_MAG, NEAREST);
        l.texParam(TEX_MIN, NEAREST);
        l.enable(TEXTURE_2D, false);
    }

    /** The vertices of one primitive mode inside a cell, with a left over vertex where the mode leaves one. */
    private static double[][] shape(int mode, double x0, double y0, double x1, double y1) {
        double w = x1 - x0, h = y1 - y0;
        List<double[]> v = new ArrayList<>();
        switch (mode) {
            case TRIANGLES -> {
                v.add(new double[] {x0, y1});
                v.add(new double[] {x0 + w * 0.45, y1});
                v.add(new double[] {x0 + w * 0.2, y0});
                v.add(new double[] {x0 + w * 0.5, y1});
                v.add(new double[] {x1, y1});
                v.add(new double[] {x0 + w * 0.75, y0});
                v.add(new double[] {x0 + w * 0.9, y0}); // left over
            }
            case QUADS -> {
                for (int q = 0; q < 2; q++) {
                    double a = x0 + w * q * 0.5, b = a + w * 0.45;
                    v.add(new double[] {a, y1});
                    v.add(new double[] {b, y1});
                    v.add(new double[] {b, y0 + h * 0.2 * q});
                    v.add(new double[] {a, y0});
                }
                v.add(new double[] {x0, y0}); // left over
                v.add(new double[] {x1, y0});
            }
            case TRIANGLE_STRIP, QUAD_STRIP, LINE_STRIP -> {
                for (int i = 0; i < 8; i++) v.add(new double[] {x0 + w * (i / 2) / 3.0, (i & 1) == 0 ? y1 : y0 + h * 0.15 * (i / 2)});
            }
            case TRIANGLE_FAN, POLYGON, LINE_LOOP -> {
                double mx = (x0 + x1) / 2, my = (y0 + y1) / 2, r = Math.min(w, h) * 0.48;
                if (mode == TRIANGLE_FAN) v.add(new double[] {mx, my});
                for (int i = 0; i < 7; i++) {
                    double an = Math.PI * 2 * i / 7 + 0.3;
                    v.add(new double[] {mx + Math.cos(an) * r, my + Math.sin(an) * r});
                }
                if (mode == TRIANGLE_FAN) v.add(v.get(1));
            }
            default -> { // LINES
                for (int i = 0; i < 3; i++) {
                    v.add(new double[] {x0, y0 + h * (0.1 + 0.4 * i)});
                    v.add(new double[] {x1, y0 + h * (0.1 + 0.4 * i) + (i == 1 ? h * 0.3 : 0)});
                }
                v.add(new double[] {x0, y1}); // left over
            }
        }
        return v.toArray(new double[0][]);
    }

    /** One primitive mode in four cells: smooth, flat, culled back faces, culled front faces with clockwise fronts (lines: widths 1, 2, 4, 6). */
    static void prim(Leg l, Ctx c, int mode) {
        l.prologue(c, 0.05F, 0.05F, 0.1F);
        boolean lines = mode == LINES || mode == LINE_STRIP || mode == LINE_LOOP;
        for (int k = 0; k < 4; k++) {
            double[][] xy = shape(mode, cx0(c, k % 2, 2) + 6, cy0(c, k / 2, 2) + 6, cx1(c, k % 2, 2) - 6, cy1(c, k / 2, 2) - 6);
            float[][] rgba = new float[xy.length][];
            for (int i = 0; i < xy.length; i++) {
                double t = (double) i / xy.length;
                rgba[i] = new float[] {(float) (0.5 + 0.5 * Math.cos(t * 6.28)), (float) (0.5 + 0.5 * Math.sin(t * 6.28)), (float) t, 1};
            }
            if (lines) {
                l.lineWidth(new float[] {1, 2, 4, 6}[k]);
                l.shade(k == 1 ? FLAT : SMOOTH);
            } else {
                l.shade(k == 1 ? FLAT : SMOOTH);
                l.enable(CULL_FACE, k >= 2);
                l.cullFace(k == 3 ? FRONT : BACK);
                l.frontFace(k == 3 ? CW : CCW);
            }
            l.prim(mode, xy, rgba);
        }
        l.lineWidth(1);
        l.shade(SMOOTH);
        l.enable(CULL_FACE, false);
        l.cullFace(BACK);
        l.frontFace(CCW);
    }

    /** All sixteen colour masks, as draws or (with {@code clear}) as scissored clears. */
    static void colorMasks(Leg l, Ctx c, boolean clear) {
        l.prologue(c, 0.5F, 0.5F, 0.5F);
        for (int m = 0; m < 16; m++) {
            boolean r = (m & 1) != 0, g = (m & 2) != 0, b = (m & 4) != 0, a = (m & 8) != 0;
            l.colorMask(r, g, b, a);
            int i = m % 4, j = m / 4;
            if (clear) {
                l.enable(SCISSOR_TEST, true);
                // scissor boxes are in window coordinates (y up)
                int x0 = (int) cx0(c, i, 4), x1 = (int) cx1(c, i, 4), y0 = (int) cy0(c, j, 4), y1 = (int) cy1(c, j, 4);
                l.scissor(x0, c.h - y1, x1 - x0, y1 - y0);
                l.clearColor(0.9F, 0.1F, 0.8F, 0.2F);
                l.clear(COLOR_BIT);
                l.enable(SCISSOR_TEST, false);
            } else {
                l.quad(cx0(c, i, 4), cy0(c, j, 4), cx1(c, i, 4), cy1(c, j, 4), 0, 0.9F, 0.1F, 0.8F, 1);
            }
        }
        l.colorMask(true, true, true, true);
    }

    /** Scissor boxes partly outside the screen, of zero size and larger than the screen; one clear under each as well. */
    static void scissorLimits(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        l.enable(SCISSOR_TEST, true);
        l.scissor(-c.w / 8, -c.h / 8, c.w / 4, c.h / 4);
        l.quad(0, 0, c.w, c.h, 0, 0.9F, 0.2F, 0.2F, 1);
        l.scissor(c.w / 2, c.h / 2, 0, c.h / 4);
        l.quad(0, 0, c.w, c.h, 0, 0.2F, 0.9F, 0.2F, 1); // nothing
        l.scissor(c.w * 7 / 8, c.h * 7 / 8, c.w, c.h);
        l.clearColor(0.2F, 0.2F, 0.9F, 1);
        l.clear(COLOR_BIT);
        l.scissor(-c.w, -c.h, c.w * 3, c.h * 3); // everything
        l.quad(c.w * 0.4, c.h * 0.4, c.w * 0.6, c.h * 0.6, 0, 0.9F, 0.9F, 0.2F, 1);
        l.enable(SCISSOR_TEST, false);
    }

    /** Viewports offset partly outside, larger than the screen and of odd sizes; each draws the full screen quad scaled into it. */
    static void viewportLimits(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        l.viewport(-c.w / 4, -c.h / 4, c.w / 2, c.h / 2);
        l.quad(0, 0, c.w, c.h, 0, 0.9F, 0.2F, 0.2F, 1);
        l.viewport(c.w / 2, c.h / 2, c.w, c.h);
        l.quad(0, 0, c.w, c.h, 0, 0.2F, 0.9F, 0.2F, 1);
        l.viewport(c.w / 3, c.h / 5, 37, 23);
        l.quad(0, 0, c.w, c.h, 0, 0.2F, 0.2F, 0.9F, 1);
        l.viewport(0, 0, c.w, c.h);
        l.quad(c.w * 0.05, c.h * 0.6, c.w * 0.2, c.h * 0.9, 0, 0.9F, 0.9F, 0.9F, 1);
    }

    /** Colours outside 0..1 (clamped), through the vertex colour and the current colour, with and without blending. */
    static void colorRange(Leg l, Ctx c) {
        l.prologue(c, 0.3F, 0.3F, 0.3F);
        float[][] cs = {{1.5F, -0.2F, 0.5F, 1}, {-1, 2, 0.3F, 1}, {0.5F, 0.5F, 0.5F, 1.8F}, {0.8F, 0.2F, 0.4F, -0.5F}};
        for (int k = 0; k < cs.length; k++) {
            l.quad(cx0(c, k, 4), c.h * 0.05, cx1(c, k, 4), c.h * 0.3, 0, cs[k][0], cs[k][1], cs[k][2], cs[k][3]);
            l.color(cs[k][0], cs[k][1], cs[k][2], cs[k][3]);
            l.quadPos(cx0(c, k, 4), c.h * 0.35, cx1(c, k, 4), c.h * 0.6, 0);
            l.enable(BLEND, true);
            l.quad(cx0(c, k, 4), c.h * 0.65, cx1(c, k, 4), c.h * 0.95, 0, cs[k][0], cs[k][1], cs[k][2], cs[k][3]);
            l.enable(BLEND, false);
        }
        l.color(1, 1, 1, 1);
    }

    /** Quads at and beyond the near and far planes of the screen projection (-1000..1000): those beyond are clipped. */
    static void depthRange(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        l.enable(DEPTH_TEST, true);
        double[] zs = {999, 1000, 1001, 0, -999, -1000, -1001};
        for (int k = 0; k < zs.length; k++) {
            l.quad(cx0(c, k, zs.length), c.h * 0.1, cx1(c, k, zs.length), c.h * 0.9, zs[k], 0.2F + 0.1F * k, 0.9F - 0.1F * k, 0.5F, 1);
        }
        l.depthFunc(LESS);
        l.quad(0, c.h * 0.4, c.w, c.h * 0.6, 500, 1, 1, 1, 1); // a band at z 500: in front of all but the nearest ones
        l.depthFunc(LEQUAL);
        l.enable(DEPTH_TEST, false);
    }

    private static void perspective(Leg l, Ctx c) {
        l.matrixMode(PROJECTION);
        l.identity();
        float aspect = (float) c.h / c.w;
        l.mult(new org.joml.Matrix4f().frustum(-0.5F, 0.5F, -0.5F * aspect, 0.5F * aspect, 1, 100));
        l.matrixMode(MODELVIEW);
        l.identity();
    }

    private static void restoreOrtho(Leg l, Ctx c) {
        l.matrixMode(PROJECTION);
        l.identity();
        l.mult(new org.joml.Matrix4f().setOrtho(0, c.w, c.h, 0, -1000, 1000));
        l.matrixMode(MODELVIEW);
        l.identity();
    }

    /** A cube's six faces (front facing outward), each a colour. */
    private static void cube(Leg l) {
        float[][] colors = {{0.9F, 0.2F, 0.2F, 1}, {0.2F, 0.9F, 0.2F, 1}, {0.2F, 0.2F, 0.9F, 1}, {0.9F, 0.9F, 0.2F, 1}, {0.9F, 0.2F, 0.9F, 1}, {0.2F, 0.9F, 0.9F, 1}};
        double[][][] faces = {
                {{-1, -1, 1}, {1, -1, 1}, {1, 1, 1}, {-1, 1, 1}}, {{1, -1, -1}, {-1, -1, -1}, {-1, 1, -1}, {1, 1, -1}},
                {{-1, 1, 1}, {1, 1, 1}, {1, 1, -1}, {-1, 1, -1}}, {{-1, -1, -1}, {1, -1, -1}, {1, -1, 1}, {-1, -1, 1}},
                {{1, -1, 1}, {1, -1, -1}, {1, 1, -1}, {1, 1, 1}}, {{-1, -1, -1}, {-1, -1, 1}, {-1, 1, 1}, {-1, 1, -1}}};
        for (int f = 0; f < 6; f++) l.prim(QUADS, faces[f], new float[][] {colors[f], colors[f], colors[f], colors[f]});
    }

    /** Cubes rotated about each axis under a perspective projection, with depth test and back faces culled. */
    static void rotations(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.1F, 0.15F);
        perspective(l, c);
        l.enable(DEPTH_TEST, true);
        l.enable(CULL_FACE, true);
        float[][] axes = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}, {1, 1, 0}};
        for (int k = 0; k < 4; k++) {
            l.push();
            l.translate(-2.4F + 1.6F * k, 0, -8);
            l.rotate(35 + 10 * k, axes[k][0], axes[k][1], axes[k][2]);
            l.scale(0.5F, 0.5F, 0.5F);
            cube(l);
            l.pop();
        }
        l.enable(CULL_FACE, false);
        l.enable(DEPTH_TEST, false);
        restoreOrtho(l, c);
    }

    /** The cube mirrored along each axis (and two at once): culling must follow the flipped winding. */
    static void mirrors(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.1F, 0.15F);
        perspective(l, c);
        l.enable(DEPTH_TEST, true);
        l.enable(CULL_FACE, true);
        float[][] scales = {{-1, 1, 1}, {1, -1, 1}, {1, 1, -1}, {-1, -1, 1}};
        for (int k = 0; k < 4; k++) {
            l.push();
            l.translate(-2.4F + 1.6F * k, 0, -8);
            l.rotate(30, 1, 1, 0);
            l.scale(0.5F * scales[k][0], 0.5F * scales[k][1], 0.5F * scales[k][2]);
            cube(l);
            l.pop();
        }
        l.enable(CULL_FACE, false);
        l.enable(DEPTH_TEST, false);
        restoreOrtho(l, c);
    }

    /** A sheared, non-uniformly scaled model view through a multiplied matrix. */
    static void shear(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        l.push();
        l.translate(c.w * 0.2F, c.h * 0.2F, 0);
        org.joml.Matrix4f m = new org.joml.Matrix4f();
        m.m10(0.6F); // x += 0.6 y
        m.m01(0.2F); // y += 0.2 x
        l.mult(m);
        l.scale(1.5F, 0.7F, 1);
        l.quad(0, 0, c.w * 0.3, c.h * 0.8, 0, 0.9F, 0.6F, 0.2F, 1);
        l.pop();
    }

    /** Texture matrices: a mirror, a quarter turn, a scroll past the edge, and a texture matrix together with object-plane generation. */
    static void textureMatrix(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        l.enable(TEXTURE_2D, true);
        l.bind(c.tex.checker);
        for (int k = 0; k < 4; k++) {
            l.matrixMode(TEXTURE);
            l.identity();
            switch (k) {
                case 0 -> l.scale(-1, 1, 1);
                case 1 -> {
                    l.translate(0.5F, 0.5F, 0);
                    l.rotate(90, 0, 0, 1);
                    l.translate(-0.5F, -0.5F, 0);
                }
                case 2 -> l.translate(1.375F, -2.25F, 0);
                default -> l.scale(2, 0.5F, 1);
            }
            l.matrixMode(MODELVIEW);
            if (k == 3) {
                l.texGenMode(S, OBJECT_LINEAR);
                l.texGenPlane(S, OBJECT_PLANE, 1F / 64, 0, 0, 0);
                l.texGenEnable(S, true);
            }
            l.quadUv(cx0(c, k, 4), c.h * 0.1, cx1(c, k, 4), c.h * 0.9, 0, 0, 0, 1, 1);
            l.texGenEnable(S, false);
        }
        l.matrixMode(TEXTURE);
        l.identity();
        l.matrixMode(MODELVIEW);
        l.enable(TEXTURE_2D, false);
    }

    /** A framebuffer drawn with the depth test on: its own depth cleared by its clear, the screen's depth kept apart. */
    static void fbDepth(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        l.enable(DEPTH_TEST, true);
        l.quad(c.w * 0.1, c.h * 0.1, c.w * 0.9, c.h * 0.9, 50, 0.5F, 0.5F, 0.5F, 1); // near depth on the screen
        Object fb = l.fb(c);
        l.fbClear(fb, 0.2F, 0.2F, 0.3F, 1);
        l.fbBind(fb);
        l.quad(c.w * 0.2, c.h * 0.2, c.w * 0.6, c.h * 0.6, -50, 0.9F, 0.3F, 0.2F, 1); // far, but the framebuffer's depth is clear
        l.quad(c.w * 0.4, c.h * 0.4, c.w * 0.8, c.h * 0.8, -80, 0.2F, 0.9F, 0.3F, 1); // behind the first where they overlap
        l.fbUnbind(fb);
        l.viewport(0, 0, c.w, c.h);
        l.quad(c.w * 0.3, c.h * 0.05, c.w * 0.7, c.h * 0.95, 0, 0.2F, 0.3F, 0.9F, 1); // behind the screen's near quad: hidden inside it
        l.enable(DEPTH_TEST, false);
        l.enable(TEXTURE_2D, true);
        l.fbBindTexture(fb);
        l.quadUv(0, 0, c.w * 0.3, c.h * 0.3, 0, 0, 1, 1, 0);
        l.fbUnbindTexture(fb);
        l.enable(TEXTURE_2D, false);
    }

    /** A framebuffer resized to half the screen, drawn into with a matching viewport, then shown stretched. */
    static void fbResize(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        Object fb = l.fb(c);
        l.fbResize(fb, c.w / 2, c.h / 2);
        l.fbClear(fb, 0.8F, 0.5F, 0.1F, 1);
        l.fbBind(fb);
        l.quad(c.w * 0.25, c.h * 0.25, c.w * 0.75, c.h * 0.75, 0, 0.1F, 0.4F, 0.9F, 1); // the screen projection over half the size
        l.fbUnbind(fb);
        l.viewport(0, 0, c.w, c.h);
        l.enable(TEXTURE_2D, true);
        l.fbBindTexture(fb);
        l.quadUv(c.w * 0.1, c.h * 0.1, c.w * 0.9, c.h * 0.9, 0, 0, 1, 1, 0);
        l.fbUnbindTexture(fb);
        l.enable(TEXTURE_2D, false);
    }

    /** A framebuffer with see-through parts shown with the framebuffer's own full screen draw over a scene. */
    static void fbRender(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.3F, 0.1F);
        l.quad(c.w * 0.1, c.h * 0.1, c.w * 0.5, c.h * 0.9, 0, 0.9F, 0.9F, 0.2F, 1);
        Object fb = l.fb(c);
        l.fbClear(fb, 0.2F, 0.2F, 0.8F, 0.5F);
        l.fbBind(fb);
        l.quad(c.w * 0.3, c.h * 0.3, c.w * 0.9, c.h * 0.7, 0, 0.9F, 0.2F, 0.2F, 1);
        l.fbUnbind(fb);
        l.viewport(0, 0, c.w, c.h);
        l.fbRender(fb, c.w, c.h);
        restoreOrtho(l, c); // the framebuffer's own draw sets its projection
    }

    /** A framebuffer cleared to alpha 0 with a half transparent shape, composited with blending over a scene. */
    static void fbAlphaZero(Leg l, Ctx c) {
        l.prologue(c, 0.6F, 0.6F, 0.6F);
        l.quad(c.w * 0.1, c.h * 0.1, c.w * 0.4, c.h * 0.9, 0, 0.1F, 0.2F, 0.7F, 1);
        Object fb = l.fb(c);
        l.fbClear(fb, 0, 0, 0, 0);
        l.fbBind(fb);
        l.blendSeparate(SRC_ALPHA, ONE_MINUS_SRC_ALPHA, ONE, ONE_MINUS_SRC_ALPHA);
        l.enable(BLEND, true);
        l.quad(c.w * 0.2, c.h * 0.2, c.w * 0.8, c.h * 0.8, 0, 0.9F, 0.4F, 0.1F, 0.5F);
        l.fbUnbind(fb);
        l.viewport(0, 0, c.w, c.h);
        l.blendFunc(ONE, ONE_MINUS_SRC_ALPHA); // premultiplied over the scene
        l.enable(TEXTURE_2D, true);
        l.fbBindTexture(fb);
        l.quadUv(0, 0, c.w, c.h, 0, 0, 1, 1, 0);
        l.fbUnbindTexture(fb);
        l.enable(TEXTURE_2D, false);
        resetBlend(l);
    }

    /** Alpha test and blending together on the ramp, and alpha test on vertex alpha without a texture. */
    static void blendWithAlphaTest(Leg l, Ctx c) {
        l.prologue(c, 0.3F, 0.2F, 0.4F);
        l.enable(BLEND, true);
        l.enable(ALPHA_TEST, true);
        l.alphaFunc(GREATER, 0.3F);
        l.enable(TEXTURE_2D, true);
        l.bind(c.tex.ramp);
        l.quadUv(c.w * 0.05, c.h * 0.05, c.w * 0.95, c.h * 0.45, 0, 0, 0, 1, 1);
        l.enable(TEXTURE_2D, false);
        for (int k = 0; k < 8; k++) l.quad(cx0(c, k, 8), c.h * 0.55, cx1(c, k, 8), c.h * 0.95, 0, 0.9F, 0.8F, 0.2F, k / 7F);
        l.alphaFunc(GREATER, 0.1F);
        l.enable(ALPHA_TEST, false);
        l.enable(BLEND, false);
    }

    /** Many state changes between small draws of one batchable kind: every draw must see the state set just before it. */
    static void stateBetweenDraws(Leg l, Ctx c) {
        l.prologue(c, 0.1F, 0.1F, 0.1F);
        for (int k = 0; k < 24; k++) {
            int i = k % 8, j = k / 8;
            l.enable(BLEND, (k & 1) == 1);
            l.blendFunc(SRC_ALPHA, (k & 2) == 0 ? ONE_MINUS_SRC_ALPHA : ONE);
            l.color(1, 1, 1, 1);
            l.colorMask(true, (k & 4) == 0, true, true);
            l.enable(TEXTURE_2D, (k & 8) != 0);
            l.bind((k & 16) == 0 ? c.tex.checker : c.tex.ramp);
            l.quadUv(cx0(c, i, 8), cy0(c, j, 3), cx1(c, i, 8), cy1(c, j, 3), 0, 0, 0, 1, 1);
            l.quad(cx0(c, i, 8) + 6, cy0(c, j, 3) + 6, cx0(c, i, 8) + 20, cy0(c, j, 3) + 20, 0, 0.9F, 0.3F, 0.3F, 0.6F);
        }
        l.colorMask(true, true, true, true);
        l.enable(TEXTURE_2D, false);
        resetBlend(l);
    }

    /** {@code glPushAttrib(bit)}: state set, pushed, changed and drawn, popped and drawn again. */
    static void attrib(Leg7 l, Ctx c, int bit) {
        l.prologue(c, 0.2F, 0.2F, 0.2F);
        l.enable(DEPTH_TEST, true);
        l.quad(0, 0, c.w, c.h * 0.15, 20, 0.3F, 0.3F, 0.3F, 1); // a near band: depth for the depth bit to show
        l.color(0.2F, 0.8F, 0.2F, 1);
        l.fogColor(0.9F, 0.2F, 0.9F, 1);
        l.fogMode(LINEAR);
        l.fogStart(0);
        l.fogEnd(100);
        GL11.glPushAttrib(bit);
        l.enable(BLEND, true);
        l.blendFunc(ONE, ONE);
        l.depthFunc(ALWAYS);
        l.depthMask(false);
        l.colorMask(true, false, true, true);
        l.color(0.8F, 0.1F, 0.1F, 1);
        l.enable(FOG, true);
        l.fogColor(0.1F, 0.9F, 0.9F, 1);
        l.enable(SCISSOR_TEST, true);
        l.scissor(0, 0, c.w, c.h * 3 / 4);
        l.enable(CULL_FACE, true);
        l.cullFace(FRONT);
        l.shade(FLAT);
        l.matrixMode(PROJECTION);
        l.viewport(c.w / 10, 0, c.w * 9 / 10, c.h);
        l.matrixMode(MODELVIEW);
        l.quadPos(c.w * 0.05, c.h * 0.05, c.w * 0.45, c.h * 0.95, -30);
        GL11.glPopAttrib();
        l.matrixMode(MODELVIEW); // TRANSFORM_BIT restores the matrix mode: make sure the model view is current either way
        l.quadPos(c.w * 0.55, c.h * 0.05, c.w * 0.95, c.h * 0.95, -30);
        // put back what the bit did not restore
        l.viewport(0, 0, c.w, c.h);
        l.enable(SCISSOR_TEST, false);
        l.enable(CULL_FACE, false);
        l.cullFace(BACK);
        l.shade(SMOOTH);
        l.enable(FOG, false);
        l.colorMask(true, true, true, true);
        l.depthMask(true);
        l.depthFunc(LEQUAL);
        l.enable(DEPTH_TEST, false);
        resetBlend(l);
        l.color(1, 1, 1, 1);
    }

    /** A display list recording one kind of state with a quad, called twice; a quad after the calls shows the state left behind. */
    static void listOf(Leg7 l, Ctx c, String kind) {
        l.prologue(c, 0.15F, 0.15F, 0.15F);
        l.enable(DEPTH_TEST, kind.equals("depth"));
        if (kind.equals("depth")) l.quad(0, c.h * 0.4, c.w, c.h * 0.6, 10, 0.5F, 0.5F, 0.5F, 1);
        int id = c.list();
        GL11.glNewList(id, COMPILE);
        switch (kind) {
            case "blend" -> {
                l.enable(BLEND, true);
                l.blendFunc(ONE, ONE);
            }
            case "depth" -> {
                l.depthFunc(GREATER);
                l.depthMask(false);
            }
            case "color" -> l.color(0.9F, 0.4F, 0.1F, 1);
            case "texture" -> {
                l.enable(TEXTURE_2D, true);
                l.bind(c.tex.checker);
            }
            case "matrix" -> {
                l.translate(c.w * 0.1F, c.h * 0.1F, 0);
                l.rotate(10, 0, 0, 1);
            }
            case "fog" -> {
                l.enable(FOG, true);
                l.fogMode(LINEAR);
                l.fogStart(0);
                l.fogEnd(60);
                l.fogColor(0.9F, 0.9F, 0.2F, 1);
            }
            case "texgen" -> {
                l.enable(TEXTURE_2D, true);
                l.bind(c.tex.checker);
                l.texGenMode(S, OBJECT_LINEAR);
                l.texGenPlane(S, OBJECT_PLANE, 1F / 32, 0, 0, 0);
                l.texGenEnable(S, true);
            }
            case "alpha" -> {
                l.enable(TEXTURE_2D, true);
                l.bind(c.tex.ramp);
                l.enable(ALPHA_TEST, true);
                l.alphaFunc(GREATER, 0.6F);
            }
            case "cull" -> {
                l.enable(CULL_FACE, true);
                l.cullFace(BACK);
                l.frontFace(CW);
            }
            case "color_mask" -> l.colorMask(false, true, true, true);
            case "viewport" -> l.viewport(0, 0, c.w / 2, c.h / 2);
            default -> { // nested_state: a list that changes state and calls a list that relies on the state
                int inner = c.list();
                GL11.glEndList();
                GL11.glNewList(inner, COMPILE);
                l.quadPos(0, 0, c.w * 0.1, c.h * 0.1, 0);
                GL11.glEndList();
                GL11.glNewList(id, COMPILE);
                l.color(0.2F, 0.6F, 0.9F, 1);
                l.translate(c.w * 0.05F, c.h * 0.05F, 0);
                GL11.glCallList(inner);
            }
        }
        l.quadUv(c.w * 0.05, c.h * 0.05, c.w * 0.3, c.h * 0.45, -20, 0, 0, 1, 1);
        GL11.glEndList();
        l.color(1, 1, 1, 1);
        GL11.glCallList(id);
        l.push();
        l.translate(c.w * 0.3F, c.h * 0.0F, 0);
        GL11.glCallList(id);
        l.pop();
        l.quad(c.w * 0.65, c.h * 0.5, c.w * 0.95, c.h * 0.95, -20, 0.3F, 0.9F, 0.4F, 0.8F); // drawn under whatever state the list left
        // reset
        l.identity();
        ortho7(c);
        l.viewport(0, 0, c.w, c.h);
        l.colorMask(true, true, true, true);
        l.frontFace(CCW);
        l.enable(CULL_FACE, false);
        l.alphaFunc(GREATER, 0.1F);
        l.enable(ALPHA_TEST, false);
        l.texGenEnable(S, false);
        l.enable(FOG, false);
        l.enable(TEXTURE_2D, false);
        l.depthFunc(LEQUAL);
        l.depthMask(true);
        l.enable(DEPTH_TEST, false);
        resetBlend(l);
        l.color(1, 1, 1, 1);
    }

    // ---------------------------------------------------------------- 1.20.1: every format, mode and writing style of the vertex adapters

    private record Fmt(String name, com.mojang.blaze3d.vertex.VertexFormat format, boolean color, boolean uv, boolean normal) {}

    private static final String[] STYLES = {"chain", "instance", "raw", "bulk", "full"};

    private static void v20Matrix(List<Scenario> s) {
        Fmt[] fmts = {
                new Fmt("position", com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION, false, false, false),
                new Fmt("position_color", com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR, true, false, false),
                new Fmt("position_tex", com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX, false, true, false),
                new Fmt("position_tex_color", com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR, true, true, false),
                new Fmt("position_color_tex", com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, true, true, false)};
        com.mojang.blaze3d.vertex.VertexFormat.Mode[] modes = {com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
                com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLES, com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLE_STRIP,
                com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLE_FAN, com.mojang.blaze3d.vertex.VertexFormat.Mode.DEBUG_LINES,
                com.mojang.blaze3d.vertex.VertexFormat.Mode.DEBUG_LINE_STRIP};
        for (Fmt f : fmts) {
            for (var mode : modes) {
                boolean debugLines = mode == com.mojang.blaze3d.vertex.VertexFormat.Mode.DEBUG_LINES || mode == com.mojang.blaze3d.vertex.VertexFormat.Mode.DEBUG_LINE_STRIP;
                if (debugLines && f.uv()) continue; // the debug line modes are drawn with the position and position_color shaders only
                for (String style : STYLES) {
                    if (style.equals("full") && !f.color()) continue; // the one call vertex writes a colour
                    String name = "v20.m." + f.name() + "_" + mode.name().toLowerCase(java.util.Locale.ROOT) + "_" + style;
                    s.add(new Scenario(name, MODERN, c -> v20Draw(c, f, mode, style), c -> v20Draw(c, f, mode, "native")));
                }
            }
        }
        // colour calls: every overload, with values outside 0..1 (the float overloads truncate and wrap the same way in both versions)
        s.add(new Scenario("v20.m.color_overloads", MODERN, c -> v20Colors(c, false), c -> v20Colors(c, true)));
        // elements the format does not have are ignored (light, overlay and normal on a position-colour builder)
        s.add(new Scenario("v20.m.absent_elements", MODERN, c -> v20Absent(c, false), c -> v20Absent(c, true)));
        // the default colour over every format with a colour, chained and unchained
        for (Fmt f : fmts) {
            if (!f.color()) continue;
            s.add(new Scenario("v20.m.default_color_" + f.name(), MODERN, c -> v20Default(c, f, false), c -> v20Default(c, f, true)));
        }
    }

    private static void shader20(Ctx c, Fmt f) {
        prologue20(c);
        var fmt = f.format();
        if (fmt == com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION) {
            com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionShader);
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(0.3F, 0.8F, 0.6F, 1);
        } else if (fmt == com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX) {
            com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
        } else if (fmt == com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR) {
            com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader);
        } else if (fmt == com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP) {
            com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorTexLightmapShader);
            net.minecraft.client.Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer(); // binds the lightmap to unit 2
        }
        if (f.uv()) com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, c.tex.checker);
    }

    /** The vertices for a mode: a zigzag across the screen (fans and strips), or two shapes (lists). */
    private static double[][] v20Points(Ctx c, com.mojang.blaze3d.vertex.VertexFormat.Mode mode) {
        List<double[]> v = new ArrayList<>();
        switch (mode) {
            case TRIANGLE_FAN -> {
                double mx = c.w * 0.5, my = c.h * 0.5, r = c.h * 0.4;
                v.add(new double[] {mx, my});
                for (int i = 0; i <= 7; i++) {
                    double an = Math.PI * 2 * i / 7;
                    v.add(new double[] {mx + Math.cos(an) * r, my + Math.sin(an) * r});
                }
            }
            case QUADS -> {
                v.add(new double[] {c.w * 0.05, c.h * 0.9});
                v.add(new double[] {c.w * 0.45, c.h * 0.9});
                v.add(new double[] {c.w * 0.45, c.h * 0.1});
                v.add(new double[] {c.w * 0.05, c.h * 0.1});
                v.add(new double[] {c.w * 0.55, c.h * 0.9});
                v.add(new double[] {c.w * 0.95, c.h * 0.7});
                v.add(new double[] {c.w * 0.9, c.h * 0.1});
                v.add(new double[] {c.w * 0.6, c.h * 0.2});
            }
            case TRIANGLES -> {
                v.add(new double[] {c.w * 0.05, c.h * 0.9});
                v.add(new double[] {c.w * 0.45, c.h * 0.9});
                v.add(new double[] {c.w * 0.25, c.h * 0.1});
                v.add(new double[] {c.w * 0.55, c.h * 0.1});
                v.add(new double[] {c.w * 0.95, c.h * 0.5});
                v.add(new double[] {c.w * 0.6, c.h * 0.9});
            }
            default -> {
                for (int i = 0; i < 10; i++) v.add(new double[] {c.w * (0.05 + 0.1 * i), (i & 1) == 0 ? c.h * 0.85 : c.h * 0.15});
            }
        }
        return v.toArray(new double[0][]);
    }

    private static int argb20(int i, int n) {
        int r = 60 + 190 * i / Math.max(1, n - 1), g = 230 - 150 * i / Math.max(1, n - 1), b = 80 + (i * 53) % 160;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** One format, mode and writing style; "native" is the 1.21.1 reference. */
    static void v20Draw(Ctx c, Fmt f, com.mojang.blaze3d.vertex.VertexFormat.Mode mode, String style) {
        shader20(c, f);
        double[][] pts = v20Points(c, mode);
        int light = 0x00F000F0;
        if (style.equals("native")) {
            var b = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(mode, f.format());
            for (int i = 0; i < pts.length; i++) {
                b.addVertex((float) pts[i][0], (float) pts[i][1], 0);
                if (f.uv()) b.setUv((float) (pts[i][0] / 40), (float) (pts[i][1] / 40));
                if (f.color()) b.setColor(argb20(i, pts.length));
                if (f.format() == com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP) b.setLight(light);
            }
            draw21(b);
            return;
        }
        var t = tess20();
        t.begin(mode, f.format());
        if (style.equals("bulk")) {
            int size = f.format().getVertexSize();
            ByteBuffer buf = ByteBuffer.allocate(size * pts.length).order(ByteOrder.nativeOrder());
            for (int i = 0; i < pts.length; i++) {
                for (var e : f.format().getElements()) writeElement(buf, e, pts[i], argb20(i, pts.length), light);
            }
            buf.flip();
            t.putBulkData(buf);
        } else {
            for (int i = 0; i < pts.length; i++) {
                float x = (float) pts[i][0], y = (float) pts[i][1], u = (float) (pts[i][0] / 40), v = (float) (pts[i][1] / 40);
                int argb = argb20(i, pts.length);
                switch (style) {
                    case "chain" -> { // vertex(..) on the builder, the rest on the consumer it returned, in the format's order
                        com.mojang.blaze3d.vertex.VertexConsumer vc = t.vertex(x, y, 0);
                        for (var e : f.format().getElements()) {
                            if (e == com.mojang.blaze3d.vertex.VertexFormatElement.COLOR) vc = VertexCompat.color(vc, argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24);
                            else if (e == com.mojang.blaze3d.vertex.VertexFormatElement.UV0) vc = VertexCompat.uv(vc, u, v);
                            else if (e == com.mojang.blaze3d.vertex.VertexFormatElement.UV2) vc = VertexCompat.uv2(vc, light);
                        }
                        VertexCompat.endVertex(vc);
                    }
                    case "instance" -> { // every call on the builder itself
                        t.vertex(x, y, 0);
                        if (f.color()) t.color(argb);
                        if (f.uv()) t.uv(u, v);
                        if (f.format() == com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP) t.uv2(light & 0xFFFF, light >>> 16);
                        t.endVertex();
                    }
                    case "raw" -> {
                        for (var e : f.format().getElements()) {
                            if (e == com.mojang.blaze3d.vertex.VertexFormatElement.POSITION) {
                                t.putFloat(0, x);
                                t.putFloat(4, y);
                                t.putFloat(8, 0);
                            } else if (e == com.mojang.blaze3d.vertex.VertexFormatElement.COLOR) {
                                t.putByte(0, (byte) (argb >> 16));
                                t.putByte(1, (byte) (argb >> 8));
                                t.putByte(2, (byte) argb);
                                t.putByte(3, (byte) (argb >>> 24));
                            } else if (e == com.mojang.blaze3d.vertex.VertexFormatElement.UV0) {
                                t.putFloat(0, u);
                                t.putFloat(4, v);
                            } else if (e == com.mojang.blaze3d.vertex.VertexFormatElement.UV2) {
                                t.uvShort((short) (light & 0xFFFF), (short) (light >>> 16), 0);
                            }
                            t.nextElement();
                        }
                        t.endVertex();
                    }
                    default -> // "full": the one call vertex
                            t.vertex(x, y, 0, (argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, (argb >>> 24) / 255F, u, v, 0, light, 0, 0, 1);
                }
            }
        }
        CompatBufferBuilder.end(com.mojang.blaze3d.vertex.Tesselator.getInstance());
    }

    private static void writeElement(ByteBuffer buf, com.mojang.blaze3d.vertex.VertexFormatElement e, double[] p, int argb, int light) {
        if (e == com.mojang.blaze3d.vertex.VertexFormatElement.POSITION) buf.putFloat((float) p[0]).putFloat((float) p[1]).putFloat(0);
        else if (e == com.mojang.blaze3d.vertex.VertexFormatElement.COLOR) buf.put((byte) (argb >> 16)).put((byte) (argb >> 8)).put((byte) argb).put((byte) (argb >>> 24));
        else if (e == com.mojang.blaze3d.vertex.VertexFormatElement.UV0) buf.putFloat((float) (p[0] / 40)).putFloat((float) (p[1] / 40));
        else if (e == com.mojang.blaze3d.vertex.VertexFormatElement.UV2) buf.putShort((short) (light & 0xFFFF)).putShort((short) (light >>> 16));
        else buf.position(buf.position() + e.byteSize());
    }

    /** Every colour call (ints, floats, packed) including floats outside 0..1. */
    static void v20Colors(Ctx c, boolean reference) {
        prologue20(c);
        float[][] fs = {{0.2F, 0.9F, 0.4F, 1}, {1.0F, 0.0F, 0.5F, 0.5F}, {0.999F, 0.001F, 0.5F, 1}};
        if (reference) {
            var b = begin21(com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
            for (int k = 0; k < 3; k++) quad21f(b, k, c, fs[k]);
            quad21(b, cx0(c, 3, 5), c.h * 0.1, cx1(c, 3, 5), c.h * 0.9, 0x80E08020);
            for (double[] p : corners(cx0(c, 4, 5), c.h * 0.1, cx1(c, 4, 5), c.h * 0.9)) b.addVertex((float) p[0], (float) p[1], 0).setColor(30, 140, 250, 200);
            draw21(b);
            return;
        }
        var t = tess20();
        t.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        for (int k = 0; k < 3; k++) {
            for (double[] p : corners(cx0(c, k, 5), c.h * 0.1, cx1(c, k, 5), c.h * 0.9)) VertexCompat.endVertex(VertexCompat.color(t.vertex(p[0], p[1], 0), fs[k][0], fs[k][1], fs[k][2], fs[k][3]));
        }
        for (double[] p : corners(cx0(c, 3, 5), c.h * 0.1, cx1(c, 3, 5), c.h * 0.9)) VertexCompat.endVertex(VertexCompat.color(t.vertex(p[0], p[1], 0), 0x80E08020));
        for (double[] p : corners(cx0(c, 4, 5), c.h * 0.1, cx1(c, 4, 5), c.h * 0.9)) {
            t.vertex(p[0], p[1], 0);
            t.color(30, 140, 250, 200);
            t.endVertex();
        }
        CompatBufferBuilder.end(com.mojang.blaze3d.vertex.Tesselator.getInstance());
    }

    private static void quad21f(com.mojang.blaze3d.vertex.BufferBuilder b, int k, Ctx c, float[] f) {
        for (double[] p : corners(cx0(c, k, 5), c.h * 0.1, cx1(c, k, 5), c.h * 0.9)) b.addVertex((float) p[0], (float) p[1], 0).setColor(f[0], f[1], f[2], f[3]);
    }

    /** Light, overlay, normal and texture calls on a position-colour builder: 1.20.1 skipped elements the format did not have. */
    static void v20Absent(Ctx c, boolean reference) {
        prologue20(c);
        if (reference) {
            var b = begin21(com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
            quad21(b, c.w * 0.2, c.h * 0.2, c.w * 0.8, c.h * 0.8, 0xFFD05AA0);
            draw21(b);
            return;
        }
        var t = tess20();
        t.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        for (double[] p : corners(c.w * 0.2, c.h * 0.2, c.w * 0.8, c.h * 0.8)) {
            var vc = t.vertex(p[0], p[1], 0);
            vc = VertexCompat.uv(vc, 0.5F, 0.5F);
            vc = VertexCompat.color(vc, 208, 90, 160, 255);
            vc = VertexCompat.overlayCoords(vc, 0);
            vc = VertexCompat.uv2(vc, 0xF000F0);
            vc = VertexCompat.normal(vc, 0, 0, 1);
            VertexCompat.endVertex(vc);
        }
        CompatBufferBuilder.end(com.mojang.blaze3d.vertex.Tesselator.getInstance());
    }

    /** The default colour on a format with a colour: vertices that write none get it, chained or not; an explicit one wins. */
    static void v20Default(Ctx c, Fmt f, boolean reference) {
        shader20(c, f);
        int dflt = 0xFFE07830, own = 0xFF30D060;
        double[][][] quads = {corners(cx0(c, 0, 3), c.h * 0.1, cx1(c, 0, 3), c.h * 0.9), corners(cx0(c, 1, 3), c.h * 0.1, cx1(c, 1, 3), c.h * 0.9),
                corners(cx0(c, 2, 3), c.h * 0.1, cx1(c, 2, 3), c.h * 0.9)};
        boolean lm = f.format() == com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP;
        if (reference) {
            var b = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, f.format());
            for (int q = 0; q < 3; q++) {
                for (double[] p : quads[q]) {
                    b.addVertex((float) p[0], (float) p[1], 0).setColor(q == 2 ? own : dflt);
                    if (f.uv()) b.setUv((float) (p[0] / 40), (float) (p[1] / 40));
                    if (lm) b.setLight(0xF000F0);
                }
            }
            draw21(b);
            return;
        }
        var t = tess20();
        t.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, f.format());
        t.defaultColor(dflt >> 16 & 255, dflt >> 8 & 255, dflt & 255, 255);
        for (int q = 0; q < 3; q++) {
            for (double[] p : quads[q]) {
                com.mojang.blaze3d.vertex.VertexConsumer vc = t.vertex(p[0], p[1], 0);
                if (q == 2) vc = VertexCompat.color(vc, own);
                if (f.uv()) vc = VertexCompat.uv(vc, (float) (p[0] / 40), (float) (p[1] / 40));
                if (lm) vc = VertexCompat.uv2(vc, 0xF000F0);
                if (q == 1) t.endVertex();
                else VertexCompat.endVertex(vc);
            }
        }
        t.unsetDefaultColor();
        CompatBufferBuilder.end(com.mojang.blaze3d.vertex.Tesselator.getInstance());
    }
}
