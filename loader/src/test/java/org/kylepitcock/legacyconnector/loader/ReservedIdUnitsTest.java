package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * An in-place mod (1.20.1 pipeline) whose own id is reserved (computercraft: native mods such as Create probe it with ModList.isLoaded and then call
 * into native CC: Tweaked classes) loads under {@code <id>_legacy}: native code does not see it, legacy code (its own and its addons', rewritten
 * through the unit) does. Its packages and namespace stay. Units exist for every in-place version, whether or not side-by-side libraries are enabled.
 */
class ReservedIdUnitsTest {
    private static LegacyJar jar(String file, LegacyVersion version, LegacyVersion source, String id) {
        LegacyJar j = new LegacyJar(Path.of(file));
        j.version = version;
        j.sourceVersion = source;
        LegacyModDecl m = new LegacyModDecl();
        m.legacyId = id;
        j.mods.add(m);
        return j;
    }

    @Test
    void aReservedInPlaceModLoadsUnderItsLegacyIdWithoutRelocation() {
        LegacyJar cc = jar("cc-tweaked-1.16.5.jar", LegacyVersion.V1_20_1, LegacyVersion.V1_16_5, "computercraft");
        LegacyJar curios = jar("curios.jar", LegacyVersion.V1_20_1, LegacyVersion.V1_16_5, "curios");
        SideBySidePlanner.Result r = SideBySidePlanner.plan(List.of(cc, curios), Set.of(), new Properties(), List.of());
        for (LegacyVersion v : List.of(LegacyVersion.V1_16_5, LegacyVersion.V1_18_2, LegacyVersion.V1_19_2, LegacyVersion.V1_20_1)) {
            SideBySide.Unit u = r.plan().unit(v, "computercraft");
            assertNotNull(u, "unit for " + v);
            assertEquals("computercraft_legacy", u.newId());
            assertTrue(SideBySide.reserved(u));
        }
        assertNull(r.plan().unit(LegacyVersion.V1_20_1, "curios"));
        assertNull(r.plan().mapClass(LegacyVersion.V1_16_5, "dan200/computercraft/ComputerCraft"), "no package is relocated");
        LegacyModDecl m = cc.mods.get(0);
        assertEquals("computercraft_legacy", m.inPlaceId());
        assertEquals("computercraft", m.ownId());
        assertEquals("curios", curios.mods.get(0).inPlaceId());
    }

    @Test
    void theRenameDoesNotDependOnTheSideBySideSwitch() {
        LegacyJar cc = jar("cc.jar", LegacyVersion.V1_20_1, null, "computercraft");
        Properties off = new Properties();
        off.setProperty("experimental.sideBySideLibraries", "false");
        SideBySidePlanner.Result r = SideBySidePlanner.plan(List.of(cc), Set.of(), off, List.of());
        assertNotNull(r.plan().unit(LegacyVersion.V1_20_1, "computercraft"));
        assertEquals("computercraft_legacy", cc.mods.get(0).inPlaceId());
    }

    @Test
    void shimHostedJarsKeepTheirOwnRename() {
        LegacyJar cc = jar("cc-1.12.2.jar", LegacyVersion.V1_12_2, null, "computercraft");
        SideBySidePlanner.Result r = SideBySidePlanner.plan(List.of(cc), Set.of(), new Properties(), List.of());
        assertNull(r.plan().unit(LegacyVersion.V1_12_2, "computercraft"));
        assertNull(cc.mods.get(0).fmlIdOverride);
        assertEquals("computercraft_legacy", cc.mods.get(0).fmlId(), "toModernId renames it");
    }

    @Test
    void theModsTomlOfTheModAndOfItsAddonsNameTheNewId() {
        SideBySidePlanner.Result r = SideBySidePlanner.plan(List.of(jar("cc.jar", LegacyVersion.V1_20_1, LegacyVersion.V1_16_5, "computercraft")),
                Set.of(), new Properties(), List.of());
        String own = "[[mods]]\nmodId=\"computercraft\"\n[[dependencies.computercraft]]\nmodId=\"forge\"\n";
        String out = r.plan().rewriteToml(LegacyVersion.V1_16_5, own, Set.of("computercraft"));
        assertTrue(out.contains("modId=\"computercraft_legacy\"") && out.contains("[[dependencies.computercraft_legacy]]"), out);
        String addon = "[[mods]]\nmodId=\"ccaddon\"\n[[dependencies.ccaddon]]\nmodId=\"computercraft\"\nmandatory=true\n";
        String out2 = r.plan().rewriteToml(LegacyVersion.V1_16_5, addon, Set.of("ccaddon"));
        assertTrue(out2.contains("modId=\"computercraft_legacy\"") && out2.contains("modId=\"ccaddon\""), out2);
    }

    @Test
    void oneRuleForEveryReservedIdAndNoOtherId() {
        java.util.List<LegacyJar> jars = new java.util.ArrayList<>();
        for (String id : LegacyModDecl.RESERVED) jars.add(jar(id + ".jar", LegacyVersion.V1_20_1, LegacyVersion.V1_16_5, id));
        LegacyJar plain = jar("plain.jar", LegacyVersion.V1_20_1, LegacyVersion.V1_16_5, "plainmod");
        jars.add(plain);
        SideBySidePlanner.Result r = SideBySidePlanner.plan(jars, Set.of(), new Properties(), List.of());
        for (String id : LegacyModDecl.RESERVED) {
            SideBySide.Unit u = r.plan().unit(LegacyVersion.V1_16_5, id);
            assertNotNull(u, id);
            assertEquals(LegacyModDecl.reservedId(id), u.newId());
        }
        assertNull(r.plan().unit(LegacyVersion.V1_16_5, "plainmod"));
        assertNull(plain.mods.get(0).fmlIdOverride);
    }

    @Test
    void withTheNativeBuildInstalledTheNativeBuildAnswersNativeCallers() {
        for (String id : LegacyModDecl.RESERVED) {
            LegacyJar hosted = jar(id + "-1.16.5.jar", LegacyVersion.V1_20_1, LegacyVersion.V1_16_5, id);
            // the native NeoForge build of the same mod is in the mods folder
            SideBySidePlanner.Result r = SideBySidePlanner.plan(List.of(hosted), Set.of(id), new Properties(), List.of());
            // no reserved rename: a native caller's isLoaded(id) finds the native container
            for (LegacyVersion v : List.of(LegacyVersion.V1_16_5, LegacyVersion.V1_20_1)) {
                SideBySide.Unit u = r.plan().unit(v, id);
                assertTrue(u == null || !SideBySide.reserved(u), id + " " + v + ": " + u);
            }
            assertTrue(hosted.mods.get(0).fmlIdOverride == null || !hosted.mods.get(0).fmlIdOverride.equals(LegacyModDecl.reservedId(id)));
            if (!NativeLibraries1201.table().containsKey(id)) {
                // a mod (not a library): the pack has it twice, the hosted copy is left out, legacy callers get the native build too
                assertTrue(NativeLibraries1201.replacedByNative(hosted), id + ": the hosted copy is left out");
                assertTrue(r.notes().get(hosted).contains("left out"), r.notes().get(hosted));
            }
        }
    }
}
