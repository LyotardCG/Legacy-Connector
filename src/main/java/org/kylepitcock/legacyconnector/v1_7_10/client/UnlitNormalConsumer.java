package org.kylepitcock.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Model boxes drawn while legacy code has {@code GL_LIGHTING} off in the world: every vertex gets the normal raw geometry gets in that state
 * (see {@code RenderContext} vertex emission), which takes the full diffuse light, instead of the box's face normal. GL drew such boxes
 * unshaded; with their face normals the entity shader dimmed the sides turned away from its lights (Advanced Lightsabers' blade core, drawn
 * white with lighting off, showed a grey side).
 */
final class UnlitNormalConsumer implements VertexConsumer {
    private final VertexConsumer delegate;
    private final float nx, ny, nz;

    UnlitNormalConsumer(VertexConsumer delegate, float[] normal) {
        this.delegate = delegate;
        this.nx = normal[0];
        this.ny = normal[1];
        this.nz = normal[2];
    }

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        delegate.vertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        delegate.color(r, g, b, a);
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        delegate.uv(u, v);
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        delegate.overlayCoords(u, v);
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        delegate.uv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        delegate.normal(nx, ny, nz);
        return this;
    }

    @Override
    public void endVertex() {
        delegate.endVertex();
    }

    @Override
    public void defaultColor(int r, int g, int b, int a) {
        delegate.defaultColor(r, g, b, a);
    }

    @Override
    public void unsetDefaultColor() {
        delegate.unsetDefaultColor();
    }
}
