package org.kylebeep.legacyconnector.v1_16_5.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProviderType;

/** The class {@code ForestFlowerProvider} of 1.15 to 1.17: the flower forest's flowers, as {@link ForestFlowerProvider1165} reads them from 1.21.1's data. */
public class ForestFlowers1165 extends BlockStateProvider {
    public static final ForestFlowers1165 INSTANCE = new ForestFlowers1165();
    public static final Codec<ForestFlowers1165> CODEC = Codec.unit(() -> INSTANCE);

    public ForestFlowers1165() {}

    /** 1.15's reading constructor: the provider holds nothing. */
    public ForestFlowers1165(Dynamic<?> data) {}

    @Override
    protected BlockStateProviderType<?> type() {
        return ForestFlowerProvider1165.TYPE;
    }

    @Override
    public BlockState getState(RandomSource random, BlockPos pos) {
        return ForestFlowerProvider1165.provider().getState(random, pos);
    }
}
