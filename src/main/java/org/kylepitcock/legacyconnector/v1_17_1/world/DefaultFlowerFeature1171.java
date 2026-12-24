package org.kylepitcock.legacyconnector.v1_17_1.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Random1182;

import java.util.Random;

/**
 * 1.16/1.17's {@code DefaultFlowerFeature}: the flower feature that reads everything from its patch configuration (1.18 dropped it; patches place
 * flowers now). Mods extend it for their own flowers. Stand-in of stage A2, with 1.16's choices: the provider's flower, {@code tries} times, each
 * spread by {@code nextInt(spread) - nextInt(spread)}, where the block is not on the blacklist.
 */
public class DefaultFlowerFeature1171 extends AbstractFlowerFeature1171<RandomPatchConfiguration1171> {
    public DefaultFlowerFeature1171(Codec<RandomPatchConfiguration1171> codec) {
        super(codec);
    }

    @Override
    public boolean isValid(LevelAccessor level, BlockPos pos, RandomPatchConfiguration1171 config) {
        return !config.blacklist.contains(level.getBlockState(pos));
    }

    @Override
    public int getCount(RandomPatchConfiguration1171 config) {
        return config.tries;
    }

    @Override
    public BlockPos getPos(Random random, BlockPos pos, RandomPatchConfiguration1171 config) {
        return pos.offset(spread(random, config.xspread), spread(random, config.yspread), spread(random, config.zspread));
    }

    private static int spread(Random random, int spread) {
        return spread <= 0 ? 0 : random.nextInt(spread) - random.nextInt(spread);
    }

    @Override
    public BlockState getRandomFlower(Random random, BlockPos pos, RandomPatchConfiguration1171 config) {
        return config.stateProvider.getState(Random1182.source(random), pos);
    }
}
