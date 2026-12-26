package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/**
 * The brightness of the top, left and right side of an old item in a slot, for the ways such an item is drawn: what the shader makes of the vertices this
 * layer emits, against the numbers the old game's code gives (1.7.10 RenderHelper with RenderItem's and ForgeHooksClient's matrices; Beta GuiContainer).
 */
class SlotBrightnessTest {
    /** GuiGraphics.renderItem: y up in the item, y down in the slot, normals left as they are. */
    private static PoseStack slot() {
        PoseStack pose = new PoseStack();
        pose.mulPoseMatrix(new Matrix4f().scaling(16.0F, -16.0F, 16.0F));
        return pose;
    }

    /** LegacyItemRenderer's block pose and block/block's display angle. */
    private static PoseStack block(float y) {
        PoseStack pose = slot();
        pose.scale(0.625F, 0.625F, 0.625F);
        pose.mulPose(Axis.XP.rotationDegrees(30));
        pose.mulPose(Axis.YP.rotationDegrees(y));
        return pose;
    }

    private static final Vector3f TOP = new Vector3f(0, 1, 0), NORTH = new Vector3f(0, 0, -1), SOUTH = new Vector3f(0, 0, 1), EAST = new Vector3f(1, 0, 0),
            WEST = new Vector3f(-1, 0, 0);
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

    /** The shader of the modern slot over a normal as the vertex holds it (a byte a component). */
    private static float shader(Matrix4f lights, Vector3f n) {
        return SlotLight.brightness(lights.transformDirection(new Vector3f(L0)), lights.transformDirection(new Vector3f(L1)),
                Math.round(n.x * 127) / 127.0F, Math.round(n.y * 127) / 127.0F, Math.round(n.z * 127) / 127.0F);
    }

    /** This layer's brightness of a side in a slot lit for blocks. */
    private static float ours(PoseStack pose, SlotLight.Lights old, boolean lit, Vector3f side) {
        Last out = new Last();
        VertexConsumer buffer = new SlotNormalConsumer(out, SlotLight.BLOCK, lit, old);
        SlotLight.mirrored = SlotLight.mirrored(pose.last());
        try {
            buffer.normal(pose.last().normal(), side.x, side.y, side.z);
        } finally {
            SlotLight.mirrored = false;
        }
        return shader(BLOCK, out.normal);
    }

    /** The modern slot's own brightness. */
    private static float plain(PoseStack pose, Matrix4f lights, Vector3f side) {
        return shader(lights, pose.last().normal().transform(new Vector3f(side)));
    }

    private static void sides(PoseStack pose, SlotLight.Lights old, boolean lit, Vector3f left, Vector3f right, float top, float l, float r) {
        assertEquals(top, ours(pose, old, lit, TOP), 0.012F, "top");
        assertEquals(l, ours(pose, old, lit, left), 0.012F, "left");
        assertEquals(r, ours(pose, old, lit, right), 0.012F, "right");
    }

    @Test
    void blockFromAModel() {
        sides(block(225), SlotLight.OLD, true, EAST, NORTH, 1.0F, 0.637F, 0.435F);
        // what the modern slot makes of the same quads: one side 8 % darker
        assertEquals(0.40F, plain(block(225), BLOCK, NORTH), 0.01F);
        assertEquals(0.65F, plain(block(225), BLOCK, EAST), 0.01F);
    }

    @Test
    void blockFromAnItemRendererOrHandler() {
        sides(block(-45), SlotLight.OLD, true, SOUTH, EAST, 1.0F, 0.637F, 0.435F);
    }

    @Test
    void oneNormalForTheWholeDraw() {
        // GL lit every side by it: straight up is full light on all three
        PoseStack pose = block(-45);
        assertEquals(1.0F, ours(pose, SlotLight.OLD, true, TOP), 0.012F);
        assertEquals(0.637F, ours(pose, SlotLight.OLD, true, SOUTH), 0.012F);
    }

    @Test
    void lightingOffIsFullLightOnEverySide() {
        sides(block(-45), SlotLight.OLD, false, SOUTH, EAST, 1.0F, 1.0F, 1.0F);
    }

    @Test
    void betaBlocks() {
        sides(block(225), SlotLight.BETA, true, EAST, NORTH, 1.0F, 0.743F, 0.848F);
    }

    @Test
    void flatIcons() {
        // item/generated under the lights for flat items needs nothing
        assertEquals(1.0F, plain(slot(), FLAT, SOUTH), 0.01F);
        assertTrue(SlotLight.keepsNormals(false, false, false, 0, 0));
        // builtin/generated itself as the parent: lit as a block, half the light, and 1.12.2 drew it with lighting off
        assertEquals(0.51F, plain(slot(), BLOCK, SOUTH), 0.01F);
        assertFalse(SlotLight.keepsNormals(true, false, false, 0, 0));
        assertEquals(1.0F, ours(slot(), SlotLight.OLD, false, SOUTH), 0.012F);
        // a flat icon turned by its display transform, a mod's own flat model, a cube under a flat parent
        assertFalse(SlotLight.keepsNormals(false, false, false, 0, 30));
        assertFalse(SlotLight.keepsNormals(false, false, true, 0, 0));
        assertFalse(SlotLight.keepsNormals(false, true, false, 0, 0));
    }

    @Test
    void lightsSetUnderAMatrixStayWhereTheyWereSet() {
        Matrix4f turned = new Matrix4f().rotateY((float) Math.toRadians(135));
        SlotLight.Lights lights = SlotLight.Lights.under(turned);
        // what faced the light then faces it under the same matrix, whatever scale it has
        Vector3f n = turned.transformDirection(new Vector3f(L0));
        assertEquals(SlotLight.brightness(L0, L1, L0.x, L0.y, L0.z), lights.brightness(n.x, n.y, n.z), 1.0E-4F);
        SlotLight.Lights scaled = SlotLight.Lights.under(new Matrix4f().scale(30).rotateY((float) Math.toRadians(135)));
        assertEquals(lights.brightness(1, 2, 3), scaled.brightness(1, 2, 3), 1.0E-4F);
        assertEquals(SlotLight.legacyBrightness(1, 2, 3), SlotLight.Lights.underGui(new Matrix4f().scale(16)).brightness(1, 2, 3), 1.0E-4F);
    }

    @Test
    void iconsInTheWorldAreNoSlots() {
        assertTrue(SlotLight.perspective(new Matrix4f().setPerspective(1.2F, 1.7F, 0.05F, 1000.0F)));
        assertFalse(SlotLight.perspective(new Matrix4f().setOrtho(0, 400, 300, 0, 1000, 21000)));
    }

    /** A legacy glScale that mirrors: the same light as through the slot's own mirrored pose. */
    @Test
    void aMirroringScaleKeepsItsNormals() {
        PoseStack pose = new PoseStack();
        RenderContext.scale(pose, 16.0F, -16.0F, 16.0F);
        assertFalse(SlotLight.mirrored(pose.last()));
        pose.mulPose(Axis.XP.rotationDegrees(30));
        pose.mulPose(Axis.YP.rotationDegrees(225));
        assertEquals(1.0F, pose.last().normal().transform(new Vector3f(TOP)).length(), 1.0E-4F);
        sides(pose, SlotLight.OLD, true, EAST, NORTH, 1.0F, 0.637F, 0.435F);
    }
}
