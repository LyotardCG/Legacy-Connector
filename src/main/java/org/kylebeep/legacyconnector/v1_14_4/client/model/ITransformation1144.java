package org.kylebeep.legacyconnector.v1_14_4.client.model;

import javax.vecmath.Matrix4f;
import net.minecraft.core.Direction;

/** Forge 28's {@code ITransformation} (gone in Forge 31). Mods' calls go through {@link States1144}: Forge patched it onto the block model rotations too. */
public interface ITransformation1144 {
    Matrix4f getMatrixVec();

    Direction rotateTransform(Direction facing);

    int rotate(Direction facing, int vertexIndex);
}
