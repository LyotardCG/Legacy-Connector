package org.kylepitcock.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class VanillaBiomesTest {
    @Test
    void renamedRemovedAndOtherIds() {
        assertEquals("minecraft:windswept_hills", VanillaBiomes.current("minecraft:mountains"));
        assertEquals("minecraft:windswept_hills", VanillaBiomes.current("mountains"), "a bare vanilla name");
        assertNull(VanillaBiomes.current("minecraft:deep_warm_ocean"));
        assertEquals("minecraft:deep_lukewarm_ocean", VanillaBiomes.current("minecraft:deep_lukewarm_ocean"));
        assertEquals("m:mountains", VanillaBiomes.current("m:mountains"), "a mod's biome of the same name is not vanilla's");
        assertNull(VanillaBiomes.current(null));
        assertNull(VanillaBiomes.current("minecraft:no_such_biome"), "a vanilla name 1.21.1 lacks, in no table");
        assertEquals("minecraft:cherry_grove", VanillaBiomes.current("minecraft:cherry_grove"));
    }
}
