package org.kylepitcock.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Applies the legacy texture matrix ({@code glMatrixMode(GL_TEXTURE)} with translate/scale) to the texture coordinates of model boxes.
 * Legacy renderers map a model's 0-1 UVs onto an atlas sprite this way (a wall hole drawn with the block atlas bound); the boxes reach the
 * buffer without passing the quad path that applies the matrix, so without this the model showed the whole atlas. The matrix is copied at
 * the moment of the draw.
 */
final class TextureMatrixConsumer implements VertexConsumer {
    private final VertexConsumer delegate;
    private final Matrix4f matrix;
    private final Vector4f uv = new Vector4f();

    TextureMatrixConsumer(VertexConsumer delegate, Matrix4f matrix) {
        this.delegate = delegate;
        this.matrix = new Matrix4f(matrix);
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
        matrix.transform(uv.set(u, v, 0F, 1F));
        delegate.setUv(uv.x, uv.y);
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
        delegate.setNormal(x, y, z);
        return this;
    }
}
