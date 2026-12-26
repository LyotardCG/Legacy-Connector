package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.List;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;

/** 1.15's {@code TreeConfiguration.TreeConfigurationBuilder}: the two providers and a height (1.16's has five parts); the small and mega tree builders extend it. */
public class LegacyTreeBuilder1152 {
    final BlockStateProvider trunkProvider;
    final BlockStateProvider leavesProvider;
    FoliagePlacer foliagePlacer = TreeParts1152.blob(2, 0);
    List<TreeDecorator> decorators = List.of();
    int baseHeight;
    int heightRandA;
    int heightRandB;
    int trunkHeight = -1;
    int trunkHeightRandom;
    int trunkTopOffset;
    int trunkTopOffsetRandom;
    int foliageHeight = 3;
    int foliageHeightRandom;
    int maxWaterDepth;
    boolean ignoreVines;
    Object sapling;

    public LegacyTreeBuilder1152(BlockStateProvider trunk, BlockStateProvider leaves) {
        trunkProvider = trunk;
        leavesProvider = leaves;
    }

    public LegacyTreeBuilder1152 decorators(List<TreeDecorator> decorators) {
        this.decorators = decorators;
        return this;
    }

    public LegacyTreeBuilder1152 baseHeight(int value) {
        baseHeight = value;
        return this;
    }

    /** Forge's {@code setSapling(plant)}: the sapling whose soil the tree asked for (1.21.1's placement asks the ground itself). */
    public LegacyTreeBuilder1152 setSapling(legacyconnector.v1_20_1.net.minecraftforge.common.IPlantable sapling) {
        this.sapling = sapling;
        return this;
    }

    public TreeConfiguration build() {
        return new LegacySmallTree1152(this);
    }
}
