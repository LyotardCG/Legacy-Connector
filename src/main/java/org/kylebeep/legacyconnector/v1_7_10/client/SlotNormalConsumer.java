package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

/** Surfaces of a legacy item in a slot: every vertex gets the normal that takes the brightness the old slot lights gave its own ({@link SlotLight}). */
final class SlotNormalConsumer implements VertexConsumer {
    private final VertexConsumer delegate;
    private final SlotLight light;
    private final boolean lit;

    private final SlotLight.Lights old;

    SlotNormalConsumer(VertexConsumer delegate, SlotLight light, boolean lit) {
        this(delegate, light, lit, SlotLight.OLD);
    }

    SlotNormalConsumer(VertexConsumer delegate, SlotLight light, boolean lit, SlotLight.Lights old) {
        this.old = old;
        this.delegate = delegate;
        this.light = light;
        this.lit = lit;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        delegate.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        delegate.setColor(r, g, b, a);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        delegate.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        delegate.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        delegate.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        if (lit) light.lit(delegate, old, x, y, z);
        else light.unlit(delegate);
        return this;
    }
}
