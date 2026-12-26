package org.kylebeep.legacyconnector.core;

import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * What the 1.12.2 capability providers of a stack hold (a bag's contents). Forge 1.20.1 port: 1.20.1 has no data components, and in the stack's tag legacy
 * code would see the data and clients would get it, so it is a field of the stack ({@code ItemStackLegacyViewMixin}) that is copied, saved and compared with
 * it, and never sent, as Forge 1.12.2 did. A provider changes without telling the stack, so the data is brought up to date before a copy, a save and a
 * comparison. Asked for every stack of the game: without 1.12.2 mods nothing is done, and the shim is not loaded.
 */
public final class LegacyStackData {
    private LegacyStackData() {}

    /** The 1.12.2 side, which knows the providers. */
    public interface Keeper {
        void keep(ItemStack stack);

        void beforeComparing(ItemStack a, ItemStack b);
    }

    private static volatile Keeper keeper;

    public static void keeper(Keeper k) {
        keeper = k;
    }

    /** The stack's data says what its providers hold now. */
    public static void keep(ItemStack stack) {
        Keeper k = keeper;
        if (k != null && stack != null) k.keep(stack);
    }

    /** The data of both stacks says what the providers hold now, and is there on both or on none. */
    public static void beforeComparing(ItemStack a, ItemStack b) {
        Keeper k = keeper;
        if (k != null) k.beforeComparing(a, b);
    }

    /** The data as last kept, or null. Not to be changed. */
    public static CompoundTag caps(ItemStack stack) {
        return (Object) stack instanceof LegacyViewHolder h ? h.legacyconnector$capData() : null;
    }

    /** Null or an empty tag takes it away. The shared empty stack never gets any. */
    public static void caps(ItemStack stack, CompoundTag data) {
        if (stack != ItemStack.EMPTY && (Object) stack instanceof LegacyViewHolder h) h.legacyconnector$capData(data == null || data.isEmpty() ? null : data);
    }

    /** The stack itself, or a copy without the capability data. */
    public static ItemStack withoutCaps(ItemStack stack) {
        if (stack.isEmpty() || caps(stack) == null) return stack;
        ItemStack out = stack.copy();
        caps(out, null);
        return out;
    }

    /** Whether two stacks are the same but for what capability providers hold. */
    public static boolean sameButCaps(ItemStack a, ItemStack b) {
        if (a == b) return true;
        return a.getCount() == b.getCount() && a.is(b.getItem()) && (a.isEmpty() || Objects.equals(a.getTag(), b.getTag()));
    }
}
