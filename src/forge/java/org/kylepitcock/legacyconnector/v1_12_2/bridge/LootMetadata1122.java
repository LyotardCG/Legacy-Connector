package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Preserves modern loot metadata that has no corresponding 1.12 table fields. Forge 1.20.1: the fields are opened by the access
 * transformer (arrays here, Lists on NeoForge 1.21.1), so production's SRG names need no reflection by name.
 */
public final class LootMetadata1122 {
    private LootMetadata1122() {}

    /** The table's random sequence id: the only final instance ResourceLocation field (found by type, its SRG name is not needed). */
    private static final Field RANDOM_SEQUENCE = randomSequenceField();

    private static Field randomSequenceField() {
        for (Field f : LootTable.class.getDeclaredFields()) {
            int m = f.getModifiers();
            if (f.getType() == ResourceLocation.class && !Modifier.isStatic(m) && Modifier.isFinal(m)) {
                f.setAccessible(true);
                return f;
            }
        }
        throw new IllegalStateException("LootTable has no random sequence field");
    }

    public static List<LootItemCondition> conditions(LootPool pool) {
        return List.of(pool.conditions);
    }

    public static List<LootItemFunction> functions(LootPool pool) {
        return List.of(pool.functions);
    }

    public static List<LootPool> pools(LootTable table) {
        return List.copyOf(table.pools);
    }

    public static void removePool(LootTable table, LootPool pool) {
        if (!table.pools.remove(pool)) throw new IllegalStateException("Native loot pool is no longer present");
    }

    /** Copies the source's modern-only table metadata onto replacement pools, without mutating either input. */
    public static LootTable withReplacementPools(LootTable source, LootTable replacement) {
        var builder = LootTable.lootTable().setParamSet(source.getParamSet());
        try {
            if (RANDOM_SEQUENCE.get(source) instanceof ResourceLocation id) builder.setRandomSequence(id);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read the loot table's random sequence", e);
        }
        for (var function : source.functions) builder.apply(() -> function);
        LootTable result = builder.build();
        for (var pool : replacement.pools) result.addPool(pool);
        return result;
    }
}
