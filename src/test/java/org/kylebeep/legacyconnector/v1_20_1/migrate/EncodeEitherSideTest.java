package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** In single player a stack may hold the enchantments of either side; both are written the same. */
class EncodeEitherSideTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static DataComponentPatch enchanted(HolderLookup.Provider side) {
        var list = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        list.set(side.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.DEPTH_STRIDER), 2);
        return DataComponentPatch.builder().set(DataComponents.ENCHANTMENTS, list.toImmutable()).build();
    }

    @Test
    void theOtherSidesEnchantmentsAreWrittenToo() {
        HolderLookup.Provider server = VanillaRegistries.createLookup(), client = VanillaRegistries.createLookup();
        var codec = DataComponentPatch.CODEC;
        assertTrue(MigrateContext.encode(codec, enchanted(client), List.of(server)).result().isEmpty(), "one side does not know the other's holders");
        var own = MigrateContext.encode(codec, enchanted(server), List.of(server, client)).getOrThrow();
        assertEquals(own, MigrateContext.encode(codec, enchanted(client), List.of(server, client)).getOrThrow());
        assertTrue(own.toString().contains("minecraft:depth_strider"), own.toString());
    }
}
