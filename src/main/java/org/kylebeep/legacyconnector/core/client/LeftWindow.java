package org.kylebeep.legacyconnector.core.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * The player's inventory opens straight from a mod's container screen (inventory tabs: {@code displayGuiScreen(new GuiInventory(player))}). Until 1.12 every
 * container GUI made its own container the player's open one when it was shown ({@code GuiContainer.initGui}); the game's inventory screen no longer does,
 * and its clicks are ignored while another window is the open one.
 */
public final class LeftWindow {
    private LeftWindow() {}

    /** Whether {@code next} shows the player's own inventory. */
    public static boolean showsInventory(Screen next) {
        var player = Minecraft.getInstance().player;
        return player != null && next instanceof EffectRenderingInventoryScreen<?> screen
                && (screen.getMenu() == player.inventoryMenu || screen instanceof CreativeModeInventoryScreen);
    }

    /** Makes the inventory the client player's open window again when {@code left} still is, and closes {@code left} on the server. */
    public static void leave(AbstractContainerMenu left) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || left == null || left == mc.player.inventoryMenu || mc.player.containerMenu != left) return;
        mc.player.containerMenu = mc.player.inventoryMenu;
        if (left.containerId > 0 && mc.getConnection() != null) mc.getConnection().send(new ServerboundContainerClosePacket(left.containerId));
    }
}
