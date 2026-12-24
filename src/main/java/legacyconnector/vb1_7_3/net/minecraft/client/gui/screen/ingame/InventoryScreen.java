package legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.ingame;

import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;

/** Typed view of the player's native inventory for original legacy screen callbacks. */
public class InventoryScreen extends HandledScreen {
    /** Beta's GuiInventory shows the player's own container. */
    public InventoryScreen(PlayerEntity player) { super(player == null ? null : player.playerScreenHandler); }
    @Override protected void drawBackground(float delta) {}
}
