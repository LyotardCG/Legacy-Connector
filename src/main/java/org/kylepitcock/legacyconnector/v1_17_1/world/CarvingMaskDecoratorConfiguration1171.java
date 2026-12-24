package org.kylepitcock.legacyconnector.v1_17_1.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.GenerationStep;

/**
 * 1.16/1.17's {@code CarvingMaskDecoratorConfiguration} (1.18 made the carving mask decorator a placement modifier with the step only): the carving
 * step whose carved blocks the decorator places at, and 1.16's probability of keeping each (1.17 dropped it: every carved block, probability 1).
 * Stand-in of forward stage A2; {@link FeatureDecorator1171#CARVING_MASK} places with it.
 */
public class CarvingMaskDecoratorConfiguration1171 implements DecoratorConfiguration1171 {
    public static final Codec<CarvingMaskDecoratorConfiguration1171> CODEC = RecordCodecBuilder.create(i -> i.group(
            GenerationStep.Carving.CODEC.fieldOf("step").forGetter(c -> c.step),
            Codec.FLOAT.optionalFieldOf("probability", 1.0F).forGetter(c -> c.probability))
            .apply(i, CarvingMaskDecoratorConfiguration1171::new));

    public final GenerationStep.Carving step;
    public final float probability;

    /** 1.16's {@code new CarvingMaskDecoratorConfiguration(step, probability)}. */
    public CarvingMaskDecoratorConfiguration1171(GenerationStep.Carving step, float probability) {
        this.step = step;
        this.probability = probability;
    }

    /** 1.17's {@code new CarvingMaskDecoratorConfiguration(step)}. */
    public CarvingMaskDecoratorConfiguration1171(GenerationStep.Carving step) {
        this(step, 1.0F);
    }
}
