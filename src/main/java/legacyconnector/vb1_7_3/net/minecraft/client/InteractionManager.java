package legacyconnector.vb1_7_3.net.minecraft.client;

/** The original controller's HUD and reach queries, resolved for the current callback actor. */
public class InteractionManager {
    protected final Minecraft minecraft;

    public InteractionManager(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    public boolean canBeRendered() {
        var player = Minecraft.mcc$get$player(minecraft);
        return player == null || !(player.mcc$modern instanceof net.minecraft.world.entity.player.Player nativePlayer)
                || !nativePlayer.isCreative() && !nativePlayer.isSpectator();
    }

    public float getReachDistance() {
        var player = Minecraft.mcc$get$player(minecraft);
        return player != null && player.mcc$modern instanceof net.minecraft.world.entity.player.Player nativePlayer
                ? (float) nativePlayer.blockInteractionRange() : 4.0F;
    }

    /**
     * Beta's single-player {@code windowClick}: the click goes to the player's open container ({@code player.currentScreenHandler.onSlotClick});
     * the window id is not checked, as Beta's controller did not (inventory sorters drive the inventory this way).
     */
    public legacyconnector.vb1_7_3.net.minecraft.item.ItemStack clickSlot(int syncId, int slot, int button, boolean quick,
            legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity player) {
        if (player == null) return null;
        var handler = player.currentScreenHandler != null ? player.currentScreenHandler : player.playerScreenHandler;
        return handler == null ? null : handler.onSlotClick(slot, button, quick, player);
    }
}
