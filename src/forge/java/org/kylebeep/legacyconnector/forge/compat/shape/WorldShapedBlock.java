package org.kylebeep.legacyconnector.forge.compat.shape;

/**
 * A block whose collision shape depends on the world (legacy fences and walls: 1.5 high once connected). The state cache computes
 * "taller than one block" without a world, so such blocks say it themselves; otherwise an entity standing on top falls through.
 */
public interface WorldShapedBlock {
    boolean mcc$worldShaped();
}
