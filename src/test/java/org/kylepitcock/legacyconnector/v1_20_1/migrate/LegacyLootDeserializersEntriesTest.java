package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.google.gson.Gson;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import net.minecraft.world.level.storage.loot.providers.nbt.NbtProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@code Deserializers.createFunctionSerializer()} read single loot entries and NBT providers in 1.18.2 to 1.20.1 (Mantle's add_entry modifier). */
class LegacyLootDeserializersEntriesTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void theFunctionSerializerReadsAnEntryAndAnNbtProvider() {
        Gson gson = LegacyLootDeserializers.createFunctionSerializer().create();
        assertInstanceOf(EmptyLootItem.class, gson.fromJson("{\"type\":\"minecraft:empty\",\"weight\":1}", LootPoolEntryContainer.class));
        assertInstanceOf(ContextNbtProvider.class, gson.fromJson("{\"type\":\"minecraft:context\",\"target\":\"this\"}", NbtProvider.class));
    }

    @Test
    void aRangeIsReadAsARangeAsIn116() {
        Gson gson = LegacyLootDeserializers.createFunctionSerializer().create();
        var u = net.minecraft.world.level.storage.loot.providers.number.UniformGenerator.class;
        var fixed = gson.fromJson("2", u);
        assertEquals(2F, ((net.minecraft.world.level.storage.loot.providers.number.ConstantValue) fixed.min()).value());
        assertEquals(2F, ((net.minecraft.world.level.storage.loot.providers.number.ConstantValue) fixed.max()).value());
        var range = gson.fromJson("{\"min\":1,\"max\":3}", u);
        assertEquals(3F, ((net.minecraft.world.level.storage.loot.providers.number.ConstantValue) range.max()).value());
        assertInstanceOf(u, gson.fromJson("{\"type\":\"minecraft:uniform\",\"min\":1,\"max\":{\"type\":\"minecraft:constant\",\"value\":4}}", u));
        // a number provider in general keeps the game's reading
        assertInstanceOf(net.minecraft.world.level.storage.loot.providers.number.ConstantValue.class,
                gson.fromJson("2", net.minecraft.world.level.storage.loot.providers.number.NumberProvider.class));
    }
}
