package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Legacy commands that read a dimension number take the dimension's level key too (docs/wiki/Name-Mappings.md). */
class CommandDimensionArgsTest {
    @Test
    void dimensionKeysBecomeLegacyIds() {
        String[] typed = {"tp", "Steve", "minecraft:the_nether", "legacyconnector:dim/100", "legacyconnector:dim_-7", "Minecraft:The_End"};
        assertArrayEquals(new String[] {"tp", "Steve", "-1", "100", "-7", "1"}, CommandBridge1710.dimensionIds(typed));
        assertEquals("minecraft:the_nether", typed[2], "the typed arguments stay as they were");
    }

    @Test
    void otherArgumentsStay() {
        String[] typed = {"give", "minecraft:stone", "12", ":x", "x:"};
        assertSame(typed, CommandBridge1710.dimensionIds(typed));
    }
}
