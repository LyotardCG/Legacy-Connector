package org.kylepitcock.legacyconnector.v1_16_5.world;

import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import org.kylepitcock.legacyconnector.v1_17_1.world.ConfiguredDecorator1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.Decoratable1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.Features1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.RangeDecoratorConfiguration1171;

/**
 * Forward stage A1: calls through 1.16's {@code Decoratable} interface ({@code net.minecraft.world.level.levelgen.Decoratable}, the layer's
 * {@link Decoratable1171}). In 1.16 a configured feature and a configured decorator both implemented it; a 1.21.1 configured feature (a record)
 * does not, so a mod that calls the interface (Scala types {@code feature.squared()} as the interface before {@code .count(n)}) comes here and gets
 * what {@link Features1171} answers for the feature's own calls. The loader drops the interface cast in front of the call.
 */
public final class Decoratables1165 {
    private Decoratables1165() {
    }

    /** 1.16 {@code decorated(decorator)}. */
    public static Object decorated(Object target, ConfiguredDecorator1171 decorator) {
        if (target instanceof ConfiguredFeature<?, ?> feature) return Features1171.decorated(feature, decorator);
        if (target instanceof Decoratable1171<?> decoratable) return decoratable.decorated(decorator);
        throw new IllegalArgumentException("not a 1.16 decoratable: " + target);
    }

    /** 1.16 {@code squared()}: {@code SQUARE}. */
    public static Object squared(Object target) {
        return decorated(target, ConfiguredDecorator1171.of(InSquarePlacement.spread()));
    }

    /** 1.16 {@code count(n)}: {@code COUNT} with a fixed spread. */
    public static Object count(Object target, int count) {
        return decorated(target, ConfiguredDecorator1171.of(CountPlacement.of(count)));
    }

    /** 1.16 {@code count(spread)} (1.16's {@code UniformInt}, 1.17's). */
    public static Object count(Object target, UniformInt count) {
        return decorated(target, ConfiguredDecorator1171.of(CountPlacement.of((IntProvider) count)));
    }

    /** 1.16 {@code countRandom(n)}: {@code COUNT} with {@code UniformInt.of(0, n)}, 0 to n. */
    public static Object countRandom(Object target, int count) {
        return count(target, UniformInt.of(0, Math.max(0, count)));
    }

    /** 1.16 {@code chance(n)}: one in {@code n}. */
    public static Object chance(Object target, int chance) {
        return decorated(target, ConfiguredDecorator1171.of(RarityFilter.onAverageOnceEvery(Math.max(1, chance))));
    }

    /** 1.16 {@code range(maximum)}: {@code RANGE} with {@code (0, 0, maximum)}. */
    public static Object range(Object target, int maximum) {
        return decorated(target, ConfiguredDecorator1171.of(HeightRangePlacement.of(new RangeDecoratorConfiguration1171(0, 0, maximum).height)));
    }
}
