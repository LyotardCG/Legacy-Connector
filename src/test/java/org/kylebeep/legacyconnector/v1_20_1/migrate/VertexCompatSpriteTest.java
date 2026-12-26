package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SpriteCoordinateExpander;
import org.junit.jupiter.api.Test;

/** Legacy vertex calls on a sprite's consumer: a chain goes on to the buffer behind it, single calls are mapped into the sprite. */
class VertexCompatSpriteTest {
    private static final class Recorder implements VertexConsumer {
        final List<String> calls = new ArrayList<>();

        private VertexConsumer add(String call) {
            calls.add(call);
            return this;
        }

        @Override public VertexConsumer addVertex(float x, float y, float z) { return add("vertex"); }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return add("color"); }
        @Override public VertexConsumer setUv(float u, float v) { return add("uv " + u + " " + v); }
        @Override public VertexConsumer setUv1(int u, int v) { return add("uv1"); }
        @Override public VertexConsumer setUv2(int u, int v) { return add("uv2"); }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return add("normal"); }
    }

    @Test
    void aChainKeepsPositionsOfTheAtlas() {
        Recorder buffer = new Recorder();
        VertexConsumer c = new SpriteCoordinateExpander(buffer, null); // no sprite: mapping a position would fail
        c = VertexCompat.vertex(c, 1.0, 2.0, 3.0);
        c = VertexCompat.color(c, 255, 255, 255, 255);
        c = VertexCompat.uv(c, 0.5F, 0.75F);
        VertexCompat.endVertex(c);
        assertEquals(List.of("vertex", "color", "uv 0.5 0.75"), buffer.calls);
    }

    @Test
    void aCallOnTheSpritesConsumerIsMapped() {
        VertexConsumer c = new SpriteCoordinateExpander(new Recorder(), null);
        VertexCompat.vertex(c, 1.0, 2.0, 3.0);
        assertThrows(NullPointerException.class, () -> VertexCompat.uv(c, 0.5F, 0.75F), "asks the sprite");
    }

    @Test
    void otherConsumersAnswerThemselves() {
        Recorder buffer = new Recorder();
        assertEquals(buffer, VertexCompat.vertex(buffer, 1.0, 2.0, 3.0));
    }
}
