package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OreHostTest {
    @Test
    void blockTagsAreWhatEverySubtypeHas() {
        assertEquals(Set.of(), OreHost.common(List.of(Set.of("c:ores/copper"), Set.of("c:ores/tin"))));
        assertEquals(Set.of("c:ores/aluminum"), OreHost.common(List.of(Set.of("c:ores/aluminum", "c:ores/bauxite"), Set.of("c:ores/aluminum"))));
        assertEquals(Set.of("c:ores/copper"), OreHost.common(List.of(Set.of("c:ores/copper"))));
        assertEquals(Set.of(), OreHost.common(List.of()));
    }

    @Test
    void stoneOres() {
        assertNull(OreHost.of(List.of("oreCopper", "Copper Ore"), "pickaxe"));
        assertNull(OreHost.of(List.of("oreClathrateRedstone", "Destabilized Redstone Ore"), "pickaxe"));
        assertNull(OreHost.of(List.of("oreEnderium", "Enderium Ore"), null));
    }

    @Test
    void otherGrounds() {
        assertEquals("sand", OreHost.of(List.of("oreClathrateOilSand", "Oil Sand"), "shovel"));
        assertEquals("gravel", OreHost.of(List.of("oreClathrateOilShale", "Oil Shale"), "shovel"));
        assertEquals("netherrack", OreHost.of(List.of("oreClathrateGlowstone", "Energized Netherrack"), "pickaxe"));
        assertEquals("end_stone", OreHost.of(List.of("oreClathrateEnder", "Resonant End Stone"), "pickaxe"));
        assertEquals("", OreHost.of(List.of("oreSomething", "Something"), "shovel"));
    }

    @Test
    void hostFromRegistryPathsAndDensityWords() {
        assertEquals("netherrack", OreHost.of(List.of("nether_copper_ore", "dense_nether_iron_ore"), null));
        assertEquals("end_stone", OreHost.of(List.of("end_gold_ore"), null));
        assertEquals("end_stone", OreHost.of(List.of("oreEndTin"), null));
        assertEquals("sand", OreHost.of(List.of("sand_iron_ore"), null));
        assertEquals("gravel", OreHost.of(List.of("oreGravelGold", "Gold Gravel Ore"), null));
        assertEquals("dirt", OreHost.of(List.of("dirt_copper_ore"), null));
        assertEquals("obsidian", OreHost.of(List.of("oreObsidianDiamond"), null));
        assertEquals("sandstone", OreHost.of(List.of("sandstone_lapis_ore"), null));
        // dense, poor and sample are not hosts: a dense stone ore stays a stone ore
        assertNull(OreHost.of(List.of("dense_copper_ore", "oreDenseCopper", "poor_iron_ore", "sample_tin_ore"), "pickaxe"));
        // "ender" is not "end", "stone" alone is the default host
        assertNull(OreHost.of(List.of("ender_ore", "stone_copper_ore", "oreEnderium"), null));
    }
}
