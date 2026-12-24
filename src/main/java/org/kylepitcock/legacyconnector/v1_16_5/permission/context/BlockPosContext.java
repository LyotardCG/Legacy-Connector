package org.kylepitcock.legacyconnector.v1_16_5.permission.context;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;

/** Forge 36's context of a player acting on a block (the state is read from the world when the mod passed none). */
public class BlockPosContext extends PlayerContext {
    private final BlockPos blockPos;
    private BlockState blockState;
    private final Direction facing;

    public BlockPosContext(Player player, BlockPos pos, BlockState state, Direction facing) {
        super(player);
        this.blockPos = pos;
        this.blockState = state;
        this.facing = facing;
    }

    public BlockPosContext(Player player, ChunkPos pos) {
        this(player, new BlockPos(pos.getMinBlockX() + 8, 0, pos.getMinBlockZ() + 8), null, null);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(ContextKey<T> key) {
        if (key.equals(ContextKeys.POS)) return (T) blockPos;
        if (key.equals(ContextKeys.BLOCK_STATE)) {
            if (blockState == null && getWorld() != null) blockState = getWorld().getBlockState(blockPos);
            return (T) blockState;
        }
        if (key.equals(ContextKeys.FACING)) return (T) facing;
        return super.get(key);
    }

    @Override
    protected boolean covers(ContextKey<?> key) {
        return key.equals(ContextKeys.POS) || key.equals(ContextKeys.BLOCK_STATE) || facing != null && key.equals(ContextKeys.FACING);
    }

    @Override
    public boolean has(ContextKey<?> key) {
        return covers(key) || super.has(key);
    }
}
