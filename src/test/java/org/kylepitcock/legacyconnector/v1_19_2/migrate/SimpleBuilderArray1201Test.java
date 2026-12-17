package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MiscCompat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** A legacy simpleBuilder function typed with LootItemCondition[] (Mantle's, TConstruct's loot injection) gets an array, not 1.21.1's List. */
class SimpleBuilderArray1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        Worldgen1192Test.bootstrap();
    }

    @Test
    void theLegacyFunctionGetsAnArray() {
        LootItemFunction made = new LootItemFunction() {
            @Override
            public net.minecraft.world.level.storage.loot.functions.LootItemFunctionType<? extends LootItemFunction> getType() {
                return null;
            }

            @Override
            public net.minecraft.world.item.ItemStack apply(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.storage.loot.LootContext context) {
                return stack;
            }
        };
        Object[] seen = new Object[1];
        java.util.function.Function<LootItemCondition[], LootItemFunction> legacy = conditions -> {
            seen[0] = conditions;
            return made;
        };
        assertSame(made, MiscCompat.simpleBuilder(legacy).build());
        assertEquals(LootItemCondition[].class, seen[0].getClass());
    }
}
