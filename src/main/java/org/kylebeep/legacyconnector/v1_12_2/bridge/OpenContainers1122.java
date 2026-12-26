package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.event.entity.player.PlayerOpenContainerEvent;
import net.minecraft.world.entity.player.Player;

/** Whether an open container may stay open: Forge 1.9 and 1.10 let mods answer through {@link PlayerOpenContainerEvent}. */
public final class OpenContainers1122 {
    private OpenContainers1122() {}

    /**
     * Asked for the player's own inventory too, which is the open container while no other is: Forge did the same.
     *
     * @param own the menu's own answer (distance, block still there)
     * @return the handlers' answer when one gave any, else {@code own}
     */
    public static boolean mayStayOpen(Player player, boolean own) {
        if (player == null) return own;
        if (!MinecraftForge.EVENT_BUS.mcc$hasListeners(PlayerOpenContainerEvent.class)) return own;
        if (!(EntityBridge1122.wrap(player) instanceof EntityPlayer legacy)) return own;
        return ask(new PlayerOpenContainerEvent(legacy, own), own);
    }

    static boolean ask(PlayerOpenContainerEvent event, boolean own) {
        MinecraftForge.EVENT_BUS.post(event);
        return switch (event.getResult()) {
            case ALLOW -> true;
            case DENY -> false;
            default -> own;
        };
    }
}
