package legacyconnector.v1_12_2.net.minecraftforge.event.entity.player;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;

/**
 * Up to Forge 1.10: asked every tick while a player has a container open. ALLOW keeps it open, DENY closes it, without a result the container's own
 * {@code canInteractWith} decides. Posted by {@code OpenContainers1122}.
 */
@Event.HasResult
public class PlayerOpenContainerEvent extends PlayerEvent {
    private final boolean canInteractWith;

    public PlayerOpenContainerEvent(EntityPlayer player, Container openContainer) {
        this(player, openContainer.canInteractWith(player));
    }

    /** For the layer, which has the container's answer already. */
    public PlayerOpenContainerEvent(EntityPlayer player, boolean mcc$canInteractWith) {
        super(player);
        this.canInteractWith = mcc$canInteractWith;
    }
}
