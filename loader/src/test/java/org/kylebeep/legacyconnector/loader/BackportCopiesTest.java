package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Which mods run with their copies of the game's content switched off ({@code mods.disableBackportCopies}). */
class BackportCopiesTest {
    private final List<String> notes = new ArrayList<>();

    private String apply(LegacyVersion mc, String version, String key) {
        Properties p = new Properties();
        if (key != null) p.setProperty(BackportCopies.KEY, key);
        BackportCopies.configure(p);
        notes.clear();
        return BackportCopies.apply(List.of(BackportModsTest.jar(mc, "EtFuturum", version)), (j, line) -> notes.add(line));
    }

    @AfterEach
    void defaults() {
        LoaderFlags.DISABLE_BACKPORT_COPIES.clear();
        BackportCopies.configure(new Properties());
    }

    @Test
    void theSystemPropertyWinsOverTheFile() {
        LoaderFlags.DISABLE_BACKPORT_COPIES.set("false");
        assertEquals("", apply(LegacyVersion.V1_7_10, "2.6.2", "true"));
        LoaderFlags.DISABLE_BACKPORT_COPIES.set("enableStones");
        assertEquals("etfuturum:enableStones", apply(LegacyVersion.V1_7_10, "2.6.2", "false"));
        LoaderFlags.DISABLE_BACKPORT_COPIES.clear();
        assertEquals("", apply(LegacyVersion.V1_7_10, "2.6.2", "false"));
    }

    @Test
    void aComparedVersionLosesItsCopiesAndTheReportSaysSo() {
        assertEquals("etfuturum", apply(LegacyVersion.V1_7_10, "2.6.2", null));
        assertTrue(notes.get(0).contains("for good") && notes.get(0).contains("mods.disableBackportCopies = false"), notes.toString());
        assertEquals("etfuturum", apply(LegacyVersion.V1_7_10, "2.6.2", "true"));
    }

    @Test
    void thePackKeepsAllOrSome() {
        assertEquals("", apply(LegacyVersion.V1_7_10, "2.6.2", "false"));
        assertTrue(notes.isEmpty());
        assertEquals("etfuturum:enableConcrete,enableStones", apply(LegacyVersion.V1_7_10, "2.6.2", "enableStones, enableConcrete"));
        assertTrue(notes.get(0).contains("kept on: enableConcrete, enableStones"), notes.toString());
    }

    @Test
    void anotherVersionKeepsThemWithALine() {
        for (String version : new String[] {"2.6.1", "2.7.12-GTNH"}) {
            assertEquals("", apply(LegacyVersion.V1_7_10, version, null));
            assertTrue(notes.get(0).contains(version) && notes.get(0).contains("not been compared"), notes.toString());
        }
        assertEquals("", apply(LegacyVersion.V1_12_2, "2.6.2", null));
        assertTrue(notes.isEmpty(), "another Minecraft version's mod of that id");
    }

    @Test
    void noModIsOnBothLists() {
        for (String id : BackportCopies.table().keySet()) assertFalse(BackportMods.table().containsKey(id), id);
    }
}
