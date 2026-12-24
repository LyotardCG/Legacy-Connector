package org.kylepitcock.legacyconnector.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The legacy alpha test as a pack's "discard alpha below alphaTestRef", and GL_EXP fog as the EXP2 density Iris knows. */
class IrisFixedStateTest {
    /** GL's alpha test, for comparison: does a fragment of alpha {@code a} pass? */
    private static boolean gl(int func, float ref, float a) {
        return switch (func) {
            case IrisFixedState.GL_NEVER -> false;
            case IrisFixedState.GL_LESS -> a < ref;
            case IrisFixedState.GL_EQUAL -> a == ref;
            case IrisFixedState.GL_LEQUAL -> a <= ref;
            case IrisFixedState.GL_GREATER -> a > ref;
            case IrisFixedState.GL_NOTEQUAL -> a != ref;
            case IrisFixedState.GL_GEQUAL -> a >= ref;
            default -> true;
        };
    }

    @Test
    void greaterGequalAndAlwaysAreExact() {
        int[] funcs = {IrisFixedState.GL_GREATER, IrisFixedState.GL_GEQUAL, IrisFixedState.GL_ALWAYS};
        float[] refs = {0.0F, 0.1F, 0.5F, 128 / 255.0F, 1.0F};
        for (int func : funcs) {
            for (float ref : refs) {
                float pack = IrisFixedState.packAlphaRef(func, ref);
                for (int i = 0; i <= 255; i++) {
                    float a = i / 255.0F;
                    assertEquals(gl(func, ref, a), !(a < pack), "func " + func + " ref " + ref + " alpha " + a);
                }
                // the reference itself and its neighbours, where GREATER and GEQUAL differ
                for (float a : new float[] {ref, Math.nextUp(ref), Math.nextDown(ref)}) {
                    if (a < 0.0F || a > 1.0F) continue;
                    assertEquals(gl(func, ref, a), !(a < pack), "func " + func + " ref " + ref + " alpha " + a);
                }
            }
        }
    }

    @Test
    void otherFunctionsHaveNoPackForm() {
        for (int func : new int[] {IrisFixedState.GL_LESS, IrisFixedState.GL_LEQUAL, IrisFixedState.GL_EQUAL, IrisFixedState.GL_NOTEQUAL,
                IrisFixedState.GL_NEVER}) {
            assertTrue(Float.isNaN(IrisFixedState.packAlphaRef(func, 0.5F)));
        }
    }

    @Test
    void expAsExp2MeetsAtTheHalfDistance() {
        for (float k : new float[] {0.01F, 0.05F, 0.3F, 1.0F}) {
            float k2 = IrisFixedState.exp2Density(k);
            double half = Math.log(2.0) / k;
            double exp = Math.exp(-k * half), exp2 = Math.exp(-Math.pow(k2 * half, 2.0));
            assertEquals(0.5, exp, 1e-6);
            assertEquals(0.5, exp2, 1e-5);
            // and differs away from it
            assertFalse(Math.abs(Math.exp(-k * 2 * half) - Math.exp(-Math.pow(k2 * 2 * half, 2.0))) < 1e-3);
        }
    }

    @Test
    void nothingArmedSkipsNothing() {
        assertFalse(IrisFixedState.armed());
        assertFalse(IrisFixedState.skipDraw());
    }
}
