package org.kylebeep.legacyconnector.v1_16_5.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProviderType;

/**
 * {@code PlainFlowerProvider} of 1.15 to 1.17: the plains' flowers, tulips where the biome noise is low, else two in three one of the four meadow flowers
 * and otherwise a dandelion (thresholds as in 1.15.2's bytecode). 1.18 replaced the class by a noise provider inside the configured feature data.
 */
public class PlainFlowers1165 extends BlockStateProvider {
    public static final PlainFlowers1165 INSTANCE = new PlainFlowers1165();
    public static final Codec<PlainFlowers1165> CODEC = Codec.unit(() -> INSTANCE);
    public static final BlockStateProviderType<BlockStateProvider> TYPE =
            org.kylebeep.legacyconnector.v1_20_1.migrate.StandInNames.named(new BlockStateProviderType<BlockStateProvider>(MapCodec.unit(() -> INSTANCE)), "plain_flower_provider");

    public PlainFlowers1165() {}

    /** 1.15's reading constructor: the provider holds nothing. */
    public PlainFlowers1165(Dynamic<?> data) {}

    /** {@code BlockStateProviderType.PLAIN_FLOWER_PROVIDER} (forward/1.17.1 mc-fields row). */
    public static BlockStateProviderType<?> plainFlowerProvider() {
        return TYPE;
    }

    @Override
    protected BlockStateProviderType<?> type() {
        return TYPE;
    }

    @Override
    public BlockState getState(RandomSource random, BlockPos pos) {
        return pick(random, Biome.BIOME_INFO_NOISE.getValue(pos.getX() / 200.0, pos.getZ() / 200.0, false)).defaultBlockState();
    }

    static Block pick(RandomSource random, double noise) {
        if (noise < -0.8) {
            return switch (random.nextInt(4)) {
                case 0 -> Blocks.ORANGE_TULIP;
                case 1 -> Blocks.RED_TULIP;
                case 2 -> Blocks.PINK_TULIP;
                default -> Blocks.WHITE_TULIP;
            };
        }
        if (random.nextInt(3) > 0) {
            return switch (random.nextInt(4)) {
                case 0 -> Blocks.POPPY;
                case 1 -> Blocks.AZURE_BLUET;
                case 2 -> Blocks.OXEYE_DAISY;
                default -> Blocks.CORNFLOWER;
            };
        }
        return Blocks.DANDELION;
    }
}
