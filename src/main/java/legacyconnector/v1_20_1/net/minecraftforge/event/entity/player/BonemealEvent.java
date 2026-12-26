package legacyconnector.v1_20_1.net.minecraftforge.event.entity.player;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Forge 1.20.1's bonemeal event, a player event (NeoForge's is none); cancelling refuses the bonemeal, {@code ALLOW} means the mod used it. */
public class BonemealEvent extends PlayerEvent implements ICancellableEvent {
    private final Level level;
    private final BlockPos pos;
    private final BlockState block;
    private final ItemStack stack;

    public BonemealEvent(Player player, Level level, BlockPos pos, BlockState block, ItemStack stack) {
        super(player);
        this.level = level;
        this.pos = pos;
        this.block = block;
        this.stack = stack;
    }

    public Level getLevel() {
        return level;
    }

    public BlockPos getPos() {
        return pos;
    }

    public BlockState getBlock() {
        return block;
    }

    public ItemStack getStack() {
        return stack;
    }
}
