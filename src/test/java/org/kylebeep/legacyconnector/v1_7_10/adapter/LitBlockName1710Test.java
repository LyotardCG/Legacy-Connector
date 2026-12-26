package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyLang;

/** The lit state of a 1.7.10 ore whose own name key has no text is called what the ore is; a text of its own wins. */
class LitBlockName1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static Language language(Map<String, String> keys) {
        return new Language() {
            @Override public String getOrDefault(String key, String fallback) { return keys.getOrDefault(key, fallback); }
            @Override public boolean has(String key) { return keys.containsKey(key); }
            @Override public boolean isDefaultRightToLeft() { return false; }
            @Override public FormattedCharSequence getVisualOrder(FormattedText text) { return FormattedCharSequence.EMPTY; }
        };
    }

    /** A lit ore: Silk Touch gives the unlit one. */
    private static final class LitOre extends Block {
        LitOre(String name) {
            super(Material.rock);
            setBlockName(name);
        }

        @Override
        public ItemStack createStackedBlock(int meta) {
            return new ItemStack(Blocks.redstone_ore);
        }
    }

    private static String oreKey() {
        ItemStack ore = new ItemStack(Blocks.redstone_ore);
        return ore.getItem().getUnlocalizedNameInefficiently(ore) + ".name";
    }

    @Test
    void theLitOreIsCalledWhatTheOreIs() {
        String key = LegacyBlockAdapter.create(new LitOre("litfixture.ore.glowing")).block().getDescriptionId();
        assertEquals("tile.litfixture.ore.glowing.name", key);
        assertEquals("The Ore", LegacyLang.lookup(language(Map.of(oreKey(), "The Ore")), key));
    }

    @Test
    void aTextUnderItsMetadataWins() {
        String key = LegacyBlockAdapter.create(new LitOre("litfixture.second")).block().getDescriptionId();
        assertEquals("Second", LegacyLang.lookup(language(Map.of(oreKey(), "The Ore", "tile.litfixture.second.0.name", "Second")), key));
        assertNull(LegacyLang.lookup(language(Map.of()), key));
    }
}
