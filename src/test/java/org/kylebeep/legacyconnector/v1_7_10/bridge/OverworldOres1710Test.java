package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.worldgen.LegacyBiomeFeature;
import testmod1710.OreDecorator1710;

/** A mod's overworld biome has the modern ores: its decorator's own ore pass makes only what the mod changed. */
class OverworldOres1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.entities();
    }

    @Test
    void onlyTheModsOwnVeinsComeOnTop() {
        var decorator = new OreDecorator1710();
        LegacyBiomeFeature.decorating(() -> {
            decorator.ores();
            return null;
        });
        assertEquals(0, Collections.frequency(decorator.veins, "coal"));
        assertEquals(20, Collections.frequency(decorator.veins, "emerald for iron"));
        assertEquals(2, Collections.frequency(decorator.veins, "gold in sand"));
    }

    @Test
    void aCopiedPassAddsOnlyWhatIsMoreThanTheGames() {
        var decorator = new OreDecorator1710();
        LegacyBiomeFeature.decorating(() -> {
            decorator.copiedPass(20);
            return null;
        });
        assertEquals(0, decorator.veins.size());
        decorator.chunk_X = 16; // the next chunk
        LegacyBiomeFeature.decorating(() -> {
            decorator.copiedPass(25);
            return null;
        });
        assertEquals(5, decorator.veins.size());
        decorator.veins.clear();
        decorator.copiedPass(20);
        assertEquals(20, Collections.frequency(decorator.veins, "coal"));
    }

    @Test
    void whatAModAddsAfterTheGamesPassIsMade() {
        var decorator = new OreDecorator1710();
        LegacyBiomeFeature.decorating(() -> {
            decorator.oresAndMore(5);
            return null;
        });
        assertEquals(5, Collections.frequency(decorator.veins, "coal"));
    }

    @Test
    void aModsOwnDimensionGetsThemAll() {
        var decorator = new OreDecorator1710();
        decorator.ores();
        assertEquals(20, Collections.frequency(decorator.veins, "coal"));
        assertEquals(20, Collections.frequency(decorator.veins, "emerald for iron"));
        assertEquals(2, Collections.frequency(decorator.veins, "gold in sand"));
    }
}
