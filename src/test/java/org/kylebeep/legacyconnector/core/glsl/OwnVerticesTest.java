package org.kylebeep.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * A 1.16 mod binds its own program, points the program's own attributes at a kept vertex buffer and calls {@code VertexBuffer.draw} (a portal's rim and
 * its stencil mask): the program draws as it is. One written for {@code gl_Vertex} needs its translated twin for the buffer's format.
 */
class OwnVerticesTest {
    private static final String OWN = "#version 120\nattribute vec3 position;\nattribute vec2 uv;\nuniform mat4 projection;\nvarying vec2 texCoord;\n"
            + "void main() { texCoord = 1. - uv.xy; gl_Position = projection * vec4(position, 1.); }\n";
    private static final String MASK = "#version 110\nuniform sampler2D texture;\nvarying vec2 texCoord;\n"
            + "void main() { gl_FragColor = texture2D(texture, texCoord); gl_FragDepth = gl_FragCoord.z; }\n";

    @Test
    void whichProgramsReadOnlyTheirOwnAttributes() {
        assertTrue(LegacyPrograms.readsOwnVertices(GlslTranslator.link(OWN, MASK)));
        assertTrue(LegacyPrograms.readsOwnVertices(GlslTranslator.link("#version 150\nin vec3 Position;\nvoid main() { gl_Position = vec4(Position, 1.0); }\n", MASK)),
                "an attribute the mod named as the game does is still the mod's");
        assertFalse(LegacyPrograms.readsOwnVertices(GlslTranslator.link("void main() { gl_Position = ftransform(); }\n", MASK)));
        assertFalse(LegacyPrograms.readsOwnVertices(GlslTranslator.link("attribute vec4 tangent;\nvoid main() { gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex + tangent; }\n", MASK)));
        assertFalse(LegacyPrograms.readsOwnVertices(GlslTranslator.link(null, MASK)), "GL's own vertex stage");
        assertTrue(LegacyPrograms.readsOwnVertices((GlslTranslator.Linked) null), "not translated: only the driver knows it");
    }

    @Test
    void theRawAlphaTestIsOffUntilSet() {
        String f = GlslTranslator.withRawAlphaTest(LegacyShaderSources.translate(false, "test", MASK));
        assertTrue(f.startsWith("#version 150\nuniform float lc_RawAlpha;\n"), f);
        assertTrue(f.endsWith("    lc_user_main();\n    if (lc_RawAlpha > 0.0 && !(lc_FragColor.a > lc_RawAlpha - 1.0)) discard;\n}\n"), f);
        assertFalse(LegacyShaderSources.isLegacy(f), "not translated a second time");
        assertEquals("lc_r_", GlslTranslator.RENAMED);
        assertTrue(f.contains("uniform sampler2D lc_r_texture;"), "asked for as \"texture\" (RawPrograms1165.glGetUniformLocation)");
    }
}
