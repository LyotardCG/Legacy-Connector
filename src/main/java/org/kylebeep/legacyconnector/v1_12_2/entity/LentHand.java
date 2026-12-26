package org.kylebeep.legacyconnector.v1_12_2.entity;

import java.util.function.Supplier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A hand that holds another stack for the length of a click ({@code EntityPlayer.interact(entity, stack, hand)} up to 1.10.2, which used the stack passed
 * and left the inventory alone). What gives the player items meanwhile finds the inventory as it is: the held stack in its slot, neither free nor lost.
 * A stack written to the hand itself replaces the held one, as it did.
 */
public final class LentHand implements AutoCloseable {
    private static final ThreadLocal<LentHand> LENT = new ThreadLocal<>();

    private final LentHand outer;
    private final Inventory inventory;
    private final int slot;
    private final ItemStack lent;
    private ItemStack held;

    private LentHand(LentHand outer, Inventory inventory, int slot, ItemStack held, ItemStack lent) {
        this.outer = outer;
        this.inventory = inventory;
        this.slot = slot;
        this.held = held;
        this.lent = lent;
    }

    /** From now to {@link #close()} the hand, which holds {@code lent} already, belongs to {@code held}. */
    public static LentHand of(Player player, InteractionHand hand, ItemStack held, ItemStack lent) {
        Inventory inventory = player.getInventory();
        var loan = new LentHand(LENT.get(), inventory, hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : inventory.selected, held, lent);
        LENT.set(loan);
        return loan;
    }

    /** The stack that belongs to the hand: the one held before, or what an empty hand was given during the click. */
    public ItemStack held() {
        return held;
    }

    @Override
    public void close() {
        if (outer == null) LENT.remove();
        else LENT.set(outer);
    }

    /** Runs something that looks for room in the inventory, with the stacks in their slots that belong there. */
    public static <T> T withHeld(Inventory inventory, Supplier<T> run) {
        LentHand loan = LENT.get();
        if (loan == null) return run.get();
        if (loan.outer == null) LENT.remove();
        else LENT.set(loan.outer);
        try {
            ItemStack now = loan.inventory == inventory ? inventory.getItem(loan.slot) : null;
            // another stack was written to the hand: it is the held one
            if (now == null || now != loan.lent && !now.isEmpty()) return withHeld(inventory, run);
            put(inventory, loan.slot, loan.held);
            try {
                return withHeld(inventory, run);
            } finally {
                loan.held = inventory.getItem(loan.slot);
                put(inventory, loan.slot, now);
            }
        } finally {
            LENT.set(loan);
        }
    }

    /** No event, sound or change count: nothing changes for the player. */
    private static void put(Inventory inventory, int slot, ItemStack stack) {
        if (slot == Inventory.SLOT_OFFHAND) inventory.offhand.set(0, stack);
        else inventory.items.set(slot, stack);
    }
}
