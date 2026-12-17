package org.kylepitcock.legacyconnector.client.renderoracle;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plays a recorded legacy call trace ({@link RenderTrace.Op}) into the reference pipeline ({@link RefGl}). Raw GL calls map one to one;
 * the legacy helper classes are modelled after the original game's code, so the reference sees what the original game issued to OpenGL:
 * 1.7.10's Tessellator (colour and texture arrays only when set since the draw began), 1.12's GlStateManager (without its state cache:
 * the oracle's scenarios never rely on it), OpenGlHelper, both games' Framebuffer (creation leaves depth testing on, no texture bound and
 * the window bound; a clear binds the framebuffer with its viewport and returns to the window; framebufferRender draws an orthographic
 * quad and leaves those matrices behind) and the texture managers' binds.
 */
final class RefDriver {
    /** What the driver needs from the running game: textures by id or location and the identity of framebuffers. */
    interface Env {
        /** Pixels and sampling of the GL texture {@code id} (null: none or unknown). */
        RefGl.Tex textureById(int id);

        /** Pixels of the texture a 1.7.10 or 1.12.2 ResourceLocation binds (null: unknown). */
        RefGl.Tex textureByLocation(Object legacyLocation);

        /** Whether this legacy Framebuffer is the game's main one ({@code Minecraft.getFramebuffer()}). */
        boolean isMainFramebuffer(Object fb);

        /** The GL framebuffer object and colour texture ids of a legacy Framebuffer now (-1: none). */
        int fboOf(Object fb);

        int textureOf(Object fb);

        /** The ids of the game's main framebuffer (binding it is binding the window). */
        int mainFboId();

        int mainTextureId();
    }

    /** A legacy Framebuffer as the original game drew it. */
    static final class RefFb {
        final Object key;
        RefGl.Target target;
        RefGl.Tex tex;
        float[] color = {1, 1, 1, 0};
        boolean depth;
        int w, h;
        final boolean main;

        RefFb(Object key, boolean main) {
            this.key = key;
            this.main = main;
        }
    }

    /** 1.7.10 Tessellator state. */
    private static final class T7 {
        boolean hasColor, hasTex, colorDisabled;
        int mode = 7;
        int r = 255, g = 255, b = 255, a = 255;
        double u, v, xo, yo, zo;
        final List<double[]> pos = new ArrayList<>();
        final List<float[]> col = new ArrayList<>();
        final List<float[]> uv = new ArrayList<>();
    }

    /** A 1.12.2 vertex buffer as the uploader saw it (converted at record time). */
    record BufferDraw(int mode, double[] pos, float[] color, float[] uv, String unsupported) {}

    private final RefGl gl;
    private final Env env;
    final Map<Object, RefFb> fbs = new IdentityHashMap<>();
    private final Map<Object, T7> tessellators = new IdentityHashMap<>();
    private final RefFb mainFb;
    private final Map<Integer, RefGl.Tex> texById = new java.util.HashMap<>();

    RefDriver(RefGl gl, Env env) {
        this.gl = gl;
        this.env = env;
        this.mainFb = new RefFb(null, true);
        mainFb.target = gl.main;
        mainFb.tex = new RefGl.Tex("main", gl.main);
        mainFb.w = gl.main.w;
        mainFb.h = gl.main.h;
        mainFb.depth = true;
    }

    void run(List<RenderTrace.Op> ops) {
        for (RenderTrace.Op op : ops) {
            try {
                apply(op.name(), op.args());
            } catch (RuntimeException e) {
                gl.unsupported.add("reference failed on " + op + ": " + e);
            }
        }
        if (gl.inBegin()) gl.notes.add("a glBegin was never ended");
    }

    // ---------------------------------------------------------------- argument helpers

    private static int i(Object o) {
        if (o instanceof Number n) return n.intValue();
        if (o instanceof Boolean b) return b ? 1 : 0;
        if (o instanceof Enum<?> e) return enumValue(e);
        throw new IllegalArgumentException("not an int: " + o);
    }

    private static double d(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        throw new IllegalArgumentException("not a number: " + o);
    }

    private static float f(Object o) {
        return (float) d(o);
    }

    private static boolean z(Object o) {
        return o instanceof Boolean b ? b : i(o) != 0;
    }

    /** The GL value of a 1.12 GlStateManager enum constant (SourceFactor.factor, CullFace.mode, FogMode.capabilityId, LogicOp.opcode). */
    private static int enumValue(Enum<?> e) {
        for (String name : new String[] {"factor", "mode", "capabilityId", "opcode"}) {
            try {
                java.lang.reflect.Field f = e.getClass().getField(name);
                return f.getInt(e);
            } catch (ReflectiveOperationException ignored) {
                // next name
            }
        }
        if (e.getDeclaringClass().getSimpleName().equals("TexGen")) return RefGl.GL_S + e.ordinal();
        throw new IllegalArgumentException("enum without GL value: " + e);
    }

    private static double[] doubles(Object o) {
        if (o instanceof double[] d) return d.clone();
        if (o instanceof float[] f) {
            double[] out = new double[f.length];
            for (int k = 0; k < f.length; k++) out[k] = f[k];
            return out;
        }
        if (o instanceof int[] n) {
            double[] out = new double[n.length];
            for (int k = 0; k < n.length; k++) out[k] = n[k];
            return out;
        }
        throw new IllegalArgumentException("not an array: " + o);
    }

    private static float[] floats(Object o) {
        double[] d = doubles(o);
        float[] out = new float[d.length];
        for (int k = 0; k < d.length; k++) out[k] = (float) d[k];
        return out;
    }

    private static float sb(Object o) {
        return (2 * (byte) i(o) + 1) / 255.0F;
    }

    private static float ub(Object o) {
        return ((byte) i(o) & 255) / 255.0F;
    }

    // ---------------------------------------------------------------- dispatch

    private void apply(String name, Object[] a) {
        int dot = name.indexOf('.');
        String owner = name.substring(0, dot), m = name.substring(dot + 1);
        switch (owner) {
            case "GL11", "GL13", "GL14", "GL30" -> gl(m, a);
            case "GSM" -> gsm(m, a);
            case "OGH" -> ogh(m, a);
            case "T7" -> tessellator(m, a);
            case "BB" -> bufferDraw(a);
            case "VB" -> bufferDraw(new Object[] {a[1] instanceof byte[] bytes ? Convert1122.decode(java.nio.ByteBuffer.wrap(bytes), a[0], i(a[2]), i(a[3]), false)
                    : new BufferDraw(0, new double[0], null, null, null)});
            case "RC" -> {
                // the emulation's own events (batch flushes): nothing to draw
            }
            case "TM" -> textureManager(a);
            case "FB7", "FB12" -> framebuffer(m, a, owner.equals("FB12"));
            default -> gl.unsupported.add("unknown op " + name);
        }
    }

    private void gl(String m, Object[] a) {
        switch (m) {
            case "glEnable" -> {
                int cap = i(a[0]);
                gl.cmd(g -> g.enable(cap, true));
            }
            case "glDisable" -> {
                int cap = i(a[0]);
                gl.cmd(g -> g.enable(cap, false));
            }
            case "glBlendFunc" -> {
                int s = i(a[0]), dd = i(a[1]);
                gl.cmd(g -> g.blendFunc(s, dd, s, dd));
            }
            case "glBlendFuncSeparate" -> {
                int s = i(a[0]), dd = i(a[1]), sa = i(a[2]), da = i(a[3]);
                gl.cmd(g -> g.blendFunc(s, dd, sa, da));
            }
            case "glBlendEquation" -> {
                int e = i(a[0]);
                gl.cmd(g -> g.blendEquation(e, e));
            }
            case "glBlendEquationSeparate" -> {
                int e = i(a[0]), ea = i(a[1]);
                gl.cmd(g -> g.blendEquation(e, ea));
            }
            case "glBlendColor" -> {
                float[] c = {f(a[0]), f(a[1]), f(a[2]), f(a[3])};
                gl.cmd(g -> g.blendColor = new float[] {RefGl.clamp(c[0]), RefGl.clamp(c[1]), RefGl.clamp(c[2]), RefGl.clamp(c[3])});
            }
            case "glAlphaFunc" -> {
                int fn = i(a[0]);
                float ref = f(a[1]);
                gl.cmd(g -> {
                    g.alphaFunc = fn;
                    g.alphaRef = ref;
                });
            }
            case "glDepthMask" -> {
                boolean on = z(a[0]);
                gl.cmd(g -> g.depthMask = on);
            }
            case "glDepthFunc" -> {
                int fn = i(a[0]);
                gl.cmd(g -> g.depthFunc = fn);
            }
            case "glColorMask" -> {
                boolean[] mk = {z(a[0]), z(a[1]), z(a[2]), z(a[3])};
                gl.cmd(g -> System.arraycopy(mk, 0, g.colorMask, 0, 4));
            }
            case "glClear" -> {
                int mask = i(a[0]);
                gl.cmd(g -> g.clear(mask));
            }
            case "glClearColor" -> {
                float[] c = {RefGl.clamp(f(a[0])), RefGl.clamp(f(a[1])), RefGl.clamp(f(a[2])), RefGl.clamp(f(a[3]))};
                gl.cmd(g -> g.clearColor = c);
            }
            case "glClearDepth" -> {
                double v = d(a[0]);
                gl.cmd(g -> g.clearDepth = v);
            }
            case "glShadeModel" -> {
                int v = i(a[0]);
                gl.cmd(g -> g.shadeModel = v);
            }
            case "glCullFace" -> {
                int v = i(a[0]);
                gl.cmd(g -> g.cullFace = v);
            }
            case "glFrontFace" -> {
                int v = i(a[0]);
                gl.cmd(g -> g.frontFace = v);
            }
            case "glPolygonMode" -> {
                int v = i(a[1]);
                gl.cmd(g -> g.polygonMode = v);
            }
            case "glLineWidth" -> {
                float v = f(a[0]);
                gl.cmd(g -> g.lineWidth = v);
            }
            case "glViewport" -> {
                int[] v = {i(a[0]), i(a[1]), i(a[2]), i(a[3])};
                gl.cmd(g -> g.viewport = v);
            }
            case "glScissor" -> {
                int[] v = {i(a[0]), i(a[1]), i(a[2]), i(a[3])};
                gl.cmd(g -> g.scissor = v);
            }
            case "glLogicOp", "glStencilFunc", "glStencilMask", "glStencilOp", "glClearStencil", "glClipPlane", "glHint", "glLineStipple",
                 "glColorMaterial", "glNormal3f", "glNormal3d", "glNormal3b", "glNormal3i", "glLight", "glMaterial", "glLightModel" -> {
                // only matters through a capability this reference flags when it is enabled
            }
            case "glFog" -> {
                int p = i(a[0]);
                float[] v = floats(a[1]);
                gl.cmd(g -> g.fogParam(p, v));
            }
            case "glFogf", "glFogi" -> {
                int p = i(a[0]);
                float v = f(a[1]);
                gl.cmd(g -> g.fogParam(p, new float[] {v}));
            }
            case "glTexGeni", "glTexGenf" -> {
                int c = i(a[0]), p = i(a[1]), v = (int) d(a[2]);
                if (p == RefGl.GL_TEXTURE_GEN_MODE) gl.cmd(g -> g.texGenMode(c, v));
            }
            case "glTexGen" -> {
                int c = i(a[0]), p = i(a[1]);
                double[] v = doubles(a[2]);
                if (p == RefGl.GL_TEXTURE_GEN_MODE) gl.cmd(g -> g.texGenMode(c, (int) v[0]));
                else gl.cmd(g -> g.texGenPlane(c, p, v));
            }
            case "glTexEnv", "glTexEnvi", "glTexEnvf" -> {
                int target = i(a[0]), p = i(a[1]);
                Object v = a[2];
                int val = v instanceof Number n ? n.intValue() : (int) doubles(v)[0];
                if (target == RefGl.GL_TEXTURE_ENV && p == RefGl.GL_TEXTURE_ENV_MODE) gl.cmd(g -> g.texEnvMode = val);
            }
            case "glTexParameteri", "glTexParameterf" -> {
                int p = i(a[1]);
                double v = d(a[2]);
                gl.cmd(g -> g.texParameter(p, v));
            }
            case "glTexParameter" -> {
                int p = i(a[1]);
                double v = doubles(a[2])[0];
                gl.cmd(g -> g.texParameter(p, v));
            }
            case "glBindTexture" -> bindTextureId(i(a[1]));
            case "glActiveTexture" -> {
                int u = i(a[0]);
                gl.cmd(g -> g.activeTexture(u));
            }
            case "glMultiTexCoord2f" -> {
                int u = i(a[0]);
                float s = f(a[1]), t = f(a[2]);
                if (u == RefGl.GL_TEXTURE0) gl.cmd(g -> g.texCoord = new float[] {s, t, 0, 1});
            }
            case "glCopyTexSubImage2D", "glCopyTexImage2D", "glTexImage2D", "glTexSubImage2D" -> gl.unsupported.add(m + " (texture uploads and copies)");
            case "glMatrixMode" -> {
                int v = i(a[0]);
                gl.cmd(g -> g.matrixMode(v));
            }
            case "glLoadIdentity" -> gl.cmd(RefGl::loadIdentity);
            case "glLoadMatrix" -> {
                double[] v = doubles(a[0]);
                gl.cmd(g -> g.loadMatrix(v));
            }
            case "glMultMatrix" -> {
                double[] v = doubles(a[0]);
                gl.cmd(g -> g.multMatrix(v));
            }
            case "glPushMatrix" -> gl.cmd(RefGl::pushMatrix);
            case "glPopMatrix" -> gl.cmd(RefGl::popMatrix);
            case "glTranslatef", "glTranslated" -> {
                double x = d(a[0]), y = d(a[1]), zz = d(a[2]);
                gl.cmd(g -> g.translate(x, y, zz));
            }
            case "glScalef", "glScaled" -> {
                double x = d(a[0]), y = d(a[1]), zz = d(a[2]);
                gl.cmd(g -> g.scale(x, y, zz));
            }
            case "glRotatef", "glRotated" -> {
                double an = d(a[0]), x = d(a[1]), y = d(a[2]), zz = d(a[3]);
                gl.cmd(g -> g.rotate(an, x, y, zz));
            }
            case "glOrtho" -> {
                double[] v = {d(a[0]), d(a[1]), d(a[2]), d(a[3]), d(a[4]), d(a[5])};
                gl.cmd(g -> g.ortho(v[0], v[1], v[2], v[3], v[4], v[5]));
            }
            case "glFrustum" -> {
                double[] v = {d(a[0]), d(a[1]), d(a[2]), d(a[3]), d(a[4]), d(a[5])};
                gl.cmd(g -> g.frustum(v[0], v[1], v[2], v[3], v[4], v[5]));
            }
            case "glColor4f", "glColor4d" -> color(f(a[0]), f(a[1]), f(a[2]), f(a[3]));
            case "glColor3f", "glColor3d" -> color(f(a[0]), f(a[1]), f(a[2]), 1);
            case "glColor4ub" -> color(ub(a[0]), ub(a[1]), ub(a[2]), ub(a[3]));
            case "glColor3ub" -> color(ub(a[0]), ub(a[1]), ub(a[2]), 1);
            case "glColor4b" -> color(sb(a[0]), sb(a[1]), sb(a[2]), sb(a[3]));
            case "glColor3b" -> color(sb(a[0]), sb(a[1]), sb(a[2]), 1);
            case "glTexCoord2f", "glTexCoord2d", "glTexCoord2i", "glTexCoord2s" -> {
                float s = f(a[0]), t = f(a[1]);
                gl.cmd(g -> g.texCoord = new float[] {s, t, 0, 1});
            }
            case "glBegin" -> {
                int mode = i(a[0]);
                gl.cmd(g -> g.begin(mode));
            }
            case "glEnd" -> gl.cmd(RefGl::end);
            case "glVertex2f", "glVertex2i", "glVertex2d", "glVertex2s" -> vertex(d(a[0]), d(a[1]), 0);
            case "glVertex3f", "glVertex3d", "glVertex3i", "glVertex3s" -> vertex(d(a[0]), d(a[1]), d(a[2]));
            case "glVertex4f", "glVertex4d" -> {
                double w = d(a[3]);
                if (w != 1) gl.notes.add("glVertex4 with w != 1 divided on the CPU");
                vertex(d(a[0]) / w, d(a[1]) / w, d(a[2]) / w);
            }
            case "glPushAttrib" -> {
                int mask = i(a[0]);
                gl.cmd(g -> g.pushAttrib(mask));
            }
            case "glPopAttrib" -> gl.cmd(RefGl::popAttrib);
            case "glNewList" -> gl.newList(i(a[0]), i(a[1]) == 4865 ? RefGl.GL_COMPILE_AND_EXECUTE : RefGl.GL_COMPILE);
            case "glEndList" -> gl.endList();
            case "glDeleteLists" -> gl.deleteLists(i(a[0]), i(a[1]));
            case "glCallList" -> {
                int id = i(a[0]);
                gl.cmd(g -> g.callList(id));
            }
            case "glListBase" -> {
                int base = i(a[0]);
                gl.cmd(g -> g.listBase = base);
            }
            case "glCallLists" -> {
                double[] ids = a[0] instanceof byte[] b ? unsignedBytes(b) : a[0] instanceof short[] s ? unsignedShorts(s) : doubles(a[0]);
                gl.cmd(g -> {
                    for (double id : ids) g.callList(g.listBase + (int) id);
                });
            }
            case "glBindFramebuffer" -> bindFramebufferId(i(a[1]));
            default -> gl.unsupported.add("GL call without a reference model: " + m);
        }
    }

    private static double[] unsignedBytes(byte[] b) {
        double[] out = new double[b.length];
        for (int k = 0; k < b.length; k++) out[k] = b[k] & 255;
        return out;
    }

    private static double[] unsignedShorts(short[] s) {
        double[] out = new double[s.length];
        for (int k = 0; k < s.length; k++) out[k] = s[k] & 0xFFFF;
        return out;
    }

    private void color(float r, float g, float b, float al) {
        gl.cmd(x -> x.color = new float[] {r, g, b, al});
    }

    private void vertex(double x, double y, double zz) {
        gl.cmd(g -> g.vertex(x, y, zz));
    }

    private void bindTextureId(int id) {
        RefGl.Tex t = textureForId(id);
        if (id != 0 && t == null) gl.unsupported.add("texture " + id + " could not be read back");
        gl.cmd(g -> g.bindTexture(t));
    }

    private RefGl.Tex textureForId(int id) {
        if (id == 0) return null;
        for (RefFb fb : fbs.values()) if (fb.tex != null && env.textureOf(fb.key) == id) return fb.tex;
        if (id == env.mainTextureId()) return mainFb.tex;
        return texById.computeIfAbsent(id, env::textureById);
    }

    private void bindFramebufferId(int id) {
        if (id == 0 || id == env.mainFboId()) {
            gl.target = gl.main;
            return;
        }
        for (RefFb fb : fbs.values()) {
            if (env.fboOf(fb.key) == id) {
                gl.target = fb.target;
                return;
            }
        }
        gl.unsupported.add("binding framebuffer object " + id + " the reference does not know");
    }

    // ---------------------------------------------------------------- 1.12.2 GlStateManager

    private void gsm(String m, Object[] a) {
        switch (m) {
            case "pushAttrib" -> gl("glPushAttrib", new Object[] {8256});
            case "popAttrib" -> gl("glPopAttrib", a);
            case "disableAlpha" -> gl("glDisable", new Object[] {RefGl.GL_ALPHA_TEST});
            case "enableAlpha" -> gl("glEnable", new Object[] {RefGl.GL_ALPHA_TEST});
            case "alphaFunc" -> gl("glAlphaFunc", a);
            case "enableLighting" -> gl("glEnable", new Object[] {RefGl.GL_LIGHTING});
            case "disableLighting" -> gl("glDisable", new Object[] {RefGl.GL_LIGHTING});
            case "enableLight", "disableLight", "enableColorMaterial", "disableColorMaterial", "colorMaterial", "glLight", "glLightModel",
                 "glNormal3f", "enableNormalize", "disableNormalize", "enableRescaleNormal", "disableRescaleNormal", "resetColor",
                 "enablePolygonOffset", "disablePolygonOffset", "doPolygonOffset", "colorLogicOp", "getFloat", "glGetTexImage" -> {
                // no effect on this reference's output (see RefGl)
            }
            case "disableDepth" -> gl("glDisable", new Object[] {RefGl.GL_DEPTH_TEST});
            case "enableDepth" -> gl("glEnable", new Object[] {RefGl.GL_DEPTH_TEST});
            case "depthFunc" -> gl("glDepthFunc", a);
            case "depthMask" -> gl("glDepthMask", a);
            case "disableBlend" -> gl("glDisable", new Object[] {RefGl.GL_BLEND});
            case "enableBlend" -> gl("glEnable", new Object[] {RefGl.GL_BLEND});
            case "blendFunc" -> gl("glBlendFunc", new Object[] {i(a[0]), i(a[1])});
            case "tryBlendFuncSeparate" -> gl("glBlendFuncSeparate", new Object[] {i(a[0]), i(a[1]), i(a[2]), i(a[3])});
            case "glBlendEquation" -> gl("glBlendEquation", a);
            case "enableOutlineMode", "disableOutlineMode" -> gl.unsupported.add("GlStateManager outline mode (texture combiners)");
            case "enableFog" -> gl("glEnable", new Object[] {RefGl.GL_FOG});
            case "disableFog" -> gl("glDisable", new Object[] {RefGl.GL_FOG});
            case "setFog" -> gl("glFogi", new Object[] {RefGl.GL_FOG_MODE, i(a[0])});
            case "setFogDensity" -> gl("glFogf", new Object[] {RefGl.GL_FOG_DENSITY, a[0]});
            case "setFogStart" -> gl("glFogf", new Object[] {RefGl.GL_FOG_START, a[0]});
            case "setFogEnd" -> gl("glFogf", new Object[] {RefGl.GL_FOG_END, a[0]});
            case "glFog", "glFogi", "glPolygonMode", "glTexEnv", "glTexEnvi", "glTexEnvf", "glTexParameterf", "glTexParameteri", "glTexCoord2f",
                 "glVertex3f", "glBegin", "glEnd", "glLineWidth", "glDeleteLists", "glNewList", "glEndList", "glTexImage2D", "glTexSubImage2D",
                 "glCopyTexSubImage2D" -> gl(m, a);
            case "matrixMode" -> gl("glMatrixMode", a);
            case "loadIdentity" -> gl("glLoadIdentity", a);
            case "pushMatrix" -> gl("glPushMatrix", a);
            case "popMatrix" -> gl("glPopMatrix", a);
            case "enableCull" -> gl("glEnable", new Object[] {RefGl.GL_CULL_FACE});
            case "disableCull" -> gl("glDisable", new Object[] {RefGl.GL_CULL_FACE});
            case "cullFace" -> gl("glCullFace", new Object[] {i(a[0])});
            case "enableColorLogic" -> gl("glEnable", new Object[] {RefGl.GL_COLOR_LOGIC_OP});
            case "disableColorLogic" -> gl("glDisable", new Object[] {RefGl.GL_COLOR_LOGIC_OP});
            case "enableTexGenCoord" -> gl("glEnable", new Object[] {RefGl.GL_TEXTURE_GEN_S + i(a[0]) - RefGl.GL_S});
            case "disableTexGenCoord" -> gl("glDisable", new Object[] {RefGl.GL_TEXTURE_GEN_S + i(a[0]) - RefGl.GL_S});
            case "texGen" -> {
                if (a.length == 2) gl("glTexGeni", new Object[] {i(a[0]), RefGl.GL_TEXTURE_GEN_MODE, i(a[1])});
                else gl("glTexGen", new Object[] {i(a[0]), i(a[1]), a[2]});
            }
            case "setActiveTexture" -> gl("glActiveTexture", a);
            case "enableTexture2D" -> gl("glEnable", new Object[] {RefGl.GL_TEXTURE_2D});
            case "disableTexture2D" -> gl("glDisable", new Object[] {RefGl.GL_TEXTURE_2D});
            case "bindTexture" -> bindTextureId(i(a[0]));
            case "shadeModel" -> gl("glShadeModel", a);
            case "viewport" -> gl("glViewport", a);
            case "colorMask" -> gl("glColorMask", a);
            case "clearDepth" -> gl("glClearDepth", a);
            case "clearColor" -> gl("glClearColor", a);
            case "clear" -> gl("glClear", a);
            case "ortho" -> gl("glOrtho", a);
            case "rotate" -> {
                if (a.length == 4) gl("glRotatef", a);
                else gl("glMultMatrix", new Object[] {quaternion(a[0])});
            }
            case "scale" -> gl("glScaled", a);
            case "translate" -> gl("glTranslated", a);
            case "multMatrix" -> gl("glMultMatrix", a);
            case "color" -> gl(a.length == 4 ? "glColor4f" : "glColor3f", a);
            case "callList" -> gl("glCallList", a);
            case "enableBlendProfile" -> blendProfile(String.valueOf(a[0]), true);
            case "disableBlendProfile" -> blendProfile(String.valueOf(a[0]), false);
            default -> gl.unsupported.add("GlStateManager call without a reference model: " + m);
        }
    }

    private static double[] quaternion(Object q) {
        double x, y, zz, w;
        try {
            Class<?> c = q.getClass();
            x = c.getField("x").getFloat(q);
            y = c.getField("y").getFloat(q);
            zz = c.getField("z").getFloat(q);
            w = c.getField("w").getFloat(q);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("quaternion " + q, e);
        }
        double f = x * x, f1 = x * y, f2 = x * zz, f3 = x * w, f4 = y * y, f5 = y * zz, f6 = y * w, f7 = zz * zz, f8 = zz * w;
        return new double[] {1 - 2 * (f4 + f7), 2 * (f1 + f8), 2 * (f2 - f6), 0, 2 * (f1 - f8), 1 - 2 * (f + f7), 2 * (f5 + f3), 0,
                2 * (f2 + f6), 2 * (f5 - f3), 1 - 2 * (f + f4), 0, 0, 0, 0, 1};
    }

    /** 1.12.2 GlStateManager.Profile, as the original enum applied it. */
    private void blendProfile(String profile, boolean apply) {
        switch (profile) {
            case "DEFAULT" -> {
                if (!apply) return;
                gsm("disableAlpha", new Object[0]);
                gl("glAlphaFunc", new Object[] {519, 0.0F});
                gsm("disableLighting", new Object[0]);
                gsm("disableColorMaterial", new Object[0]);
                gsm("enableBlend", new Object[0]);
                gl("glBlendFuncSeparate", new Object[] {770, 771, 1, 0});
                gsm("enableDepth", new Object[0]);
                gl("glDepthFunc", new Object[] {515});
                gl("glDepthMask", new Object[] {true});
                gsm("disableCull", new Object[0]);
                gsm("enableTexture2D", new Object[0]);
                gl("glColor4f", new Object[] {1.0F, 1.0F, 1.0F, 1.0F});
            }
            case "PLAYER_SKIN" -> {
                if (apply) {
                    gsm("enableBlend", new Object[0]);
                    gl("glBlendFuncSeparate", new Object[] {770, 771, 1, 0});
                } else {
                    gsm("disableBlend", new Object[0]);
                }
            }
            case "TRANSPARENT_MODEL" -> {
                if (apply) {
                    gl("glColor4f", new Object[] {1.0F, 1.0F, 1.0F, 0.15F});
                    gl("glDepthMask", new Object[] {false});
                    gsm("enableBlend", new Object[0]);
                    gl("glBlendFunc", new Object[] {770, 771});
                    gl("glAlphaFunc", new Object[] {516, 0.003921569F});
                } else {
                    gsm("disableBlend", new Object[0]);
                    gl("glAlphaFunc", new Object[] {516, 0.1F});
                    gl("glDepthMask", new Object[] {true});
                }
            }
            default -> gl.unsupported.add("blend profile " + profile);
        }
    }

    // ---------------------------------------------------------------- OpenGlHelper (both versions)

    private void ogh(String m, Object[] a) {
        switch (m) {
            case "setActiveTexture" -> gl("glActiveTexture", a);
            case "setClientActiveTexture", "setLightmapTextureCoords" -> {
                // the client unit only selects arrays; the lightmap unit's coordinates do not reach this reference (no lightmap)
            }
            case "glBlendFunc" -> gl("glBlendFuncSeparate", a);
            case "func_153171_g", "glBindFramebuffer" -> bindFramebufferId(i(a[1]));
            case "glUseProgram" -> {
                int id = i(a[0]);
                RefGl.ProgramModel model = id == 0 ? null : RefGl.PROGRAM_MODELS.get(id);
                gl.cmd(g -> {
                    g.shader = model;
                    g.program = id != 0 && model == null;
                });
            }
            default -> gl.unsupported.add("OpenGlHelper call without a reference model: " + m);
        }
    }

    // ---------------------------------------------------------------- texture managers

    private void textureManager(Object[] a) {
        Object what = a[0];
        if (what instanceof Integer id) {
            bindTextureId(id);
            return;
        }
        if (what == null) return; // the shim keeps the previous texture, as 1.7.10 did for a null location (its NPE aside)
        if (what instanceof String) {
            gl.unsupported.add("texture bound by a 1.5.2 path");
            return;
        }
        RefGl.Tex t = env.textureByLocation(what);
        if (t == null) gl.unsupported.add("texture " + what + " could not be read back");
        gl.cmd(g -> g.bindTexture(t));
    }

    // ---------------------------------------------------------------- 1.7.10 Tessellator

    private T7 tess(Object key) {
        return tessellators.computeIfAbsent(key, k -> new T7());
    }

    private void tessellator(String m, Object[] a) {
        T7 t = tess(a[0]);
        switch (m) {
            case "startDrawingQuads" -> start(t, 7);
            case "startDrawing" -> start(t, i(a[1]));
            case "setTextureUV" -> {
                t.hasTex = true;
                t.u = d(a[1]);
                t.v = d(a[2]);
            }
            case "setBrightness", "setNormal", "reset" -> {
                if (m.equals("reset")) {
                    t.pos.clear();
                    t.col.clear();
                    t.uv.clear();
                }
            }
            case "setColorOpaque_F" -> setColor(t, (int) (f(a[1]) * 255), (int) (f(a[2]) * 255), (int) (f(a[3]) * 255), 255);
            case "setColorRGBA_F" -> setColor(t, (int) (f(a[1]) * 255), (int) (f(a[2]) * 255), (int) (f(a[3]) * 255), (int) (f(a[4]) * 255));
            case "setColorOpaque" -> setColor(t, i(a[1]), i(a[2]), i(a[3]), 255);
            case "setColorRGBA" -> setColor(t, i(a[1]), i(a[2]), i(a[3]), i(a[4]));
            case "func_154352_a" -> setColor(t, i(a[1]) & 255, i(a[2]) & 255, i(a[3]) & 255, 255);
            case "setColorOpaque_I" -> {
                int c = i(a[1]);
                setColor(t, c >> 16 & 255, c >> 8 & 255, c & 255, 255);
            }
            case "setColorRGBA_I" -> {
                int c = i(a[1]);
                setColor(t, c >> 16 & 255, c >> 8 & 255, c & 255, i(a[2]));
            }
            case "disableColor" -> t.colorDisabled = true;
            case "setTranslation" -> {
                t.xo = d(a[1]);
                t.yo = d(a[2]);
                t.zo = d(a[3]);
            }
            case "addTranslation" -> {
                t.xo += f(a[1]);
                t.yo += f(a[2]);
                t.zo += f(a[3]);
            }
            case "addVertexWithUV" -> {
                t.hasTex = true;
                t.u = d(a[4]);
                t.v = d(a[5]);
                addVertex(t, d(a[1]), d(a[2]), d(a[3]));
            }
            case "addVertex" -> addVertex(t, d(a[1]), d(a[2]), d(a[3]));
            case "draw" -> drawTessellator(t);
            default -> gl.unsupported.add("Tessellator call without a reference model: " + m);
        }
    }

    private static void start(T7 t, int mode) {
        t.mode = mode;
        t.hasColor = t.hasTex = t.colorDisabled = false;
        t.pos.clear();
        t.col.clear();
        t.uv.clear();
    }

    /** 1.7.10 Tessellator.setColorRGBA: ignored once disabled, channels clamped to 0..255. */
    private static void setColor(T7 t, int r, int g, int b, int a) {
        if (t.colorDisabled) return;
        t.r = Math.max(0, Math.min(255, r));
        t.g = Math.max(0, Math.min(255, g));
        t.b = Math.max(0, Math.min(255, b));
        t.a = Math.max(0, Math.min(255, a));
        t.hasColor = true;
    }

    private static void addVertex(T7 t, double x, double y, double z) {
        t.pos.add(new double[] {x + t.xo, y + t.yo, z + t.zo});
        t.col.add(new float[] {t.r / 255.0F, t.g / 255.0F, t.b / 255.0F, t.a / 255.0F});
        t.uv.add(new float[] {(float) t.u, (float) t.v});
    }

    private void drawTessellator(T7 t) {
        int n = t.pos.size();
        double[] p = new double[n * 3];
        float[] c = t.hasColor ? new float[n * 4] : null, uv = t.hasTex ? new float[n * 2] : null;
        for (int k = 0; k < n; k++) {
            System.arraycopy(t.pos.get(k), 0, p, k * 3, 3);
            if (c != null) System.arraycopy(t.col.get(k), 0, c, k * 4, 4);
            if (uv != null) System.arraycopy(t.uv.get(k), 0, uv, k * 2, 2);
        }
        RefGl.Draw d = new RefGl.Draw(t.mode, p, c, uv);
        // 1.7.10 Tessellator.draw ends with reset(): the flags stay until the next startDrawing
        t.pos.clear();
        t.col.clear();
        t.uv.clear();
        if (n > 0) gl.cmd(g -> g.draw(d));
    }

    // ---------------------------------------------------------------- 1.12.2 vertex buffers

    private void bufferDraw(Object[] a) {
        if (!(a[0] instanceof BufferDraw b)) {
            gl.unsupported.add("vertex buffer that was not converted: " + a[0]);
            return;
        }
        if (b.unsupported() != null) {
            gl.unsupported.add(b.unsupported());
            return;
        }
        if (b.pos().length == 0) return;
        RefGl.Draw d = new RefGl.Draw(b.mode(), b.pos(), b.color(), b.uv());
        gl.cmd(g -> g.draw(d));
    }

    // ---------------------------------------------------------------- framebuffers (1.7.10 and 1.12.2, same original code)

    RefFb fb(Object key) {
        RefFb fb = fbs.get(key);
        if (fb == null) {
            if (env.isMainFramebuffer(key)) return mainFb;
            fb = new RefFb(key, false);
            fbs.put(key, fb);
        }
        return fb;
    }

    private void framebuffer(String m, Object[] a, boolean v1122) {
        RefFb fb = fb(a[0]);
        switch (m) {
            case "<init>" -> {
                fb.depth = z(a[3]);
                createBind(fb, i(a[1]), i(a[2]));
            }
            case "createBindFramebuffer" -> createBind(fb, i(a[1]), i(a[2]));
            case "createFramebuffer" -> create(fb, i(a[1]), i(a[2]));
            case "deleteFramebuffer" -> {
                if (fb.main) return;
                bindTextureId(0);
                gl.target = gl.main;
                fb.target = null;
                fb.tex = null;
            }
            case "setFramebufferFilter" -> {
                if (fb.tex != null) {
                    fb.tex.minFilter = fb.tex.magFilter = i(a[1]);
                    fb.tex.wrapS = fb.tex.wrapT = RefGl.GL_CLAMP;
                }
                gl.cmd(g -> g.bindTexture(null));
            }
            case "bindFramebufferTexture" -> {
                RefGl.Tex t = fb.tex;
                gl.cmd(g -> g.bindTexture(t));
            }
            case "unbindFramebufferTexture" -> gl.cmd(g -> g.bindTexture(null));
            case "bindFramebuffer" -> bind(fb, z(a[1]));
            case "unbindFramebuffer" -> gl.target = gl.main;
            case "setFramebufferColor" -> fb.color = new float[] {f(a[1]), f(a[2]), f(a[3]), f(a[4])};
            case "framebufferClear" -> clear(fb);
            case "framebufferRender" -> render(fb, i(a[1]), i(a[2]), true);
            case "framebufferRenderExt" -> render(fb, i(a[1]), i(a[2]), z(a[3]));
            case "checkFramebufferComplete" -> {
            }
            default -> gl.unsupported.add("Framebuffer call without a reference model: " + m + (v1122 ? " (1.12.2)" : " (1.7.10)"));
        }
    }

    private void createBind(RefFb fb, int w, int h) {
        if (fb.main) {
            gl.unsupported.add("recreating the main framebuffer");
            return;
        }
        gl.cmd(g -> g.enable(RefGl.GL_DEPTH_TEST, true));
        create(fb, w, h);
        gl.target = gl.main;
    }

    private void create(RefFb fb, int w, int h) {
        fb.w = w;
        fb.h = h;
        fb.target = new RefGl.Target("framebuffer", w, h, fb.depth);
        fb.tex = new RefGl.Tex("framebuffer", fb.target);
        fb.tex.wrapS = fb.tex.wrapT = RefGl.GL_CLAMP;
        clear(fb);
        gl.cmd(g -> g.bindTexture(null));
    }

    private void bind(RefFb fb, boolean viewport) {
        if (fb.target == null) return;
        gl.target = fb.target;
        if (viewport) {
            int[] v = {0, 0, fb.w, fb.h};
            gl.cmd(g -> g.viewport = v);
        }
    }

    private void clear(RefFb fb) {
        if (fb.target == null) return;
        bind(fb, true);
        float[] c = fb.color.clone();
        gl.cmd(g -> g.clearColor = new float[] {RefGl.clamp(c[0]), RefGl.clamp(c[1]), RefGl.clamp(c[2]), RefGl.clamp(c[3])});
        int mask = RefGl.GL_COLOR_BUFFER_BIT;
        if (fb.depth) {
            gl.cmd(g -> g.clearDepth = 1.0);
            mask |= RefGl.GL_DEPTH_BUFFER_BIT;
        }
        int fm = mask;
        gl.cmd(g -> g.clear(fm));
        gl.target = gl.main;
    }

    /** Framebuffer.framebufferRender (1.7.10) and framebufferRenderExt (1.12.2): an orthographic quad of the colour texture. */
    private void render(RefFb fb, int w, int h, boolean disableBlend) {
        if (fb.target == null) return;
        gl("glColorMask", new Object[] {true, true, true, false});
        gl("glDisable", new Object[] {RefGl.GL_DEPTH_TEST});
        gl("glDepthMask", new Object[] {false});
        gl("glMatrixMode", new Object[] {RefGl.GL_PROJECTION});
        gl("glLoadIdentity", new Object[0]);
        gl("glOrtho", new Object[] {0.0, (double) w, (double) h, 0.0, 1000.0, 3000.0});
        gl("glMatrixMode", new Object[] {RefGl.GL_MODELVIEW});
        gl("glLoadIdentity", new Object[0]);
        gl("glTranslatef", new Object[] {0.0F, 0.0F, -2000.0F});
        gl("glViewport", new Object[] {0, 0, w, h});
        gl("glEnable", new Object[] {RefGl.GL_TEXTURE_2D});
        gl("glDisable", new Object[] {RefGl.GL_LIGHTING});
        gl("glDisable", new Object[] {RefGl.GL_ALPHA_TEST});
        if (disableBlend) gl("glDisable", new Object[] {RefGl.GL_BLEND});
        gl("glColor4f", new Object[] {1.0F, 1.0F, 1.0F, 1.0F});
        RefGl.Tex t = fb.tex;
        gl.cmd(g -> g.bindTexture(t));
        float fw = w, fh = h, u = 1, v = 1;
        double[] p = {0, fh, 0, fw, fh, 0, fw, 0, 0, 0, 0, 0};
        float[] uv = {0, 0, u, 0, u, v, 0, v};
        float[] c = {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1};
        RefGl.Draw d = new RefGl.Draw(RefGl.GL_QUADS, p, c, uv);
        gl.cmd(g -> g.draw(d));
        gl.cmd(g -> g.bindTexture(null));
        gl("glDepthMask", new Object[] {true});
        gl("glColorMask", new Object[] {true, true, true, true});
    }
}
