package org.kylebeep.legacyconnector.core;

import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * What {@code EntityItem.onCollideWithPlayer} of 1.7.10 and 1.12.2 did once the mods had been asked, for the cases the game itself cannot finish:
 * a mod took the item ({@code ALLOW}: nothing goes into the inventory, the rest of the pickup happens), or left another stack in the entity than the
 * one the game goes on with. Cancelling refuses the pickup; {@code DENY} never did anything.
 */
public final class ItemPickups {
    private ItemPickups() {}

    /** The item on the ground and the player over it, as far as the rules ask. */
    public interface Ground {
        /** The pickup delay is over (a mod can set one while it is asked) and the item is not reserved for somebody else. */
        boolean free();

        /** What the entity holds now. */
        ItemStack held();

        /** Puts the stack into the inventory and counts it down by what fitted; true when the last bit of it moved. */
        boolean add(ItemStack stack);

        /** The pickup events that follow; the part picked up is {@code original} less what the entity still holds. */
        void tell(ItemStack original);

        /** The flight into the player. */
        void fly(int count);

        void remove();

        void count(Item item, int count);
    }

    /** 1.7.10: count and stack are read after the event, and a stack the mods used up counts as picked up. {@code before}: the stack before the event. */
    public static void rest1710(Ground ground, boolean allow, ItemStack before) {
        if (!ground.free()) return;
        ItemStack stack = ground.held();
        Item item = stack.isEmpty() ? before.getItem() : stack.getItem();
        int count = stack.getCount();
        ItemStack original = stack.copy();
        if (!allow && count > 0 && !ground.add(stack)) return;
        ground.tell(original);
        ground.fly(count);
        if (stack.isEmpty()) ground.remove();
        ground.count(item, count);
    }

    /** 1.12.2: goes on with the stack and the count from before the event; a part that found room is reported too. */
    public static void rest1122(Ground ground, boolean allow, ItemStack stack, ItemStack before) {
        ItemStack original = stack.copy();
        if (!ground.free()) return;
        if (!allow && !ground.add(stack) && original.getCount() <= ground.held().getCount()) return;
        ground.tell(original);
        if (stack.isEmpty()) {
            ground.fly(before.getCount());
            ground.remove();
            if (stack != ItemStack.EMPTY) stack.setCount(before.getCount());
        }
        ground.count(before.getItem(), before.getCount());
    }

    /** Whether the mods are asked at all: once the delay is over, for an item that is still there and that nobody refused or took already. */
    public static boolean asks(net.minecraftforge.event.entity.player.EntityItemPickupEvent e) {
        ItemEntity entity = e.getItem();
        // an entity that was merged away has an empty stack; the old games never reported those, and handlers read the stack unchecked
        return !entity.hasPickUpDelay() && entity.isAlive() && !entity.getItem().isEmpty() && !e.isCanceled() && e.getResult() != net.minecraftforge.eventbus.api.Event.Result.ALLOW;
    }

    /** An item entity of the game. {@code told} runs before the events. */
    public static Ground ground(ItemEntity entity, Player player, Runnable told) {
        return new Ground() {
            @Override
            public boolean free() {
                // the old games let anybody take a reserved item in its last 200 ticks
                return !entity.hasPickUpDelay() && (entity.target == null || entity.lifespan - entity.getAge() <= 200 || entity.target.equals(player.getUUID()));
            }

            @Override
            public ItemStack held() {
                return entity.getItem();
            }

            @Override
            public boolean add(ItemStack stack) {
                return player.getInventory().add(stack);
            }

            @Override
            public void tell(ItemStack original) {
                told.run();
                ForgeEventFactory.firePlayerItemPickupEvent(player, entity, original); // the bridges of all versions listen to it, as modern mods do
            }

            @Override
            public void fly(int count) {
                player.take(entity, count);
            }

            @Override
            public void remove() {
                entity.discard();
            }

            @Override
            public void count(Item item, int count) {
                if (count > 0) player.awardStat(Stats.ITEM_PICKED_UP.get(item), count);
                player.onItemPickup(entity);
            }
        };
    }
}
