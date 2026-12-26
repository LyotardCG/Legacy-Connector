package org.kylebeep.legacyconnector.v1_18_2.world;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.levelgen.feature.configurations.MultifaceGrowthConfiguration;
import org.kylebeep.legacyconnector.v1_18_2.migrate.Random1182;

/**
 * 1.18.2's glow lichen feature on the host's multiface growth feature. 1.19 renamed GlowLichenFeature/GlowLichenConfiguration to
 * MultifaceGrowthFeature/MultifaceGrowthConfiguration (stage B class rows) and gave the configuration the block it places; 1.18.2's feature
 * always placed glow lichen, so the old six-argument constructor builds a configuration that places glow lichen. The configuration's
 * public validDirections list became a private field: mods that read it get the same list, built from the placement flags in 1.18.2's order.
 */
public final class GlowLichen1182 {
    private GlowLichen1182() {
    }

    /** {@code new GlowLichenConfiguration(searchRange, floor, ceiling, wall, chanceOfSpreading, canBePlacedOn)} of 1.18.2. */
    public static MultifaceGrowthConfiguration config(int searchRange, boolean canPlaceOnFloor, boolean canPlaceOnCeiling, boolean canPlaceOnWall,
            float chanceOfSpreading, HolderSet<Block> canBePlacedOn) {
        return new MultifaceGrowthConfiguration((MultifaceBlock) Blocks.GLOW_LICHEN, searchRange, canPlaceOnFloor, canPlaceOnCeiling,
                canPlaceOnWall, chanceOfSpreading, canBePlacedOn);
    }

    /** 1.18.2's public {@code GlowLichenConfiguration.validDirections}: up (ceiling), down (floor), then the horizontals (walls). */
    public static List<Direction> validDirections(MultifaceGrowthConfiguration config) {
        List<Direction> out = new ArrayList<>(6);
        if (config.canPlaceOnCeiling) {
            out.add(Direction.UP);
        }
        if (config.canPlaceOnFloor) {
            out.add(Direction.DOWN);
        }
        if (config.canPlaceOnWall) {
            Direction.Plane.HORIZONTAL.forEach(out::add);
        }
        return out;
    }

    /** The static {@code GlowLichenFeature.getShuffledDirections(config, random)}: 1.19 moved it to the configuration. */
    public static List<Direction> shuffled(MultifaceGrowthConfiguration config, java.util.Random random) {
        return config.getShuffledDirections(Random1182.source(random));
    }

    /** The static {@code GlowLichenFeature.getShuffledDirectionsExcept(config, random, direction)}. */
    public static List<Direction> shuffledExcept(MultifaceGrowthConfiguration config, java.util.Random random, Direction direction) {
        return config.getShuffledDirectionsExcept(Random1182.source(random), direction);
    }
}
