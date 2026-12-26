package org.kylebeep.legacyconnector.v1_17_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_17_1.world.structure.StructureFeature1171;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyMapDecorationType;

/** The destination and the marker of an explorer map as {@code ExplorationMapFunction.Serializer} of 1.14.4 to 1.17.1 read them. */
class ExplorationMap1171Test {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    private static ExplorationMap1171 read(String json) {
        return ExplorationMap1171.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void aNamedStructureIsFoundWhateverItsCase() {
        assertSame(StructureFeature1171.PILLAGER_OUTPOST, read("{\"destination\":\"pillager_outpost\"}").structure());
        assertSame(StructureFeature1171.WOODLAND_MANSION, read("{\"destination\":\"Mansion\"}").structure());
        assertSame(StructureFeature1171.OCEAN_MONUMENT, read("{\"destination\":\"Monument\",\"feature_names\":true}").structure());
    }

    @Test
    void anUnknownOrMissingNameMeansBuriedTreasure() {
        assertSame(StructureFeature1171.BURIED_TREASURE, read("{}").structure());
        assertSame(StructureFeature1171.BURIED_TREASURE, read("{\"destination\":\"minecraft:on_treasure_maps\"}").structure());
        assertEquals("buried_treasure", read("{}").structure().getFeatureName());
    }

    @Test
    void theMarkerIsTheOldOne() {
        assertSame(LegacyMapDecorationType.RED_X, read("{\"decoration\":\"red_x\"}").marker());
        assertSame(LegacyMapDecorationType.BANNER_BLACK, read("{\"decoration\":\"banner_black\"}").marker());
        assertSame(LegacyMapDecorationType.MANSION, read("{}").marker());
        assertSame(LegacyMapDecorationType.MANSION, read("{\"decoration\":\"no_such\"}").marker());
    }
}
