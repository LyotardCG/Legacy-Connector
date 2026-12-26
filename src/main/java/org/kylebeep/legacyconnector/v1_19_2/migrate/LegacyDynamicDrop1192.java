package org.kylebeep.legacyconnector.v1_19_2.migrate;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;

/**
 * 1.14 to 1.19.2's {@code LootContext.DynamicDrop} (stage C renames it to this one): the contents a block adds to its own drops ({@code minecraft:contents} in
 * its loot table), usually a lambda. It took the loot context first; 1.20's {@code LootParams.DynamicDrop} takes the consumer alone, so a mod's could not be
 * called.
 */
@FunctionalInterface
public interface LegacyDynamicDrop1192 {
    void add(LootContext context, Consumer<ItemStack> output);

    /** The 1.21.1 form; {@code context} is asked when the loot table comes to the drop. */
    static LootParams.DynamicDrop host(LegacyDynamicDrop1192 drop, Supplier<LootContext> context) {
        return output -> drop.add(context.get(), output);
    }
}
