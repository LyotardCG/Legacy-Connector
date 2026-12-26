package org.kylebeep.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Bookkeeping of the virtual shader objects: what a mod does before every draw costs nothing when nothing changed, and deleted objects go. */
class LegacyProgramsStateTest {
    private static final String FRAGMENT = "uniform float time;\nuniform sampler2D tex;\nvoid main() { gl_FragColor = texture2D(tex, vec2(time)); }\n";

    private static int shader(String source) {
        int s = LegacyPrograms.createShader(LegacyPrograms.FRAGMENT_SHADER);
        LegacyPrograms.shaderSource(s, source);
        LegacyPrograms.compileShader(s);
        return s;
    }

    private static int program(int shader) {
        int p = LegacyPrograms.createProgram();
        LegacyPrograms.attach(p, shader);
        LegacyPrograms.link(p);
        return p;
    }

    /** glUseProgram without a render thread. */
    private static void current(LegacyPrograms.Program p) throws ReflectiveOperationException {
        var field = LegacyPrograms.class.getDeclaredField("current");
        field.setAccessible(true);
        field.set(null, p);
    }

    @Test
    void onlyAChangedValueIsSentAgain() throws ReflectiveOperationException {
        int id = program(shader(FRAGMENT));
        LegacyPrograms.Program p = LegacyPrograms.program(id);
        int time = LegacyPrograms.uniformLocation(id, "time");
        assertTrue(time >= 0);
        assertEquals(time, LegacyPrograms.uniformLocation(id, "time"));
        assertEquals(-1, LegacyPrograms.uniformLocation(id, "absent"));
        assertEquals(-1, LegacyPrograms.uniformLocation(id, "absent"));
        current(p);
        try {
            LegacyPrograms.uniformF(time, 1, 0.5F);
            int version = p.valuesVersion.get();
            LegacyPrograms.uniformF(time, 1, 0.5F);
            assertEquals(version, p.valuesVersion.get());
            LegacyPrograms.uniformF(time, 1, 0.75F);
            assertTrue(p.valuesVersion.get() > version);
            assertEquals(0.75F, p.values.get(time).f[0]);
        } finally {
            current(null);
        }
        // a program linked again starts without values and without old answers
        LegacyPrograms.link(id);
        assertTrue(p.values.isEmpty());
        assertTrue(LegacyPrograms.uniformLocation(id, "time") >= 0);
        LegacyPrograms.deleteProgram(id);
    }

    @Test
    void anArrayAndItsFirstElementAreOneLocation() {
        int id = program(shader("uniform float arr[2];\nvoid main() { gl_FragColor = vec4(arr[0] + arr[1]); }\n"));
        int whole = LegacyPrograms.uniformLocation(id, "arr");
        assertTrue(whole >= 0);
        assertEquals(whole, LegacyPrograms.uniformLocation(id, "arr[0]"));
        assertTrue(LegacyPrograms.uniformLocation(id, "arr[1]") != whole);
        LegacyPrograms.deleteProgram(id);
    }

    @Test
    void aDeletedShaderStaysOnlyWhileAProgramHoldsIt() {
        int s = shader(FRAGMENT);
        int first = program(s), second = program(s);
        LegacyPrograms.deleteShader(s);
        assertTrue(LegacyPrograms.isShader(s));
        LegacyPrograms.detach(first, s);
        assertTrue(LegacyPrograms.isShader(s));
        LegacyPrograms.deleteProgram(second);
        assertFalse(LegacyPrograms.isShader(s));
        LegacyPrograms.deleteProgram(first);
        int alone = shader(FRAGMENT);
        LegacyPrograms.deleteShader(alone);
        assertFalse(LegacyPrograms.isShader(alone));
    }
}
