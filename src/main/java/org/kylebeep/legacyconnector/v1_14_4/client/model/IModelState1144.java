package org.kylebeep.legacyconnector.v1_14_4.client.model;

import java.util.Optional;

/**
 * Forge 28's {@code IModelState} (Forge 31: Minecraft's {@code ModelState} with part transformations): the transformation of the whole model (an empty part) or
 * of one part, about the block's corner. Mods' calls go through {@link States1144#apply}, since Forge patched it onto the block model rotations too.
 */
public interface IModelState1144 {
    Optional<TRSRTransformation1144> apply(Optional<? extends IModelPart1144> part);
}
