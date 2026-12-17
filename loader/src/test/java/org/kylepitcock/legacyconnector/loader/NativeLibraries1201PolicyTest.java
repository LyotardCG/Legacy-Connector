package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** libraries.tsv columns and the dependency reading behind the "needs library X" report notes. */
class NativeLibraries1201PolicyTest {
    @Test
    void flagsAreCommaOrSpaceSeparatedAndCaseInsensitive() {
        assertEquals(Set.of("sidebyside", "nativeonly"), NativeLibraries1201.flags("sideBySide, nativeOnly"));
        assertEquals(Set.of(), NativeLibraries1201.flags(""));
    }

    @Test
    void tableCarriesTheFlags() {
        assertFalse(NativeLibraries1201.table().get("citadel").preferSideBySide(), "Citadel has mixins and entity data: a second copy would define them twice (#519)");
        NativeLibraries1201.Library pehkui = NativeLibraries1201.table().get("pehkui");
        assertNotNull(pehkui);
        assertTrue(pehkui.nativeOnly(), "the translated Pehkui cannot start (mixin plugin loads game classes early)");
        assertFalse(NativeLibraries1201.table().get("geckolib").nativeOnly());
    }

    @Test
    void everyRowHasNameAndUrl() {
        for (NativeLibraries1201.Library l : NativeLibraries1201.table().values()) {
            assertFalse(l.name().isBlank(), l.modId());
            assertTrue(l.url().startsWith("https://"), l.modId());
        }
    }

    @Test
    void dependenciesReadMandatoryAndTypeAndSkipThePlatform() {
        String toml = """
                modLoader="javafml"
                [[mods]]
                modId="ownmod"
                [[dependencies.ownmod]]
                modId="forge"
                mandatory=true
                versionRange="[47,)"
                [[dependencies.ownmod]]
                modId="GeckoLib"
                mandatory=true
                versionRange="[4.4,)"
                [[dependencies.ownmod]]
                modId="jei"
                mandatory=false
                [[dependencies.ownmod]]
                modId="curios"
                type="required"
                """;
        Map<String, Boolean> out = new LinkedHashMap<>();
        NativeLibraries1201.parseDependencies(toml, out);
        assertEquals(Map.of("geckolib", true, "jei", false, "curios", true), out);
    }
}
