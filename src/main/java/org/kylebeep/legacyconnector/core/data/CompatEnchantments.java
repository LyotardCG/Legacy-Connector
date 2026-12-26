package org.kylebeep.legacyconnector.core.data;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Unit;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Properties of legacy enchantments that 1.21.1's enchantment data has no field for, kept as effect components of the generated entry (synced with it). */
public final class CompatEnchantments {
    public static final DeferredRegister<DataComponentType<?>> REGISTER = DeferredRegister.create(Registries.ENCHANTMENT_EFFECT_COMPONENT_TYPE, "legacyconnector");

    /**
     * The lowest level ({@code Enchantment.getMinLevel}), which every version up to 1.20.6 let an enchantment choose; 1.21.1 always answers 1. The
     * enchanting table, loot, villagers' books and the creative tabs still ask the method, so they follow it. Written only when it is above 1.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MIN_LEVEL = REGISTER.register("min_level",
            () -> DataComponentType.<Integer>builder().persistent(ExtraCodecs.POSITIVE_INT).build());

    /**
     * Forge's {@code isAllowedOnBooks} answering no: the enchanting table does not put it on a book, but still on the items it takes. 1.21.1's table
     * has one list for both ({@code #in_enchanting_table}) and offers a book everything on it.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> NOT_ON_BOOKS = REGISTER.register("not_on_books",
            () -> DataComponentType.<Unit>builder().persistent(Unit.CODEC).build());

    private CompatEnchantments() {}

    /** The enchantments a generated one can not be on an item with: the game asks both sides, so naming them in the mod's file is enough. */
    public static void writeExclusive(JsonObject enchantment, java.util.Collection<String> others) {
        if (others.isEmpty()) return;
        com.google.gson.JsonArray ids = new com.google.gson.JsonArray();
        for (String id : new java.util.TreeSet<>(others)) ids.add(id);
        enchantment.add("exclusive_set", ids);
    }

    /** Marks a generated enchantment file as not allowed on books. */
    public static void writeNotOnBooks(JsonObject enchantment) {
        effects(enchantment).add("legacyconnector:not_on_books", new JsonObject());
    }

    public static boolean notOnBooks(Enchantment enchantment) {
        return NOT_ON_BOOKS.isBound() && enchantment.effects().has(NOT_ON_BOOKS.get());
    }

    private static JsonObject effects(JsonObject enchantment) {
        JsonObject effects = enchantment.getAsJsonObject("effects");
        if (effects == null) enchantment.add("effects", effects = new JsonObject());
        return effects;
    }

    /** Adds the lowest level to a generated enchantment file. */
    public static void writeMinLevel(JsonObject enchantment, int min, int max) {
        int level = Math.min(min, max);
        if (level <= 1) return;
        effects(enchantment).addProperty("legacyconnector:min_level", level);
    }

    /** The lowest level of an enchantment; {@code original} for one that does not state it. */
    public static int minLevel(Enchantment enchantment, int original) {
        if (!MIN_LEVEL.isBound()) return original;
        Integer level = enchantment.effects().get(MIN_LEVEL.get());
        return level == null ? original : level;
    }
}
