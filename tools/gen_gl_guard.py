#!/usr/bin/env python3
"""Generates GL11Guard: an intermediate base class of the shim's GL11 that overrides every public static gl* function of
LWJGL 3's GL11 so it does nothing (returning a default) when it is not called on the render thread.

Legacy mods call OpenGL while loading (JourneyMap, iChunUtil, ... create textures in preInit) on a mod-loading thread,
where no GL context is current; on macOS LWJGL aborts the whole JVM instead of failing the call.

usage: gen_gl_guard.py <lwjgl-opengl jar> <java home> [GL11 (guard base class of the shim GL11) | GL12 | GL13 | GL14 | GL30]
       > src/main/java/legacyconnector/v1_7_10/org/lwjgl/opengl/<GL11Guard | GL12 | ...>.java
"""
import re, subprocess, sys

jar, java_home = sys.argv[1], sys.argv[2]
cls = sys.argv[3] if len(sys.argv) > 3 else "GL11"
name_out = "GL11Guard" if cls == "GL11" else cls
out = subprocess.run([java_home + "/bin/javap", "-cp", jar, "org.lwjgl.opengl." + cls], capture_output=True, text=True, check=True).stdout
# Fixed-function entry points that LWJGL 3 exposes but a core-profile context (Minecraft 1.21) does not provide: calling
# them aborts the JVM ("function that is not available in the current context"), so they are always no-ops.
COMPAT_ONLY = re.compile(r"gl(TexEnv|TexGen|Light|LightModel|Material|ColorMaterial|Fog|ClipPlane|AlphaFunc|ShadeModel|MatrixMode|"
                         r"LoadMatrix|MultMatrix|LoadIdentity|Push|Pop|Rotate|Translate|Scale|Ortho|Frustum|Begin|End|Vertex\d|Color\d|"
                         r"Normal\d|TexCoord\d|EdgeFlag|Index|RasterPos|Rect|EvalCoord|EvalMesh|EvalPoint|Map\d|MapGrid|NewList|EndList|"
                         r"CallList|GenLists|DeleteLists|ListBase|IsList|Bitmap|DrawPixels|CopyPixels|PixelTransfer|PixelMap|PixelZoom|"
                         r"PolygonStipple|LineStipple|PassThrough|FeedbackBuffer|SelectBuffer|RenderMode|InitNames|LoadName|PushName|PopName|"
                         r"InitNames|Accum|ClearAccum|ClearIndex|IndexMask|IndexPointer|InterleavedArrays|ArrayElement|EnableClientState|"
                         r"DisableClientState|ColorPointer|VertexPointer|NormalPointer|TexCoordPointer|EdgeFlagPointer|PrioritizeTextures|"
                         r"AreTexturesResident|GetLight|GetMaterial|GetTexEnv|GetTexGen|GetClipPlane|GetMap|GetPixelMap|GetPolygonStipple|"
                         r"CallLists|MultiTexCoord|ClientActiveTexture|LoadTransposeMatrix|MultTransposeMatrix|FogCoord|SecondaryColor|WindowPos|FogCoordPointer|SecondaryColorPointer)")
# The render oracle's recorder hooks (org.kylebeep.legacyconnector.client.renderoracle.RenderTrace, see docs/wiki/Development.md,
# "Rendering oracle"): a regenerated file keeps them. Hand-written bodies of these files (GL14.glBlendFuncSeparate, GL13.glActiveTexture)
# are not generated and must be merged back by hand after a regeneration.
TRACE = "org.kylebeep.legacyconnector.client.renderoracle.RenderTrace"
TRACED = {"GL11": {"glClearColor", "glClearDepth", "glCullFace", "glFrontFace", "glScissor", "glLineWidth", "glTexEnvi", "glTexEnvf",
                   "glViewport", "glLogicOp", "glColorMaterial"},
          "GL13": {"glActiveTexture", "glMultiTexCoord2f"},
          "GL14": {"glBlendColor", "glBlendEquation", "glBlendFuncSeparate"},
          "GL30": {"glBindFramebuffer"}}
