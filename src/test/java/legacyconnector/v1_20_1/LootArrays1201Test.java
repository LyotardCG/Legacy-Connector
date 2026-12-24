package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry;
import net.minecraft.world.level.storage.loot.entries.CompositeEntryBase;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.CompositeLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Mods walk a loot table by reflection and read its lists as the arrays they were in Forge 1.16.5 to 1.20.1: a pool's entries, an entry's conditions,
 * a composite entry's children and a composite condition's terms (lists in 1.21.1). Code that is no translated jar's (this test) is read as 1.20.1.
 */
class LootArrays1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Object read(Class<?> owner, String name, Object target) throws Exception {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        return Early1201.fieldGet(f, target);
    }

    @Test
    void nestedListsReadAsArrays() throws Exception {
        LootItemCondition chance = LootItemRandomChanceCondition.randomChance(0.5F).build();
        LootItemCondition anyOf = AnyOfCondition.anyOf(LootItemRandomChanceCondition.randomChance(0.5F)).build();
        LootPoolEntryContainer item = LootItem.lootTableItem(Items.DIAMOND).when(() -> chance).build();
        LootPoolEntryContainer alternatives = AlternativesEntry.alternatives(LootItem.lootTableItem(Items.DIAMOND)).build();
        LootPool pool = LootPool.lootPool().add(LootItem.lootTableItem(Items.DIAMOND)).build();

        assertEquals(1, assertInstanceOf(LootPoolEntryContainer[].class, read(LootPool.class, "entries", pool)).length);
        assertEquals(1, assertInstanceOf(LootItemCondition[].class, read(LootPoolEntryContainer.class, "conditions", item)).length);
        assertEquals(1, assertInstanceOf(LootPoolEntryContainer[].class, read(CompositeEntryBase.class, "children", alternatives)).length);
        assertEquals(1, assertInstanceOf(LootItemCondition[].class, read(CompositeLootItemCondition.class, "terms", anyOf)).length);
    }
}
