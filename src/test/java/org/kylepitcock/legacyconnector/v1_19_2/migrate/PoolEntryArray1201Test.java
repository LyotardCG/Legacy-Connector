package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.Round6Compat;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Legacy code that writes LootPool.entries and then writes into a second read of it (ATM7: TConstruct's loot injection left null tails). */
class PoolEntryArray1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        Worldgen1192Test.bootstrap();
    }

    @Test
    void writesIntoALaterReadOfTheFieldReachThePool() {
        LootTable table = LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(Items.STICK))).build();
        LootPool pool = table.pools.get(0);
        LootPoolEntryContainer[] added = {LootItem.lootTableItem(Items.DIAMOND).build(), LootItem.lootTableItem(Items.EMERALD).build()};
        // 1.18.2 TConstruct WorldEvents.injectInto, as translated
        int old = Round6Compat.poolEntries(pool).length;
        LootPoolEntryContainer[] grown = Arrays.copyOf(Round6Compat.poolEntries(pool), old + added.length);
        Round6Compat.setPoolEntries(pool, grown);
        System.arraycopy(added, 0, Round6Compat.poolEntries(pool), old, added.length);
        assertEquals(3, pool.entries.size());
        assertFalse(pool.entries.contains(null));
        assertSame(added[1], pool.entries.get(2));
        // 1.21.1 code may still add through the list
        pool.entries.add(LootItem.lootTableItem(Items.STONE).build());
        assertEquals(4, Round6Compat.poolEntries(pool).length);
    }
}
