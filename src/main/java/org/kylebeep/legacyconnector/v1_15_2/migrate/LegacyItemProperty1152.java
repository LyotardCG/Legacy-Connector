package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Minecraft 1.15.2's {@code ItemPropertyFunction} (MCP {@code IItemPropertyGetter}; {@code forward/1.15.2/mc-classes.tsv}). 1.15 mods hand one to
 * {@code item.addPropertyOverride(id, getter)} in the item's constructor, on a dedicated server too, where 1.21.1's interface (a client class) does not
 * exist; so it is a common class here, and {@link Items1152#addProperty} registers the 1.21.1 one on a client.
 */
@FunctionalInterface
public interface LegacyItemProperty1152 {
    float call(ItemStack stack, Level level, LivingEntity holder);
}
