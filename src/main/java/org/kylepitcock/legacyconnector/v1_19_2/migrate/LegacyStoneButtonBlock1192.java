package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/** 1.19.2's {@code StoneButtonBlock} (1.19.3 folded it into {@link ButtonBlock} with a block set): stone sounds, 20 ticks. */
public class LegacyStoneButtonBlock1192 extends ButtonBlock {
    public LegacyStoneButtonBlock1192(BlockBehaviour.Properties properties) {
        super(BlockSetType.STONE, 20, properties);
    }
}
