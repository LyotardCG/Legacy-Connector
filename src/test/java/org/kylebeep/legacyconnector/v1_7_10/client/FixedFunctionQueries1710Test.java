package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** A renderer that saves GL_LIGHTING, GL_ALPHA_TEST or GL_FOG with glIsEnabled or glGetBoolean and restores it must not leave it off. */
class FixedFunctionQueries1710Test {
    private static void remembers(int cap, Consumer<Boolean> track) {
        try {
            for (boolean on : new boolean[] {false, true}) {
                track.accept(on);
                assertEquals(on, GL11.glIsEnabled(cap), "glIsEnabled " + cap);
                assertEquals(on, GL11.glGetBoolean(cap), "glGetBoolean " + cap);
            }
        } finally {
            track.accept(true); // on is what a frame starts with
        }
    }

    @Test
    void theTrackedStateAnswers() {
        remembers(GL11.GL_LIGHTING, RenderContext::setLighting);
        remembers(GL11.GL_ALPHA_TEST, RenderContext::setAlphaTest);
        remembers(GL11.GL_FOG, RenderContext::setFog);
    }
}