# Calls that change what batched legacy geometry is drawn under: what was batched is drawn first, under the state it was batched with
# (found by the render oracle). A legacy bind of framebuffer 0 means the window, which is the main target here.
FLUSH = "org.kylebeep.legacyconnector.v1_7_10.client.RenderContext"
CUSTOM = {("GL11", "glCullFace"): f"{FLUSH}.mcc$cullFace(p0);",
          ("GL11", "glFrontFace"): f"{FLUSH}.mcc$frontFace(p0);",
          ("GL11", "glViewport"): f"{FLUSH}.mcc$beforeTargetChange();\n            org.lwjgl.opengl.GL11.glViewport(p0, p1, p2, p3);",
          ("GL14", "glBlendColor"): f"{FLUSH}.mcc$beforeGlChange(0x8009);\n            org.lwjgl.opengl.GL14.glBlendColor(p0, p1, p2, p3);",
          ("GL14", "glBlendEquation"): f"{FLUSH}.mcc$beforeGlChange(0x8009);\n            org.lwjgl.opengl.GL14.glBlendEquation(p0);",
          ("GL30", "glBindFramebuffer"): "legacyconnector.v1_7_10.net.minecraft.client.renderer.OpenGlHelper.func_153171_g(p0, p1);"}
# glBegin geometry that gives its texture coordinates per unit: unit 0's are the ones the emulated immediate mode draws with (glTexCoord2*)
UNIT0_COORDS = {f"glMultiTexCoord2{t}": f"glTexCoord2{t}" for t in "fdis"}
UNGUARDED = {("GL30", "glBindFramebuffer")}
# Calls that read what has been drawn (pixels, a texture, a framebuffer): the geometry batched so far is drawn first, or the read misses
# it (The Betweenlands' depth copy for its god rays, glCopyTexImage2D of GL_DEPTH_COMPONENT right after its sky clip plane).
READS = re.compile(r"gl(ReadPixels|ReadnPixels|GetTexImage|GetnTexImage|GetCompressedTexImage|GetnCompressedTexImage|CopyTex(Sub)?Image[123]D|"
                   r"BlitFramebuffer|CopyBufferSubData|GetBufferSubData|CopyImageSubData)$")
DEFAULT = {"void": None, "int": "0", "long": "0L", "float": "0F", "double": "0D", "boolean": "false", "short": "(short) 0", "byte": "(byte) 0"}
lines = []
seen = set()
for line in out.splitlines():
    m = re.match(r"\s*public static (?:native )?(\S+) (gl[A-Za-z0-9_]+)\((.*)\);", line)
    if not m:
        continue
    ret, name, params = m.groups()
    ptypes = [p.strip() for p in params.split(",")] if params.strip() else []
    key = (name, tuple(ptypes))
    if key in seen:
        continue
    seen.add(key)
    decl = ", ".join(f"{t} p{i}" for i, t in enumerate(ptypes))
    call = ", ".join(f"p{i}" for i in range(len(ptypes)))
    if name in UNIT0_COORDS and len(ptypes) == 3:
        body = f"        if (p0 == GL_TEXTURE0) legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.{UNIT0_COORDS[name]}(p1, p2);"
    elif COMPAT_ONLY.match(name):
        d = DEFAULT.get(ret, "null")
        body = "        // not in the core profile"
        if ret != "void":
            body += f"\n        return {d};"
    elif ret == "void" and (cls, name) in UNGUARDED:
        body = "        " + CUSTOM[(cls, name)]  # checks the thread itself
    elif ret == "void" and (cls, name) in CUSTOM:
        body = "        if (RenderSystem.isOnRenderThread()) {\n            " + CUSTOM[(cls, name)] + "\n        }"
    elif ret == "void" and READS.match(name):
        body = f"        if (RenderSystem.isOnRenderThread()) {{\n            {FLUSH}.mcc$beforeTargetChange();\n            org.lwjgl.opengl.{cls}.{name}({call});\n        }}"
    elif ret == "void":
        body = f"        if (RenderSystem.isOnRenderThread()) org.lwjgl.opengl.{cls}.{name}({call});"
    else:
        d = DEFAULT.get(ret, "null")
        body = f"        return RenderSystem.isOnRenderThread() ? org.lwjgl.opengl.{cls}.{name}({call}) : {d};"
    if ret == "void" and name in TRACED.get(cls, ()):
        args = "".join(f", p{i}" for i in range(len(ptypes)))
        body = f'        if ({TRACE}.on) {TRACE}.op("{cls}.{name}"{args});\n' + body
    lines.append(f"    public static {ret} {name}({decl}) {{\n{body}\n    }}\n")
print("// GENERATED by tools/gen_gl_guard.py; do not edit.")
print("package legacyconnector.v1_7_10.org.lwjgl.opengl;")
print()
print("import com.mojang.blaze3d.systems.RenderSystem;")
print()
print(f"/** Every {cls} function, a no-op off the render thread (see tools/gen_gl_guard.py). */")
print(f"public class {name_out} extends org.lwjgl.opengl.{cls} {{")
print(f"    protected {name_out}() {{")
print("    }")
print()
print("\n".join(lines))
print("}")
