package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

/**
 * Ore names with characters a tag path cannot hold (1.7.10 packs named entries {@code thermalexpansion:machineBronze}) still have one
 * stable tag: every such character becomes {@code _}, so scripts (KubeJS and the data path) and recipes name the same tag.
 */
class OreDictColonNamesTest {
    @Test
    void colonAndSpaceNamesHaveAValidStableTag() {
        assertEquals("legacyconnector:oredict/thermalexpansion_machine_bronze", OreDictBridge.tagFor("thermalexpansion:machineBronze").toString());
        assertEquals(OreDictBridge.tagFor("thermalexpansion:machineBronze"), OreDictBridge.tagFor("thermalexpansion:machineBronze"));
        assertEquals("legacyconnector:oredict/my_ore_name_", OreDictBridge.tagFor("my ore name!").toString());
        assertEquals("c:ingots/foo_bar", OreDictBridge.tagFor("ingotFoo:bar").toString());
        assertNotEquals(OreDictBridge.tagFor("thermalexpansion:machineBronze"), OreDictBridge.tagFor("thermalexpansion:machineGold"));
    }
}
