package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LegacyShaderSourcesTest {
    @Test
    void coreSourceThatDefinesItsOwnFtransformIsNotLegacy() {
        // what a shader pipeline (Iris) hands the game after converting a pack to the core profile
        String src = "#version 330 core\nin vec3 Position;\nuniform mat4 ProjMat;\nuniform mat4 ModelViewMat;\n"
                + "vec4 ftransform()\n{\n    return ProjMat * ModelViewMat * vec4(Position, 1.0);\n}\n"
                + "void main() { gl_Position = ftransform(); }\n";
        assertFalse(LegacyShaderSources.isLegacy(src));
    }

    @Test
    void coreSourceWithItsOwnTexture2DMacroIsNotLegacy() {
        assertFalse(LegacyShaderSources.isLegacy("#version 150\n#define texture2D texture\nuniform sampler2D s;\nout vec4 c;\n"
                + "void main() { c = texture2D(s, vec2(0.0)); }\n"));
    }

    @Test
    void coreSourceUsingTheRemovedBuiltInsIsStillLegacy() {
        assertTrue(LegacyShaderSources.isLegacy("#version 150\nvoid main() { gl_Position = ftransform(); }\n"));
        assertTrue(LegacyShaderSources.isLegacy("#version 150\nuniform sampler2D s;\nout vec4 c;\nvoid main() { c = texture2D(s, vec2(0.0)); }\n"));
        assertTrue(LegacyShaderSources.isLegacy("#version 120\nvoid main() { gl_Position = ftransform(); }\n"));
    }
}
