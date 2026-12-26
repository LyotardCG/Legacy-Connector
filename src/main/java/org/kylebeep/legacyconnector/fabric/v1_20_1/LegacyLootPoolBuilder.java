package org.kylebeep.legacyconnector.fabric.v1_20_1;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.util.List;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;

/** Fabric API's {@code FabricLootPoolBuilder} of loot api v1 (deprecated since 1.19, gone in 1.21): vanilla's builder that also takes finished parts. */
public class LegacyLootPoolBuilder extends LootPool.Builder {
    /** Private in the game, and {@code FabricLootPool.getFunctions} showed it. */
    private static final MethodHandle FUNCTIONS;

    static {
        try {
            FUNCTIONS = MethodHandles.privateLookupIn(LootPool.class, MethodHandles.lookup()).findGetter(LootPool.class, "functions", List.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    protected LegacyLootPoolBuilder() {}

    public static LegacyLootPoolBuilder builder() {
        return new LegacyLootPoolBuilder();
    }

    public static LegacyLootPoolBuilder of(LootPool pool) {
        return builder().copyFrom(pool, true);
    }

    @SuppressWarnings("unchecked")
    static List<LootItemFunction> functions(LootPool pool) {
        try {
            return (List<LootItemFunction>) FUNCTIONS.invoke(pool);
        } catch (Throwable e) {
            throw new IllegalStateException("cannot read a loot pool's functions", e);
        }
    }

    public LegacyLootPoolBuilder rolls(NumberProvider rolls) {
        setRolls(rolls);
        return this;
    }

    public LegacyLootPoolBuilder with(LootPoolEntryContainer.Builder<?> entry) {
        add(entry);
        return this;
    }

    public LegacyLootPoolBuilder conditionally(LootItemCondition.Builder condition) {
        when(condition);
        return this;
    }

    @Override
    public LegacyLootPoolBuilder apply(LootItemFunction.Builder function) {
        super.apply(function);
        return this;
    }

    public LegacyLootPoolBuilder withEntry(LootPoolEntryContainer entry) {
        add(new Built(entry));
        return this;
    }

    public LegacyLootPoolBuilder withCondition(LootItemCondition condition) {
        when(() -> condition);
        return this;
    }

    public LegacyLootPoolBuilder withFunction(LootItemFunction function) {
        return apply(() -> function);
    }

    /** The entries, conditions and functions of a finished pool, without its rolls. */
    public LegacyLootPoolBuilder copyFrom(LootPool pool) {
        return copyFrom(pool, false);
    }

    public LegacyLootPoolBuilder copyFrom(LootPool pool, boolean copyRolls) {
        pool.entries.forEach(this::withEntry);
        pool.conditions.forEach(this::withCondition);
        functions(pool).forEach(this::withFunction);
        if (copyRolls) {
            setRolls(pool.getRolls());
            setBonusRolls(pool.getBonusRolls());
        }
        return this;
    }

    /** A finished entry where the game takes a builder of one. */
    private static final class Built extends LootPoolEntryContainer.Builder<Built> {
        private final LootPoolEntryContainer entry;

        Built(LootPoolEntryContainer entry) {
            this.entry = entry;
        }

        @Override
        protected Built getThis() {
            return this;
        }

        @Override
        public LootPoolEntryContainer build() {
            return entry;
        }
    }
}
