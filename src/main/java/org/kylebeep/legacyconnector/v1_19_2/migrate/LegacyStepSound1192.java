package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Entities whose step sound asks the hooks of 1.19.2's {@code Entity.playStepSound} (EntityStepSoundLegacy1192Mixin). */
public interface LegacyStepSound1192 {
    /** The state whose sound is played, or null when a hook cancelled the sound or its answer was played already. */
    BlockState legacyconnector$askStepSound(BlockPos pos, BlockState state);
}
