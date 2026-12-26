package org.kylebeep.legacyconnector.v1_16_5.migrate;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Forge 28's to 36's {@code PlayerEvent.Visibility}. Only {@code ForgeHooks.getPlayerVisibilityDistance} posted it, which none of their patches to Minecraft
 * called any more, so a handler never ran; it is not posted here either (what works since Forge 36 is {@code LivingVisibilityEvent}).
 */
public class PlayerVisibility1165 extends PlayerEvent {
    private double visibilityModifier = 1.0;

    public PlayerVisibility1165(Player player) {
        super(player);
    }

    public void modifyVisibility(double factor) {
        visibilityModifier *= factor;
    }

    public double getVisibilityModifier() {
        return visibilityModifier;
    }

    public Player getPlayer() {
        return getEntity();
    }
}
