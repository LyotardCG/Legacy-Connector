package org.kylebeep.legacyconnector.v1_20_1.compat.ironsspells;

import io.redspace.ironsspellbooks.registries.ComponentRegistry;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;

/** Stands in for {@code CastingImplementData} of 1.20.1: whether a stack casts the spells it holds, a tag there and a component in 1.21.1. */
public class CastingImplementData {
    public static boolean has(ItemStack stack) {
        return stack.has(ComponentRegistry.CASTING_IMPLEMENT.get());
    }

    public static boolean get(ItemStack stack) {
        return has(stack);
    }

    public static void set(ItemStack stack, boolean value) {
        if (value) stack.set(ComponentRegistry.CASTING_IMPLEMENT.get(), Unit.INSTANCE);
        else stack.remove(ComponentRegistry.CASTING_IMPLEMENT.get());
    }
}
