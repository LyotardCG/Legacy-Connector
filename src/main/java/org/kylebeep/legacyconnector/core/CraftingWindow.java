package org.kylebeep.legacyconnector.core;

import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * The window a crafting recipe is being asked for. 1.21 hands a recipe the stacks alone; before 1.13 the grid named the container it lay in
 * ({@code InventoryCrafting.eventHandler}), which recipes read to find the crafting table or the player.
 */
public final class CraftingWindow {
    private static final ThreadLocal<AbstractContainerMenu> CURRENT = new ThreadLocal<>();

    private CraftingWindow() {}

    /** Before a window looks up or checks a recipe; the answer goes to {@link #end}. */
    public static AbstractContainerMenu begin(AbstractContainerMenu menu) {
        AbstractContainerMenu before = CURRENT.get();
        CURRENT.set(menu);
        return before;
    }

    public static void end(AbstractContainerMenu before) {
        if (before == null) CURRENT.remove();
        else CURRENT.set(before);
    }

    /** The window: of the lookup in progress, else the one the player who takes a result has open; null when there is none (a machine, a recipe viewer). */
    public static AbstractContainerMenu current() {
        AbstractContainerMenu menu = CURRENT.get();
        if (menu != null) return menu;
        var player = net.neoforged.neoforge.common.CommonHooks.getCraftingPlayer();
        return player == null ? null : player.containerMenu;
    }
}
