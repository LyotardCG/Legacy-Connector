package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseCoralPlantTypeBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Block classes a 1.20.1 mod could instantiate that are abstract in 1.21.1, only because every block class must now name its codec
 * ({@code new BushBlock(properties)} threw {@code InstantiationError} while the blocks were registered). Calls to the constructors come here.
 */
public final class PlainBlocks1201 {
    private PlainBlocks1201() {}

    public static BushBlock bush(BlockBehaviour.Properties properties) {
        return new Bush(properties);
    }

    public static BaseCoralPlantTypeBlock coralPlant(BlockBehaviour.Properties properties) {
        return new CoralPlant(properties);
    }

    /** {@code new FallingBlock(properties)}: 1.20.1's plain falling block, whose falling dust was opaque black. */
    public static FallingBlock falling(BlockBehaviour.Properties properties) {
        return new Falling(properties);
    }

    private static final class Falling extends FallingBlock {
        private static final MapCodec<Falling> CODEC = Block.simpleCodec(Falling::new);

        Falling(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends FallingBlock> codec() {
            return CODEC;
        }

        @Override
        public int getDustColor(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
            return -16777216;
        }
    }

    private static final class Bush extends BushBlock {
        private static final MapCodec<Bush> CODEC = Block.simpleCodec(Bush::new);

        Bush(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() {
            return CODEC;
        }
    }

    private static final class CoralPlant extends BaseCoralPlantTypeBlock {
        private static final MapCodec<CoralPlant> CODEC = Block.simpleCodec(CoralPlant::new);

        CoralPlant(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends BaseCoralPlantTypeBlock> codec() {
            return CODEC;
        }
    }
}
