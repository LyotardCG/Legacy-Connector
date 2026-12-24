package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Exponential fog carried by a marked linear fog start and drawn exactly by the rewritten linear fog functions. */
class ExpFogSourceTest {
    @Test
    void rangeMarksTheStartAndKeepsTheLookAlikeEnd() {
        float[] exp2 = ExpFogSource.range(true, 0.05F);
        assertEquals(ExpFogSource.MARK_EXP2, exp2[0]);
        assertEquals(40.0F, exp2[1], 1.0E-4F);
        float[] exp = ExpFogSource.range(false, 0.1F);
        assertEquals(ExpFogSource.MARK_EXP, exp[0]);
        assertEquals(39.0F, exp[1], 1.0E-4F);
        assertTrue(ExpFogSource.range(true, 0.0F)[0] > 1.0E5F, "density 0: no fog");
        // the marks are told apart by the rewritten code's -1.5e-6 threshold and are within its -1e-4 window
        assertTrue(ExpFogSource.MARK_EXP > -1.5E-6F && ExpFogSource.MARK_EXP2 < -1.5E-6F && ExpFogSource.MARK_EXP2 > -1.0E-4F);
    }

    /** The density read back from the end is the one set (within float rounding): (END / (END / d)) == d. */
    @Test
    void densityComesBackFromTheEnd() {
        for (float d : new float[] {0.001F, 0.03F, 0.05F, 0.7F, 2.5F}) {
            assertEquals(d, ExpFogSource.END_EXP2 / ExpFogSource.range(true, d)[1], d * 1.0E-6F);
            assertEquals(d, ExpFogSource.END_EXP / ExpFogSource.range(false, d)[1], d * 1.0E-6F);
        }
    }

    @Test
    void gameFogFunctionsAreRewrittenWithTheirOwnParameterNames() throws Exception {
        String fog;
        try (InputStream in = ExpFogSourceTest.class.getResourceAsStream("/assets/minecraft/shaders/include/fog.glsl")) {
            if (in == null) return; // the game's resources are not on the class path
            fog = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String out = ExpFogSource.transform(fog, ExpFogSource.GAME);
        assertNotEquals(fog, out);
        assertTrue(out.contains("if (fogStart < 0.0 && fogStart > -1.0e-4) {"), out);
        assertTrue(out.contains("float lcZ = (lcExp2 ? 2.0 : 3.9) / fogEnd * vertexDistance;"), out);
        assertTrue(out.contains("return vec4(mix(inColor.rgb, fogColor.rgb, (1.0 - lcFog) * fogColor.a), inColor.a);"), out);
        assertTrue(out.contains("return lcFog;"), "the fade function answers the factor");
        assertEquals(2, out.split("lcExp2 =", -1).length - 1, "each function once");
        assertSame(fog, ExpFogSource.transform(fog, List.of()), "no functions: unchanged");
    }

    @Test
    void otherSignaturesAndSourcesWithoutTheFunctionsStayAsTheyAre() {
        String plain = "#version 150\nvoid main() { gl_FragColor = vec4(1.0); }\n";
        assertSame(plain, ExpFogSource.transform(plain, ExpFogSource.GAME));
        // a declaration with another parameter count is not the game's function
        String other = "vec4 linear_fog(vec4 c, float d) {\n    return c;\n}\n";
        assertEquals(other, ExpFogSource.transform(other, ExpFogSource.GAME));
        // a call is not a definition
        String call = "void main() { vec4 c = linear_fog(a, b, c, d, e); }\n";
        assertEquals(call, ExpFogSource.transform(call, ExpFogSource.GAME));
    }

    /** A function whose body is wrapped in a conditional gets the code inside it, so the conditional still decides. */
    @Test
    void leadingConditionalStaysAroundTheCode() {
        String src = "vec4 _linearFog(vec4 fragColor, float fragDistance, vec4 fogColor, float fogStart, float fogEnd) {\n#ifdef USE_FOG\n"
                + "    return fragColor;\n#else\n    return fragColor;\n#endif\n}\n";
        String out = ExpFogSource.transform(src, List.of(new ExpFogSource.FogFunction("_linearFog", 0, 1, 2, 3, 4)));
        int ifdef = out.indexOf("#ifdef USE_FOG"), code = out.indexOf("if (fogStart < 0.0"), orig = out.indexOf("    return fragColor;");
        assertTrue(ifdef >= 0 && ifdef < code && code < orig, out);
        assertTrue(out.contains("float lcZ = (lcExp2 ? 2.0 : 3.9) / fogEnd * fragDistance;"), out);
        assertTrue(out.contains("return vec4(mix(fragColor.rgb, fogColor.rgb, (1.0 - lcFog) * fogColor.a), fragColor.a);"), out);
    }

    /** What a shader pack gets as OptiFine's fogDensity under Iris: the GL_EXP2 density back from the shader fog, nothing for other fog. */
    @Test
    void exp2DensityOnlyFromAMarkedExp2Range() {
        float[] exp2 = ExpFogSource.range(true, 0.05F);
        assertEquals(0.05F, ExpFogSource.exp2Density(exp2[0], exp2[1]), 1.0E-6F);
        float[] exp = ExpFogSource.range(false, 0.05F);
        assertTrue(Float.isNaN(ExpFogSource.exp2Density(exp[0], exp[1])), "GL_EXP has no Iris equation");
        float[] none = ExpFogSource.range(true, 0.0F);
        assertTrue(Float.isNaN(ExpFogSource.exp2Density(none[0], none[1])));
        assertTrue(Float.isNaN(ExpFogSource.exp2Density(0.0F, 192.0F)), "vanilla linear fog");
        assertTrue(Float.isNaN(ExpFogSource.exp2Density(Float.MAX_VALUE, Float.MAX_VALUE)), "the game's no fog");
    }
}
