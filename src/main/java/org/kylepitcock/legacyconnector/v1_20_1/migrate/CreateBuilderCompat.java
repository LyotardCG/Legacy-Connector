package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.simibubi.create.foundation.data.CreateBlockEntityBuilder;

/**
 * Create 0.5 (1.20.1) registered a Flywheel 0.6 instance factory for a block entity with {@code CreateBlockEntityBuilder.instance(factory[, renderNormally])}.
 * Create 6 (1.21.1) runs Flywheel 1.0, whose visuals have a different API ({@code visual(...)}); a 0.6 factory cannot become one. The call is dropped and the
 * builder returned as it is: the block entity is drawn by its block entity renderer, as Create 0.5 did with Flywheel's instancing off.
 */
public final class CreateBuilderCompat {
    private CreateBuilderCompat() {
    }

    public static CreateBlockEntityBuilder<?, ?> instance(CreateBlockEntityBuilder<?, ?> builder, Object factory, boolean renderNormally) {
        return builder;
    }

    public static CreateBlockEntityBuilder<?, ?> instance(CreateBlockEntityBuilder<?, ?> builder, Object factory) {
        return builder;
    }
}
