package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.potion.Potion;
import legacyconnector.v1_12_2.net.minecraft.potion.PotionType;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraftforge.registries.GameData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What the vanilla registries answer for a name nobody registered: Forge 1.12.2 gives only blocks (air) and potion types (empty) a default. */
class RegistryDefaults1122Test {
    private static final ResourceLocation UNKNOWN = new ResourceLocation("defaultstest", "nothing");

    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
        Registries1122R.registerVanillaPotionTypes(); // as the platform does before the mods' registry events
    }

    @Test
    void anUnknownItemIsNull() {
        assertNull(Item.REGISTRY.getObject(UNKNOWN));
        assertNull(GameData.getWrapper(Item.class).getObject(UNKNOWN));
        assertNull(Item.getByNameOrId("defaultstest:nothing"));
    }

    @Test
    void anItemIsFoundByNameAndByNumber() {
        var stick = Item.getByNameOrId("minecraft:stick");
        assertNotNull(stick);
        assertSame(stick, Item.getByNameOrId(String.valueOf(Item.getIdFromItem(stick))));
        assertNotNull(Item.getByNameOrId("minecraft:air"));
    }

    @Test
    void anUnknownBlockIsAir() {
        var air = Block.REGISTRY.getObject(new ResourceLocation("air"));
        assertNotNull(air);
        assertSame(air, Block.REGISTRY.getObject(UNKNOWN));
        assertNull(Block.getBlockFromName("defaultstest:nothing"));
    }

    @Test
    void anUnknownPotionTypeIsTheEmptyOne() {
        var empty = PotionType.REGISTRY.getObject(new ResourceLocation("empty"));
        assertNotNull(empty);
        assertSame(empty, PotionType.REGISTRY.getObject(UNKNOWN));
    }

    @Test
    void theOthersHaveNoDefault() {
        assertNull(Potion.REGISTRY.getObject(UNKNOWN));
        assertNull(Enchantment.REGISTRY.getObject(UNKNOWN));
        assertNull(SoundEvent.REGISTRY.getObject(UNKNOWN));
        assertNull(Biome.REGISTRY.getObject(UNKNOWN));
    }
}
