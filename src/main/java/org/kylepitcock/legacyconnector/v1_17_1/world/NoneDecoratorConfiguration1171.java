package org.kylepitcock.legacyconnector.v1_17_1.world;

import com.mojang.serialization.Codec;

/** 1.17's {@code NoneDecoratorConfiguration}: a decorator without settings. */
public final class NoneDecoratorConfiguration1171 implements DecoratorConfiguration1171 {
    public static final NoneDecoratorConfiguration1171 INSTANCE = new NoneDecoratorConfiguration1171();
    public static final Codec<NoneDecoratorConfiguration1171> CODEC = Codec.unit(() -> INSTANCE);
}
