package org.kylepitcock.legacyconnector.v1_16_5.world;

import com.mojang.serialization.Codec;
import net.minecraft.world.level.levelgen.Heightmap;
import org.kylepitcock.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.FeatureDecorator1171;

/**
 * Forward stage A1: 1.16's {@code EdgeDecorator} (1.17 dropped it), the super class of 1.16's heightmap decorators: a decorator whose subclass names
 * the heightmap it places on ({@link #type}) and gives the positions itself. A mod's subclass is a mod decorator of the layer
 * ({@link FeatureDecorator1171}: its {@code getPositions} runs where a configured feature uses it).
 */
public abstract class EdgeDecorator1165<DC extends DecoratorConfiguration1171> extends FeatureDecorator1171<DC> {
    public EdgeDecorator1165(Codec<DC> codec) {
        super(codec);
    }

    /** 1.16's {@code type(config)}: the heightmap the subclass places on. */
    protected abstract Heightmap.Types type(DC config);
}
