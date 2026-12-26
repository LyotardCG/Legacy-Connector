package org.kylebeep.legacyconnector.v1_18_2.world.carver;

import net.minecraft.world.level.block.state.BlockState;

/** A 1.18.2 carver with its own {@code canReplaceBlock(state)}: 1.19 hands the configuration along, whose blocks such a carver never asked for. */
public interface LegacyCarverReplaces1182 {
    boolean canReplaceBlock(BlockState state);
}
