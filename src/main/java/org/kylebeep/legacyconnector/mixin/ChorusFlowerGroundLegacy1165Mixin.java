package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_18_2.migrate.Random1182;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.16's {@code ChorusFlowerBlock.randomTick} took the block below ({@code state.getBlock()}) and compared it with end stone, then with the plant; mods
 * redirect that call and the end stone it is compared with, so that flowers grow on their own ground. 1.21.1 asks {@code state.is(block)}.
 * {@link #lc$legacyGround} makes the two old comparisons in the old order (call, field and jump as in the 1.16.5 bytecode), translation moves the hooks
 * into it ({@code S} rows of {@code forward/1.20.1/mixin-targets.tsv}), and where its answer differs from the unhooked one, 1.21.1's two questions get it.
 * The stem's own ground, further down, was compared separately and stays the game's. Applied before mods' mixins.
 */
@Mixin(value = ChorusFlowerBlock.class, priority = 100)
public abstract class ChorusFlowerGroundLegacy1165Mixin {
    @Shadow @Final private Block plant;

    /** What the last tick's old comparisons found (server thread): 1 end stone, 2 the plant, 0 neither. */
    @Unique
    private int lc$ground;
    @Unique
    private boolean lc$hooked;

    /** Takes what the old {@code randomTick} took: a redirect may ask for it. */
    @Unique
    public void lc$legacyGround(BlockState state, ServerLevel level, BlockPos pos, Random random) {
        Block below = level.getBlockState(pos.below()).getBlock();
        if (below == Blocks.END_STONE) {
            this.lc$ground = 1;
        } else if (below == this.plant) {
            this.lc$ground = 2;
        } else {
            this.lc$ground = 0;
        }
    }

    @ModifyExpressionValue(method = "randomTick", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean lc$onEndStone(boolean endStone, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        this.lc$legacyGround(state, level, pos, Random1182.random(random));
        BlockState below = level.getBlockState(pos.below());
        this.lc$hooked = this.lc$ground != (below.is(Blocks.END_STONE) ? 1 : below.is(this.plant) ? 2 : 0);
        return this.lc$hooked ? this.lc$ground == 1 : endStone;
    }

    @ModifyExpressionValue(method = "randomTick", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean lc$onPlant(boolean plant) {
        return this.lc$hooked ? this.lc$ground == 2 : plant;
    }
}
