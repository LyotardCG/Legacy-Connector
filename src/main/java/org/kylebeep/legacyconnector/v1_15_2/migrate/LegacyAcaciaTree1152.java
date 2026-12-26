package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelSimulatedRW;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * 1.15's {@code AcaciaFeature} for a mod's subclass, which overrides where a tree may stand ({@code getProjectedOrigin}): the mod's answer is asked first,
 * then the game's tree feature grows the configuration with an acacia trunk there.
 */
public class LegacyAcaciaTree1152 extends LegacyTreeFeature1152<LegacySmallTree1152> {
    public LegacyAcaciaTree1152(Function<?, ?> deserializer) {
        super(deserializer);
    }

    /** 1.15's hook: the place the tree stands on, empty when there is no room for it. */
    public Optional<BlockPos> getProjectedOrigin(LevelSimulatedRW level, int height, int foliageStart, int radius, BlockPos pos, LegacySmallTree1152 config) {
        return isGrassOrDirtOrFarmland(level, pos.below()) ? Optional.of(pos) : Optional.empty();
    }

    @Override
    protected boolean doPlace(LevelSimulatedRW level, Random random, BlockPos pos, Set<BlockPos> logs, Set<BlockPos> leaves, BoundingBox box, LegacySmallTree1152 config) {
        return false;   // placed whole below
    }

    @Override
    public boolean place(FeaturePlaceContext<LegacySmallTree1152> context) {
        LegacySmallTree1152 config = context.config();
        int height = config.trunkPlacer.getTreeHeight(context.random());
        int radius = config.foliagePlacer.foliageRadius(context.random(), height);
        int start = config.trunkHeight >= 0 ? config.trunkHeight : height - config.foliageHeight;
        return getProjectedOrigin(context.level(), height, start, radius, context.origin(), config)
                .map(origin -> TreeParts1152.grow(context, TreeParts1152.shaped(config, TreeParts1152.Shape.ACACIA_TREE), origin)).orElse(false);
    }
}
