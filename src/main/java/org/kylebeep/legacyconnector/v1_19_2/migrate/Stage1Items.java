package org.kylebeep.legacyconnector.v1_19_2.migrate;

import java.util.Objects;
import net.minecraft.world.item.ItemStack;

/**
 * Forward stage C (1.19.2 -> 1.20.1), stage 1 rows for item stacks (forward/1.19.2/mc-calls.tsv). Each method stands for a 1.19.2 member
 * the translated code called; the comment names it.
 */
public final class Stage1Items {
    private Stage1Items() {}

    /** {@code stack.sameItem(other)} / {@code sameItemStackIgnoreDurability(other)}: the other stack is not empty and holds the same item. */
    public static boolean sameItem(ItemStack stack, ItemStack other) {
        return !other.isEmpty() && stack.is(other.getItem());
    }

    /** {@code ItemStack.isSame(a, b)} / {@code isSameIgnoreDurability(a, b)}: the same stack, or two non-empty stacks of the same item. */
    public static boolean isSame(ItemStack a, ItemStack b) {
        if (a == b) return true;
        return !a.isEmpty() && !b.isEmpty() && a.is(b.getItem());
    }

    /** {@code ItemStack.tagMatches(a, b)}: both empty, or the same data (the 1.19.2 tag is the component patch now) and the same attached capabilities. */
    public static boolean tagMatches(ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) return true;
        if (a.isEmpty() || b.isEmpty()) return false;
        Boolean same = legacyconnector.v1_20_1.Caps1201.sameStack(a, b);
        return same != null ? same : Objects.equals(a.getComponentsPatch(), b.getComponentsPatch());
    }

    /** {@code new MenuType<>(supplier)}: 1.19.3 added the feature flags a menu type needs; a 1.19.2 menu was always enabled (vanilla flags). */
    public static net.minecraft.world.flag.FeatureFlagSet menuFlags(net.minecraft.world.inventory.MenuType.MenuSupplier<?> supplier) {
        return net.minecraft.world.flag.FeatureFlags.VANILLA_SET;
    }

    /** The feature flags 1.19.3 gave the entity type constructor: a 1.16-1.19.2 entity type (built or subclassed by a mod) is always enabled. */
    public static net.minecraft.world.flag.FeatureFlagSet entityFlags() {
        return net.minecraft.world.flag.FeatureFlags.VANILLA_SET;
    }
}
