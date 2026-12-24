package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * {@code EnchantRandomlyFunction.randomApplicableEnchantment()} of a mod that builds loot before a world exists (Placebo 1.16's chest builder in
 * common setup): 1.21.1 needs the enchantment registry to name the {@code #minecraft:on_random_loot} tag, so the tag is looked up when the loot rolls,
 * from the level's registries. That tag is exactly the set 1.16 picked from ({@code Enchantment.isDiscoverable}: everything but Soul Speed, and the later
 * Swift Sneak and Wind Burst; Mending, Frost Walker and the curses roll), and the layer adds discoverable legacy enchantments to it.
 * <p>
 * Built in code only (a mod's loot added at run time); it reports vanilla's enchant-randomly type, so it is never written to a data pack.
 */
public final class RollTimeEnchantRandomly1201 extends LootItemConditionalFunction {
    private final boolean onlyCompatible;

    RollTimeEnchantRandomly1201(List<LootItemCondition> conditions, boolean onlyCompatible) {
        super(conditions);
        this.onlyCompatible = onlyCompatible;
    }

    @Override
    public LootItemFunctionType<? extends LootItemConditionalFunction> getType() {
        return LootItemFunctions.ENCHANT_RANDOMLY;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        return resolved(context.getLevel().registryAccess()).apply(stack, context);
    }

    /** Vanilla's enchant-randomly function over the {@code on_random_loot} tag of these registries, with this function's switch. */
    LootItemFunction resolved(net.minecraft.core.HolderLookup.Provider registries) {
        var lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        EnchantRandomlyFunction.Builder b = EnchantRandomlyFunction.randomEnchantment().withOneOf(lookup.getOrThrow(EnchantmentTags.ON_RANDOM_LOOT));
        if (!onlyCompatible) b.allowingIncompatibleEnchantments();
        return b.build();
    }

    boolean onlyCompatible() {
        return onlyCompatible;
    }

    List<LootItemCondition> conditions() {
        return predicates;
    }

    /** The builder handed to the mod: its conditions and switches as the vanilla builder takes them, built into the roll-time function. */
    public static final class Builder extends EnchantRandomlyFunction.Builder {
        private boolean onlyCompatible = true;

        @Override
        public EnchantRandomlyFunction.Builder allowingIncompatibleEnchantments() {
            onlyCompatible = false;
            return this;
        }

        @Override
        public LootItemFunction build() {
            return new RollTimeEnchantRandomly1201(getConditions(), onlyCompatible);
        }
    }
}
