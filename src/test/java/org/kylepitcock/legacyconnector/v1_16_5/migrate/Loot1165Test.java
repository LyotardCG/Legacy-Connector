package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EntryGroup;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.SequentialEntry;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.level.storage.loot.providers.number.BinomialDistributionGenerator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.16's loot API on 1.21.1 ({@link Loot1165}, the gson serializers of match tool and loot pools). */
class Loot1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void arrayConstructors() throws Exception {
        LootPoolEntryContainer stone = LootItem.lootTableItem(Items.STONE).build();
        EntryGroup group = Loot1165.entryGroup(new LootPoolEntryContainer[] {stone}, new LootItemCondition[0]);
        var children = net.minecraft.world.level.storage.loot.entries.CompositeEntryBase.class.getDeclaredField("children");
        children.setAccessible(true);
        assertEquals(List.of(stone), children.get(group));
        SequentialEntry sequence = Loot1165.sequentialEntry(new LootPoolEntryContainer[] {stone, stone}, new LootItemCondition[0]);
        assertEquals(2, ((List<?>) children.get(sequence)).size());
    }

    @Test
    void stackSplitter() {
        List<ItemStack> out = new ArrayList<>();
        Loot1165.createStackSplitter(out::add).accept(new ItemStack(Items.STONE, 130));
        assertEquals(List.of(64, 64, 2), out.stream().map(ItemStack::getCount).toList());
        out.clear();
        Loot1165.createStackSplitter(out::add).accept(new ItemStack(Items.STONE, 3));
        assertEquals(List.of(3), out.stream().map(ItemStack::getCount).toList());
    }

    @Test
    void binomialFields() {
        BinomialDistributionGenerator binomial = BinomialDistributionGenerator.binomial(3, 0.5F);
        assertEquals(3, Loot1165.binomialN(binomial));
        assertEquals(0.5F, Loot1165.binomialP(binomial));
    }

    @Test
    void serializersReadAndWriteTheJson() {
        JsonObject json = JsonParser.parseString("{\"predicate\":{\"items\":\"minecraft:shears\"}}").getAsJsonObject();
        LootItemCondition condition = new MatchToolSerializer1165().deserialize(json, null);
        assertTrue(condition instanceof MatchTool);
        JsonObject written = new JsonObject();
        new MatchToolSerializer1165().serialize(written, condition, null);
        assertTrue(written.has("predicate"), written.toString());

        LootPool pool = LootPool.lootPool().add(LootItem.lootTableItem(Items.STONE)).build();
        var poolJson = new LootPoolSerializer1165().serialize(pool, LootPool.class, null);
        LootPool read = new LootPoolSerializer1165().deserialize(poolJson, LootPool.class, null);
        assertEquals(1, read.entries.size());
    }
}
