package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/** 1.19.2's {@code WoodButtonBlock} (1.19.3 folded it into {@link ButtonBlock} with a block set): oak sounds, 30 ticks, arrows press it. */
public class LegacyWoodButtonBlock1192 extends ButtonBlock {
    public LegacyWoodButtonBlock1192(BlockBehaviour.Properties properties) {
        super(BlockSetType.OAK, 30, properties);
    }
}
