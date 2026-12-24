package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

class LegacyFixedStateTest {
    private static Map<String, float[]> dump(LegacyFixedState s) {
        Map<String, float[]> m = new HashMap<>();
        s.forEachUniform(m::put);
        return m;
    }

    @Test
    void startsAtGlInitialValues() {
        var m = dump(new LegacyFixedState());
        assertArrayEquals(new float[] {1, 1, 1, 1}, m.get("lc_LightSource[0].diffuse"));
        assertArrayEquals(new float[] {0, 0, 0, 1}, m.get("lc_LightSource[1].diffuse"));
        assertArrayEquals(new float[] {0.8f, 0.8f, 0.8f, 1}, m.get("lc_LightProduct[0].diffuse"));
        assertArrayEquals(new float[] {-1f}, m.get("lc_LightSource[0].spotCosCutoff"));
        assertArrayEquals(new float[] {0.2f, 0.2f, 0.2f, 1}, m.get("lc_LightModel.ambient"));
    }

    @Test
    void lightPositionIsStoredInEyeSpace() {
        var s = new LegacyFixedState();
        Matrix4f mv = new Matrix4f().translation(0, 0, -5);
        s.light(LegacyFixedState.GL_LIGHT0 + 2, LegacyFixedState.GL_POSITION, new float[] {1, 2, 3, 1}, mv);
        assertArrayEquals(new float[] {1, 2, -2, 1}, dump(s).get("lc_LightSource[2].position"));
        // a directional light (w = 0) ignores the translation
        s.light(LegacyFixedState.GL_LIGHT0 + 2, LegacyFixedState.GL_POSITION, new float[] {0, 1, 0, 0}, mv);
        assertArrayEquals(new float[] {0, 1, 0, 0}, dump(s).get("lc_LightSource[2].position"));
    }

    /** 1.16's setupLevelDiffuseLighting as GL state: what a 1.16 mod's GLSL reads as gl_LightSource[0..1] and gl_LightModel. */
    @Test
    void gameLightingIsThe116DiffuseSetup() {
        Matrix4f turn = new Matrix4f().rotationY((float) Math.PI / 2); // x -> -z
        var m = dump(LegacyFixedState.gameLighting(new float[] {1, 0, 0}, new float[] {0, 1, 0}, turn));
        float[] p0 = m.get("lc_LightSource[0].position");
        assertArrayEquals(new float[] {0, 0, -1, 0}, p0, 1.0E-6f);
        assertArrayEquals(new float[] {0, 1, 0, 0}, m.get("lc_LightSource[1].position"), 1.0E-6f);
        assertArrayEquals(new float[] {0.6f, 0.6f, 0.6f, 1}, m.get("lc_LightSource[0].diffuse"));
        assertArrayEquals(new float[] {0.6f, 0.6f, 0.6f, 1}, m.get("lc_LightSource[1].diffuse"));
        assertArrayEquals(new float[] {0, 0, 0, 1}, m.get("lc_LightSource[0].ambient"));
        assertArrayEquals(new float[] {0, 0, 0, 1}, m.get("lc_LightSource[1].specular"));
        assertArrayEquals(new float[] {0.4f, 0.4f, 0.4f, 1}, m.get("lc_LightModel.ambient"));
        assertArrayEquals(new float[] {0, 0, 0, 1}, m.get("lc_LightSource[2].diffuse"), "the other lights keep GL's initial values");
        // no light directions known: GL's initial lights
        assertArrayEquals(new float[] {0, 0, 1, 0}, dump(LegacyFixedState.gameLighting(null, null, null)).get("lc_LightSource[0].position"));
    }

    @Test
    void glFogFallsBackToTheShaderFog() {
        LegacyGlFog.source(true, () -> new LegacyGlFog.Params(Float.NaN, 64f, 0.05f));
        assertEquals(new LegacyGlFog.Params(10f, 64f, 0.05f), LegacyGlFog.of(true, 10f, 200f));
        LegacyGlFog.source(true, () -> null);
        assertEquals(new LegacyGlFog.Params(10f, 200f, 1f), LegacyGlFog.of(true, 10f, 200f), "no state: the shader fog, GL's default density");
        LegacyGlFog.source(true, null);
    }

    @Test
    void materialAndLightProducts() {
        var s = new LegacyFixedState();
        s.light(LegacyFixedState.GL_LIGHT0, LegacyFixedState.GL_DIFFUSE, new float[] {0.5f, 1, 0, 1}, null);
        s.material(LegacyFixedState.GL_AMBIENT_AND_DIFFUSE, new float[] {1, 0.5f, 1, 1});
        s.material(LegacyFixedState.GL_SHININESS, new float[] {32});
        s.material(LegacyFixedState.GL_EMISSION, new float[] {0.1f, 0.1f, 0.1f, 1});
        var m = dump(s);
        assertArrayEquals(new float[] {0.5f, 0.5f, 0, 1}, m.get("lc_LightProduct[0].diffuse"));
        assertEquals(32f, m.get("lc_FrontMaterial.shininess")[0]);
        assertArrayEquals(new float[] {0.1f + 0.2f, 0.1f + 0.1f, 0.1f + 0.2f, 2f}, m.get("lc_LightModelProduct.sceneColor"), 1e-6f);
    }

    @Test
    void spotCutoffAndRevision() {
        var s = new LegacyFixedState();
        int r = s.revision();
        s.light(LegacyFixedState.GL_LIGHT0, LegacyFixedState.GL_SPOT_CUTOFF, new float[] {60}, null);
        assertEquals(0.5f, dump(s).get("lc_LightSource[0].spotCosCutoff")[0], 1e-6f);
        assertEquals(r + 1, s.revision());
        s.light(99, LegacyFixedState.GL_SPOT_CUTOFF, new float[] {1}, null); // out of range: ignored
        assertEquals(r + 1, s.revision());
    }
}
