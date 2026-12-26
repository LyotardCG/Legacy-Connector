package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.List;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;

/** 1.15's {@code SmallTreeConfiguration.SmallTreeConfigurationBuilder} ({@link LegacySmallTree1152}). */
public class LegacySmallTreeBuilder1152 extends LegacyTreeBuilder1152 {
    public LegacySmallTreeBuilder1152(BlockStateProvider trunk, BlockStateProvider leaves, FoliagePlacer foliage) {
        super(trunk, leaves);
        foliagePlacer = foliage;
        foliageHeight = 0;
    }

    @Override
    public LegacySmallTreeBuilder1152 decorators(List<TreeDecorator> decorators) {
        super.decorators(decorators);
        return this;
    }

    @Override
    public LegacySmallTreeBuilder1152 baseHeight(int value) {
        super.baseHeight(value);
        return this;
    }

    @Override
    public LegacySmallTreeBuilder1152 setSapling(legacyconnector.v1_20_1.net.minecraftforge.common.IPlantable sapling) {
        super.setSapling(sapling);
        return this;
    }

    public LegacySmallTreeBuilder1152 heightRandA(int value) {
        heightRandA = value;
        return this;
    }

    public LegacySmallTreeBuilder1152 heightRandB(int value) {
        heightRandB = value;
        return this;
    }

    public LegacySmallTreeBuilder1152 trunkHeight(int value) {
        trunkHeight = value;
        return this;
    }

    public LegacySmallTreeBuilder1152 trunkHeightRandom(int value) {
        trunkHeightRandom = value;
        return this;
    }

    public LegacySmallTreeBuilder1152 trunkTopOffset(int value) {
        trunkTopOffset = value;
        return this;
    }

    public LegacySmallTreeBuilder1152 trunkTopOffsetRandom(int value) {
        trunkTopOffsetRandom = value;
        return this;
    }

    public LegacySmallTreeBuilder1152 foliageHeight(int value) {
        foliageHeight = value;
        return this;
    }

    public LegacySmallTreeBuilder1152 foliageHeightRandom(int value) {
        foliageHeightRandom = value;
        return this;
    }

    public LegacySmallTreeBuilder1152 maxWaterDepth(int value) {
        maxWaterDepth = value;
        return this;
    }

    public LegacySmallTreeBuilder1152 ignoreVines() {
        ignoreVines = true;
        return this;
    }

    @Override
    public LegacySmallTree1152 build() {
        return new LegacySmallTree1152(this);
    }
}
