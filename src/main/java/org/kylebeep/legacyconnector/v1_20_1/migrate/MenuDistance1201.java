package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.Block;

/**
 * How far a player may be from the block of an old mod's menu: 8 blocks from the feet to the block's centre in 1.14.4 to 1.20.1. 1.21.1 measures from the eyes to the
 * block with the player's block reach plus 4. The game's method is still the one asked, because mods hook it (menus on moving contraptions); only its distance is the
 * old one while an old mod asks (the layer's mixin of that method).
 */
public final class MenuDistance1201 {
    private static final ThreadLocal<Boolean> ASKED = new ThreadLocal<>();

    private MenuDistance1201() {}

    /** Reaches the game's protected static method. */
    private abstract static class Menu extends AbstractContainerMenu {
        private Menu() { super(null, 0); }

        static boolean ask(ContainerLevelAccess access, Player player, Block block) { return stillValid(access, player, block); }
    }

    /** {@code AbstractContainerMenu.stillValid(access, player, block)} asked by an old mod. */
    public static boolean stillValid(ContainerLevelAccess access, Player player, Block block) {
        Boolean before = ASKED.get();
        ASKED.set(Boolean.TRUE);
        try {
            return Menu.ask(access, player, block);
        } finally {
            if (before == null) ASKED.remove();
            else ASKED.set(before);
        }
    }

    /** Whether an old mod's menu is being asked on this thread. */
    public static boolean asked() {
        return ASKED.get() != null;
    }

    /** From the player's feet to the block's centre, the edge included. */
    public static boolean within(Player player, BlockPos pos, int distance) {
        return player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= (double) (distance * distance);
    }
}
