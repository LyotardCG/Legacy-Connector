package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** What legacy programs need besides the translation itself (alpha test, lightmap matrix), and the optional check with the real driver. */
class GlslDriverTest {
    @Test
    void alphaTestRunsAfterTheShader() {
        String f = GlslTranslator.withAlphaTest(GlslTranslator.link(null, "uniform sampler2D t;\nvoid main() { gl_FragColor = texture2D(t, gl_TexCoord[0].st); }\n").fragment());
        assertTrue(f.startsWith("#version 150\nuniform float lc_AlphaRef;\n"), f);
        assertTrue(f.endsWith("    lc_user_main();\n    if (lc_AlphaRef >= 0.0 && !(lc_FragColor.a > lc_AlphaRef)) discard;\n}\n"), f);
        assertTrue(GlslTranslator.withAlphaTest(GlslTranslator.link(null, "void main() { gl_FragData[0] = vec4(1.0); }").fragment()).contains("!(lc_FragData[0].a >"));
        assertTrue(GlslTranslator.withAlphaTest(GlslTranslator.link("void main() { gl_Position = ftransform(); }", null).fragment()).contains("discard;\n}\n"));
        String own = "#version 150\nout vec4 color;\nvoid main() {\n    color = vec4(1.0);\n}\n";
        assertEquals(own, GlslTranslator.withAlphaTest(own));
    }

    @Test
    void namesLaterGlslTookAreRenamed() {
        GlslTranslator.Linked l = GlslTranslator.link(null, "uniform sampler2D texture; // texture\nvoid main() { gl_FragColor = texture2D(texture, gl_TexCoord[0].st); }\n");
        assertTrue(l.fragment().contains("uniform sampler2D lc_r_texture;"), l.fragment());
        assertTrue(l.fragment().contains("texture(lc_r_texture, lc_TexCoord[0].st)"), l.fragment());
        assertEquals("texture", l.uniforms().get(0).name()); // the mod asks for its own name
        // a shader for old and new GLSL picks the lookup with a macro: texture is the built-in there
        String macro = GlslTranslator.link(null, "uniform sampler2D tex;\n#define LOOKUP texture\nvoid main() { gl_FragColor = LOOKUP(tex, gl_TexCoord[0].st); }\n").fragment();
        assertTrue(!macro.contains("lc_r_"), macro);
    }

    @Test
    void redeclaredTexCoordGoes() {
        String v = GlslTranslator.link("varying vec4 gl_TexCoord[2];\nvoid main() { gl_Position = ftransform(); gl_TexCoord[0] = gl_MultiTexCoord0; }\n", null).vertex();
        assertEquals(v.indexOf("vec4 lc_TexCoord["), v.lastIndexOf("vec4 lc_TexCoord["), v);
    }

    @Test
    void lightmapCoordinatesAreScaledToTheTexture() {
        String v = GlslTranslator.link("void main() { gl_Position = ftransform(); gl_TexCoord[1] = gl_TextureMatrix[1] * gl_MultiTexCoord1; }", null).vertex();
        assertTrue(v.contains("i == 1 ? mat4(vec4(0.00390625,"), v);
    }

    /**
     * Compiles and links translated shaders with the real driver: every {@code name.vert}/{@code name.frag} pair in the folder named by
     * {@code -Dlegacyconnector.glslDir=...} (a hidden window; skipped without the property).
     */
    @Test
    void compilesWithTheDriver() throws Exception {
        String dir = org.kylepitcock.legacyconnector.core.flags.Flags.GLSL_DIR.get();
        if (dir == null) return;
        List<String> failures = GlslDriverCheck.run(Path.of(dir));
        if (Files.isDirectory(Path.of(dir))) assertTrue(failures.isEmpty(), String.join("\n\n", failures));
    }

    /** The driver check, apart so the class loads without LWJGL's natives when the check is not asked for. */
    static final class GlslDriverCheck {
        static List<String> run(Path dir) throws Exception {
            List<String> failures = new ArrayList<>();
            org.lwjgl.glfw.GLFW.glfwInit();
            org.lwjgl.glfw.GLFW.glfwDefaultWindowHints();
            org.lwjgl.glfw.GLFW.glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_VISIBLE, org.lwjgl.glfw.GLFW.GLFW_FALSE);
            org.lwjgl.glfw.GLFW.glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3);
            org.lwjgl.glfw.GLFW.glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MINOR, 2);
            org.lwjgl.glfw.GLFW.glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_OPENGL_PROFILE, org.lwjgl.glfw.GLFW.GLFW_OPENGL_CORE_PROFILE);
            org.lwjgl.glfw.GLFW.glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_OPENGL_FORWARD_COMPAT, org.lwjgl.glfw.GLFW.GLFW_TRUE);
            long window = org.lwjgl.glfw.GLFW.glfwCreateWindow(16, 16, "glsl check", 0, 0);
            if (window == 0) throw new IllegalStateException("no GL 3.2 core context");
            try {
                org.lwjgl.glfw.GLFW.glfwMakeContextCurrent(window);
                org.lwjgl.opengl.GL.createCapabilities();
                try (var files = Files.list(dir)) {
                    for (Path vert : files.filter(p -> p.toString().endsWith(".vert")).sorted().toList()) {
                        Path frag = Path.of(vert.toString().replaceAll("\\.vert$", ".frag"));
                        if (!Files.exists(frag)) continue;
                        String error = link(Files.readString(vert), Files.readString(frag));
                        if (error != null) failures.add(vert.getFileName() + ": " + error);
                    }
                }
            } finally {
                org.lwjgl.glfw.GLFW.glfwDestroyWindow(window);
                org.lwjgl.glfw.GLFW.glfwTerminate();
            }
            return failures;
        }

        private static String link(String vertex, String fragment) {
            GlslTranslator.Linked translated;
            try {
                translated = GlslTranslator.link(vertex, fragment);
            } catch (GlslTranslator.GlslException e) {
                return "translation: " + e.getMessage();
            }
            int program = org.lwjgl.opengl.GL20C.glCreateProgram();
            StringBuilder err = new StringBuilder();
            for (int stage = 0; stage < 2; stage++) {
                int sh = org.lwjgl.opengl.GL20C.glCreateShader(stage == 0 ? LegacyPrograms.VERTEX_SHADER : LegacyPrograms.FRAGMENT_SHADER);
                org.lwjgl.opengl.GL20C.glShaderSource(sh, stage == 0 ? translated.vertex() : GlslTranslator.withAlphaTest(translated.fragment()));
                org.lwjgl.opengl.GL20C.glCompileShader(sh);
                if (org.lwjgl.opengl.GL20C.glGetShaderi(sh, LegacyPrograms.COMPILE_STATUS) == 0)
                    err.append(stage == 0 ? "vertex: " : "fragment: ").append(org.lwjgl.opengl.GL20C.glGetShaderInfoLog(sh)).append('\n');
                org.lwjgl.opengl.GL20C.glAttachShader(program, sh);
            }
            if (err.isEmpty()) {
                org.lwjgl.opengl.GL20C.glLinkProgram(program);
                if (org.lwjgl.opengl.GL20C.glGetProgrami(program, LegacyPrograms.LINK_STATUS) == 0)
                    err.append("link: ").append(org.lwjgl.opengl.GL20C.glGetProgramInfoLog(program));
            }
            org.lwjgl.opengl.GL20C.glDeleteProgram(program);
            return err.isEmpty() ? null : err.toString();
        }
    }
}
