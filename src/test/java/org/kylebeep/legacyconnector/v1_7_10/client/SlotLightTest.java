package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Legacy items in slots get the brightness of the old slot lights, whichever lights the modern slot uses. */
class SlotLightTest {
    private static final Vector3f L0 = new Vector3f(0.2F, 1.0F, -0.7F).normalize(), L1 = new Vector3f(-0.2F, 1.0F, 0.7F).normalize();
    private static final Matrix4f FLAT = new Matrix4f().scaling(1.0F, -1.0F, 1.0F).rotateY((float) (-Math.PI / 8)).rotateX((float) (Math.PI * 3.0 / 4.0));
    private static final Matrix4f BLOCK = new Matrix4f().rotateYXZ(1.0821041F, 3.2375858F, 0.0F)
            .rotateYXZ((float) (-Math.PI / 8), (float) (Math.PI * 3.0 / 4.0), 0.0F);

    private static final class Last implements VertexConsumer {
        final Vector3f normal = new Vector3f();

        @Override public VertexConsumer vertex(double x, double y, double z) { return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { normal.set(x, y, z); return this; }
        @Override public void endVertex() {}
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
    }

    private static float shader(Matrix4f slot, Vector3f n) {
        return SlotLight.brightness(slot.transformDirection(new Vector3f(L0)), slot.transformDirection(new Vector3f(L1)), n.x, n.y, n.z);
    }

    @Test
    void theModernSlotDimsWhatFacesTheViewer() {
        assertEquals(0.51F, shader(BLOCK, new Vector3f(0, 0, 1)), 0.01F);
        assertEquals(0.40F, shader(BLOCK, new Vector3f(0, -1, 0)), 0.01F);
        assertEquals(0.84F, SlotLight.legacyBrightness(0, 0, 1), 0.01F);
        assertEquals(1.00F, SlotLight.legacyBrightness(0, -1, 0), 0.01F);
    }

    @Test
    void everyDirectionGetsTheOldBrightness() {
        Last out = new Last();
        for (int i = 0; i < 2; i++) {
            Matrix4f lights = i == 0 ? FLAT : BLOCK;
            SlotLight slot = i == 0 ? SlotLight.FLAT : SlotLight.BLOCK;
            assertNotNull(slot);
            for (int a = 0; a < 360; a += 15) {
                for (int b = -90; b <= 90; b += 15) {
                    double y = Math.toRadians(a), p = Math.toRadians(b);
                    Vector3f n = new Vector3f((float) (Math.cos(p) * Math.cos(y)), (float) Math.sin(p), (float) (Math.cos(p) * Math.sin(y)));
                    slot.lit(out, n.x * 3, n.y * 3, n.z * 3); // the length does not matter
                    assertEquals(1.0F, out.normal.length(), 1.0E-4F);
                    assertEquals(SlotLight.legacyBrightness(n.x, n.y, n.z), shader(lights, out.normal), 2.0E-3F);
                }
            }
            slot.unlit(out);
            assertEquals(1.0F, shader(lights, out.normal), 1.0E-4F);
        }
    }

    @Test
    void consumerKeepsLitAndUnlitApart() {
        Last out = new Last();
        new SlotNormalConsumer(out, SlotLight.BLOCK, true).normal(0, 0, 1);
        assertEquals(0.84F, shader(BLOCK, out.normal), 0.01F);
        new SlotNormalConsumer(out, SlotLight.BLOCK, false).normal(0, 1, 0);
        assertEquals(1.0F, shader(BLOCK, out.normal), 1.0E-4F);
    }

    /** Beta 1.7.3's lights (glRotatef(120, 1, 0, 0), then the same two) on a block at its slot angle, worked out from the bytecode's numbers. */
    @Test
    void aBetaBlockGetsBetasLights() {
        Matrix4f pose = new Matrix4f().scaling(1.0F, -1.0F, 1.0F).rotateXYZ((float) Math.toRadians(30), (float) Math.toRadians(315), 0.0F);
        Last out = new Last();
        SlotLight.Lights model = SlotLight.BETA_MODEL, own = SlotLight.BETA;
        Vector3f top = pose.transformDirection(new Vector3f(0, 1, 0)), front = pose.transformDirection(new Vector3f(0, 0, 1)), right = pose.transformDirection(new Vector3f(1, 0, 0));
        assertTrue(front.x < 0 && right.x > 0, "the front stands on the left, side 5 on the right");
        SlotLight.BLOCK.lit(out, model, top.x, top.y, top.z);
        assertEquals(1.0F, shader(BLOCK, out.normal), 0.005F);
        SlotLight.BLOCK.lit(out, model, front.x, front.y, front.z);
        assertEquals(0.743F, shader(BLOCK, out.normal), 0.005F);
        SlotLight.BLOCK.lit(out, model, right.x, right.y, right.z);
        assertEquals(0.503F, shader(BLOCK, out.normal), 0.005F);
        SlotLight.BLOCK.lit(out, own, right.x, right.y, right.z);
        assertEquals(0.848F, shader(BLOCK, out.normal), 0.005F);
    }

    @Test
    void oddLightsAreLeftAlone() {
        assertNull(SlotLight.of(new Vector3f(0, 1, 0), new Vector3f(0, -1, 0)));
        assertNotNull(SlotLight.of(new Vector3f(0, 1, 0), new Vector3f(0, 1, 0)));
    }
}
