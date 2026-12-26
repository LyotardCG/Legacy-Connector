package org.kylebeep.legacyconnector.v1_18_2.migrate;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The block an entity stands on, as up to 1.18.2: {@code Entity.getOnPos()} looked 0.2 below the feet (read in the classes of 1.16.5, 1.17.1 and 1.18.2), so through a
 * carpet or a layer of snow. 1.19 kept that as {@code getOnPosLegacy()} for steps, falls and freezing, and gave the old name to the block that is touched.
 * <p>Kept from 1.20: at an edge this is the block that carries the entity; before it was the one under its centre, which may be air.
 */
public final class OnPos1182 {
    private OnPos1182() {}

    public static BlockState blockStateOn(Entity entity) {
        return entity.level().getBlockState(entity.getOnPosLegacy());
    }
}
