package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** isModLoaded's display-name fallback (a 1.7.10 Redstone Armory build asked for "Thermal Expansion", whose mod id is "ThermalExpansion"). */
class ModDisplayNamesTest {
    private static Map<String, String> mods(String... idNamePairs) {
        Map<String, String> out = new LinkedHashMap<>();
        for (int i = 0; i < idNamePairs.length; i += 2) out.put(idNamePairs[i], idNamePairs[i + 1]);
        return out;
    }

    @Test
    void aDisplayNameOfOneModStandsForItsId() {
        var index = ModDisplayNames.index(mods("ThermalExpansion", "Thermal Expansion", "ThermalFoundation", "Thermal Foundation", "RArm", "Redstone Armory"));
        assertEquals("ThermalExpansion", ModDisplayNames.resolve("Thermal Expansion", Set.of(), index));
        assertEquals("ThermalFoundation", ModDisplayNames.resolve("Thermal Foundation", Set.of(), index));
    }

    @Test
    void theNameMustMatchExactly() {
        var index = ModDisplayNames.index(mods("ThermalExpansion", "Thermal Expansion"));
        assertNull(ModDisplayNames.resolve("thermal expansion", Set.of(), index));
        assertNull(ModDisplayNames.resolve("Thermal Expansion ", Set.of(), index));
        assertNull(ModDisplayNames.resolve("Thermal", Set.of(), index));
    }

    @Test
    void aNameSeveralModsShareMatchesNone() {
        var index = ModDisplayNames.index(mods("CoreA", "Shared Core", "CoreB", "Shared Core", "Other", "Other Mod"));
        assertNull(ModDisplayNames.resolve("Shared Core", Set.of(), index));
        assertEquals("Other", ModDisplayNames.resolve("Other Mod", Set.of(), index));
    }

    @Test
    void anExactModIdWinsOverAnotherModsDisplayName() {
        // mod "Alpha" exists, and another mod's display name is "Alpha": the id is the answer, as in FML
        var index = ModDisplayNames.index(mods("Alpha", "Alpha Mod", "BetaMod", "Alpha"));
        assertEquals("Alpha", ModDisplayNames.resolve("Alpha", Set.of("alpha", "betamod"), index));
        // ids match ignoring case, as isModLoaded's id lookup does
        assertEquals("ALPHA", ModDisplayNames.resolve("ALPHA", Set.of("alpha", "betamod"), index));
    }

    @Test
    void unknownOrEmptyNamesMatchNothing() {
        var index = ModDisplayNames.index(mods("A", "Mod A", "B", ""));
        assertNull(ModDisplayNames.resolve("Mod C", Set.of(), index));
        assertNull(ModDisplayNames.resolve("", Set.of(), index));
        assertNull(ModDisplayNames.resolve(null, Set.of(), index));
    }
}
