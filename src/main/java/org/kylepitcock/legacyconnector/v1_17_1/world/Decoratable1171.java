package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.RarityFilter;

/**
 * 1.17's {@code Decoratable}: the shortcuts every decorated thing (a configured feature, a configured decorator) had, each one decoration more.
 * Stand-in of forward stage A2 ({@code forward/1.17.1/mc-classes.tsv}); a configured feature (a 1.21.1 record) gets the same shortcuts from
 * {@link Features1171}.
 */
public interface Decoratable1171<R> {
    R decorated(ConfiguredDecorator1171 decorator);

    default R squared() {
        return decorated(ConfiguredDecorator1171.of(InSquarePlacement.spread()));
    }

    default R count(int count) {
        return decorated(ConfiguredDecorator1171.of(CountPlacement.of(count)));
    }

    default R count(IntProvider count) {
        return decorated(ConfiguredDecorator1171.of(CountPlacement.of(count)));
    }

    /** 1.17: on average once every {@code chance} times (the chance decorator). */
    default R rarity(int chance) {
        return decorated(ConfiguredDecorator1171.of(RarityFilter.onAverageOnceEvery(chance)));
    }

    default R range(RangeDecoratorConfiguration1171 range) {
        return decorated(ConfiguredDecorator1171.of(HeightRangePlacement.of(range.height)));
    }

    default R rangeUniform(VerticalAnchor bottom, VerticalAnchor top) {
        return decorated(ConfiguredDecorator1171.of(HeightRangePlacement.uniform(bottom, top)));
    }

    default R rangeTriangle(VerticalAnchor bottom, VerticalAnchor top) {
        return decorated(ConfiguredDecorator1171.of(HeightRangePlacement.triangle(bottom, top)));
    }
}
