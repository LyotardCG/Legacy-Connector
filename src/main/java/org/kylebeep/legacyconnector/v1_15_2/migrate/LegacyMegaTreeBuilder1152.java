package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.List;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;

/** 1.15's {@code MegaTreeConfiguration.MegaTreeConfigurationBuilder} ({@link LegacyMegaTree1152}). */
public class LegacyMegaTreeBuilder1152 extends LegacyTreeBuilder1152 {
    int heightInterval;
    int crownHeight;

    public LegacyMegaTreeBuilder1152(BlockStateProvider trunk, BlockStateProvider leaves) {
        super(trunk, leaves);
    }

    @Override
    public LegacyMegaTreeBuilder1152 decorators(List<TreeDecorator> decorators) {
        super.decorators(decorators);
        return this;
    }

    @Override
    public LegacyMegaTreeBuilder1152 baseHeight(int value) {
        super.baseHeight(value);
        return this;
    }

    @Override
    public LegacyMegaTreeBuilder1152 setSapling(legacyconnector.v1_20_1.net.minecraftforge.common.IPlantable sapling) {
        super.setSapling(sapling);
        return this;
    }

    public LegacyMegaTreeBuilder1152 heightInterval(int value) {
        heightInterval = value;
        return this;
    }

    public LegacyMegaTreeBuilder1152 crownHeight(int value) {
        crownHeight = value;
        return this;
    }

    @Override
    public LegacyMegaTree1152 build() {
        return new LegacyMegaTree1152(this);
    }
}
