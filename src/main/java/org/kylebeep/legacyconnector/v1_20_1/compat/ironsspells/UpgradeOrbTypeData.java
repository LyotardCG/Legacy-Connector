package org.kylebeep.legacyconnector.v1_20_1.compat.ironsspells;

import io.redspace.ironsspellbooks.item.armor.UpgradeOrbType;
import io.redspace.ironsspellbooks.registries.ComponentRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;

/** Stands in for {@code UpgradeOrbTypeData} of 1.20.1: the orb type of a stack, a tag there and the mod's own component in 1.21.1. */
public record UpgradeOrbTypeData(ResourceKey<UpgradeOrbType> type) {
    /** Null for a stack without one. */
    public static UpgradeOrbTypeData get(ItemStack stack) {
        ResourceKey<UpgradeOrbType> type = stack.get(ComponentRegistry.UPGRADE_ORB_TYPE.get());
        return type == null ? null : new UpgradeOrbTypeData(type);
    }

    public static void set(ItemStack stack, UpgradeOrbTypeData data) {
        stack.set(ComponentRegistry.UPGRADE_ORB_TYPE.get(), data.type());
    }

    public static boolean has(ItemStack stack) {
        return stack.has(ComponentRegistry.UPGRADE_ORB_TYPE.get());
    }
}
