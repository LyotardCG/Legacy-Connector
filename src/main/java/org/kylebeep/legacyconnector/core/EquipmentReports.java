package org.kylebeep.legacyconnector.core;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Tells the game when a hosted mob whose mod answers for a slot itself wears something else. The old games compared the slots every tick; the game
 * still does, but a performance mod may skip that until {@code onEquipItem} says that something changed, and a mod's own list never passes there: the
 * players saw the first change only. Without a sound or a game event, for the old mobs made none: a mod plays its own.
 */
public final class EquipmentReports {
    private final Map<EquipmentSlot, ItemStack> seen = new EnumMap<>(EquipmentSlot.class);
    private boolean reporting;

    /** Whether a report is under way, which nobody is to hear. */
    public static boolean quiet(EquipmentReports reports) {
        return reports != null && reports.reporting;
    }

    /** Looks at a slot, each tick before the game compares it. */
    public void look(LivingEntity mob, EquipmentSlot slot) {
        ItemStack now = mob.getItemBySlot(slot), before = seen.getOrDefault(slot, ItemStack.EMPTY);
        if (ItemStack.matches(before, now)) return;
        // the mod may go on changing its own stack, and who follows the reported stacks by instance must get each of them once as new and once as old
        ItemStack kept = now.copy();
        seen.put(slot, kept);
        reporting = true;
        try {
            // a changed count alone is no other item to onEquipItem, but it is to the game's comparison
            mob.onEquipItem(slot, ItemStack.isSameItemSameComponents(before, kept) ? ItemStack.EMPTY : before, kept);
        } finally {
            reporting = false;
        }
    }
}
