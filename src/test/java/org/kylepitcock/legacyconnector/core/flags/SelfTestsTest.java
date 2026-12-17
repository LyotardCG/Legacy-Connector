package org.kylepitcock.legacyconnector.core.flags;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SelfTestsTest {
    @Test
    void listNamesParts() {
        assertTrue(SelfTests.selected("blocks,entities", "blocks"));
        assertTrue(SelfTests.selected(" Blocks , ENTITIES ", "entities"));
        assertFalse(SelfTests.selected("blocks,entities", "villages"));
        assertTrue(SelfTests.selected("all", "dimensions"));
        assertFalse(SelfTests.selected("nonsense", "blocks"));
    }

    @Test
    void everyPartIsKnown() {
        for (String part : new String[] {"blocks", "entities", "dimensions", "worldgen", "villages", "terrain", "placement"}) {
            assertTrue(SelfTests.PARTS.contains(part), part);
        }
    }
}
