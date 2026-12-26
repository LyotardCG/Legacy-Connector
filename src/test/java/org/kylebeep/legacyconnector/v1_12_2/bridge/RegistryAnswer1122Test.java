package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A name the item registry only answers to: found by name, but no entry of the registry. */
class RegistryAnswer1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void foundByNameAndNotListed() {
        var name = new ResourceLocation("answertest", "cast");
        assertNull(Registries1122.ITEMS.getValue(name)); // Item.REGISTRY itself answers air for an unknown name
        int listed = Registries1122.ITEMS.getKeys().size();
        var item = new Item();
        Registries1122.ITEMS.answer(name, item);
        assertSame(item, Item.REGISTRY.getObject(name));
        assertSame(item, Item.getByNameOrId("answertest:cast"));
        assertEquals(listed, Registries1122.ITEMS.getKeys().size());
        assertFalse(Registries1122.ITEMS.containsValue(item));
    }
}
