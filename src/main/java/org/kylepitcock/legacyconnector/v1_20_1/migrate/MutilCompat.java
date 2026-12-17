package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * mUtil 6 (1.20.1) members that mUtil 7 (1.21.1) no longer has; the loader points the calls here ({@code lib-classes.tsv}, {@code lib-calls.tsv}).
 */
public final class MutilCompat {
    private MutilCompat() {}

    /**
     * {@code gui.ToggleableSlot}: an item handler slot that can be switched off (then it is hidden, and nothing can be put in or taken out). mUtil 7 dropped
     * the class.
     */
    public static class ToggleableSlot extends SlotItemHandler {
        private boolean enabled = true;

        public ToggleableSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        public void toggle(boolean enabled) {
            this.enabled = enabled;
        }

        @Override
        public boolean isActive() {
            return enabled;
        }

        @Override
        public boolean mayPickup(Player player) {
            return enabled && super.mayPickup(player);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return enabled && super.mayPlace(stack);
        }
    }

    /**
     * The level of a dimension key on the running server: {@code PacketHandler.sendToAllPlayersNear(packet, pos, range, dimension)} became
     * {@code (packet, level, pos, range)} in mUtil 7 ({@code =args} row). Null without a server or for an unknown dimension.
     */
    public static ServerLevel serverLevel(ResourceKey<Level> dimension) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.getLevel(dimension);
    }
}
