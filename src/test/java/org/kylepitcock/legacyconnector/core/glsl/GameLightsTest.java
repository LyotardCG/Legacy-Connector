package org.kylepitcock.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The game's two lights as legacy code recolours or moves them (GameLights). */
class GameLightsTest {
    @AfterEach
    void reset() {
        GameLights.restore(new GameLights.State());
    }

    /** The game's values are 1.16's setupLevelDiffuseLighting ones, which the 1.17+ shaders hard-code: drawing with them changes nothing. */
    @Test
    void theGameValuesAreMinecraftsLight() {
        GameLights.restore(new GameLights.State());
        assertTrue(GameLights.isDefault());
        GameLights.State s = GameLights.current();
        assertArrayEquals(new float[] {0.6F, 0.6F, 0.6F, 1F}, s.diffuse(1));
        assertArrayEquals(new float[] {0.4F, 0.4F, 0.4F}, s.ambientSum());
        assertNull(s.direction(0, new Matrix4f()));
    }

    /** Immersive Engineering's shader layer: LIGHT1 diffuse (0.5, 0.2, 0, 0.5) inside push/pop of the lighting attributes. */
    @Test
    void aTintAndItsPop() {
        GameLights.State before = GameLights.save();
        GameLights.light(GameLights.GL_LIGHT0 + 1, GameLights.GL_DIFFUSE, new float[] {0.5F, 0.2F, 0F, 0.5F}, new Matrix4f());
        assertFalse(GameLights.isDefault());
        assertArrayEquals(new float[] {0.5F, 0.2F, 0F, 0.5F}, GameLights.current().diffuse(1));
        GameLights.restore(before);
        assertTrue(GameLights.isDefault());
        GameLights.light(GameLights.GL_LIGHT0 + 1, GameLights.GL_DIFFUSE, new float[] {0.5F, 0.2F, 0F, 0.5F}, new Matrix4f());
        GameLights.reset(); // the game set its lights up
        assertTrue(GameLights.isDefault());
    }

    /**
     * A direction set under a model-view matrix is kept in eye space; drawn under the same matrix it is the direction the mod gave in the space its
     * normals are in, drawn under the identity it is the eye-space one.
     */
    @Test
    void aMovedLight() {
        Matrix4f call = new Matrix4f().rotationX((float) Math.toRadians(90));
        GameLights.light(GameLights.GL_LIGHT0, GameLights.GL_POSITION, new float[] {0, 1, 0, 0}, call);
        Vector3f same = GameLights.current().direction(0, call);
        assertEquals(0F, same.x, 1e-5F);
        assertEquals(1F, same.y, 1e-5F);
        assertEquals(0F, same.z, 1e-5F);
        Vector3f eye = GameLights.current().direction(0, new Matrix4f());
        assertEquals(1F, eye.z, 1e-5F, "rotated 90 degrees about x: +y goes to +z");
        assertNull(GameLights.current().direction(1, call), "light 1 keeps the game's direction");
    }

    @Test
    void ambientAddsTheLightsOwn() {
        GameLights.lightModel(GameLights.GL_LIGHT_MODEL_AMBIENT, new float[] {0.2F, 0.2F, 0.2F, 1F});
        GameLights.light(GameLights.GL_LIGHT0, GameLights.GL_AMBIENT, new float[] {0.1F, 0F, 0F, 1F}, new Matrix4f());
        float[] a = GameLights.current().ambientSum();
        assertEquals(0.3F, a[0], 1e-6F);
        assertEquals(0.2F, a[1], 1e-6F);
    }
}
