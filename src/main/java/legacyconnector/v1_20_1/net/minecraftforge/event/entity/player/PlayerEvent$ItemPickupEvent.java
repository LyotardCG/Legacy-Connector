package legacyconnector.v1_20_1.net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Forge 1.20.1's {@code PlayerEvent.ItemPickupEvent}. NeoForge's {@code ItemEntityPickupEvent.Post} is no player event any more, so a mod that handled it as
 * one (a listener for any {@code LivingEvent}) failed its cast in the server tick. {@code getStack()} holds what was picked up, not the whole stack.
 */
public class PlayerEvent$ItemPickupEvent extends PlayerEvent {
    private final ItemEntity originalEntity;
    private final ItemStack stack;

    public PlayerEvent$ItemPickupEvent(Player player, ItemEntity originalEntity, ItemStack stack) {
        super(player);
        this.originalEntity = originalEntity;
        this.stack = stack;
    }

    public ItemStack getStack() {
        return stack;
    }

    public ItemEntity getOriginalEntity() {
        return originalEntity;
    }
}
