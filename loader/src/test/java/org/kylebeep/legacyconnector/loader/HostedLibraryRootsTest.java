package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A ModLoader build of a bridged library (Forestry and NotEnoughItems for Minecraft 1.2.5) keeps its API for the jars of its version only. */
class HostedLibraryRootsTest {
    @TempDir
    Path dir;

    @AfterEach
    void reset() {
        LegacyVersion.setBridgedRoots(List.of());
    }

    private LegacyJar jar(String file, LegacyVersion source, String id, String... classes) throws IOException {
        Path path = dir.resolve(file);
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(path))) {
            for (String c : classes) {
                out.putNextEntry(new ZipEntry(c + ".class"));
                out.closeEntry();
            }
        }
        LegacyJar jar = new LegacyJar(path);
        jar.version = LegacyVersion.V1_4_7;
        jar.sourceVersion = source;
        LegacyModDecl mod = new LegacyModDecl();
        mod.legacyId = id;
        mod.mainClass = id;
        jar.mods.add(mod);
        return jar;
    }

    private static Map<LegacyVersion, List<String>> hosted(LegacyJar... jars) {
        return LibraryBridges.hostedRoots(List.of(jars), LibraryBridges.KNOWN);
    }

    @Test
    void theApiStaysWithTheHostedBuildForItsOwnVersion() throws IOException {
        LegacyJar forestry = jar("forestry.jar", LegacyVersion.V1_2_5, "mod_Forestry", "forestry/mod_Forestry", "forestry/api/apiculture/IBeeGenome");
        LegacyJar nei = jar("nei.zip", LegacyVersion.V1_2_5, "mod_NotEnoughItems", "mod_NotEnoughItems", "codechicken/nei/API");
        LegacyVersion.setBridgedRoots(LibraryBridges.KNOWN.stream().map(LibraryBridges.Bridge::apiRoot).toList());
        LegacyVersion.setHostedRoots(hosted(forestry, nei));

        for (String name : List.of("forestry/api/apiculture/IBeeGenome", "forestry/core/gui/GuiForestry", "forestry/core/gui/GuiForestry$SlotManager", "codechicken/nei/API")) {
            assertFalse(LegacyVersion.V1_4_7.relocatesRoot(name, LegacyVersion.V1_2_5), name);
            assertTrue(LegacyVersion.V1_4_7.relocatesRoot(name, null), name + " in a 1.4.7 jar");
            assertTrue(LegacyVersion.V1_4_7.relocatesRoot(name, LegacyVersion.V1_1), name + " in a jar of another ModLoader version");
        }
        // Minecraft, Forge and the bridges of other libraries are not concerned
        assertTrue(LegacyVersion.V1_4_7.relocatesRoot("net/minecraft/src/Block", LegacyVersion.V1_2_5));
        assertTrue(LegacyVersion.V1_4_7.relocatesRoot("codechicken/lib/vec/Vector3", LegacyVersion.V1_2_5));
        assertTrue(forestry.notes.stream().anyMatch(n -> n.contains("mod_Forestry")), forestry.notes.toString());

        LegacyVersion.setBridgedRoots(List.of("forestry/api/"));
        assertTrue(LegacyVersion.V1_4_7.relocatesRoot("forestry/api/apiculture/IBeeGenome", LegacyVersion.V1_2_5), "a new bridge list starts without hosted builds");
    }

    @Test
    void onlyAModLoaderBuildWithTheApiCounts() throws IOException {
        assertEquals(Map.of(), hosted(
                jar("addon.jar", LegacyVersion.V1_2_5, "mod_BeeAddon", "forestry/api/apiculture/IBeeGenome"), // shades the API
                jar("empty.jar", LegacyVersion.V1_2_5, "mod_Forestry", "other/Thing"), // shares the name only
                jar("later.jar", null, "mod_Forestry", "forestry/api/apiculture/IBeeGenome"))); // not a ModLoader build of Minecraft 1.0 to 1.3.2
    }

    @Test
    void aClashWithTheModernModMovesTheLibraryWhole() {
        Set<String> library = Set.of("forestry", "forestry/api/core", "forestry/core/config", "ic2/api");
        List<String> roots = List.of("forestry/api/", "forestry/core/gui/GuiForestry");
        assertEquals(Set.of("forestry", "forestry/api/core", "forestry/core/config"), LibraryBridges.movedWhole(library, roots, Set.of("forestry/api/core")));
        assertEquals(Set.of(), LibraryBridges.movedWhole(library, roots, Set.of("mezz/jei/api")));
    }

    @Test
    void theLocatorMovesAHostedBuildWholeBesideTheModernMod() throws IOException {
        Files.createDirectory(dir.resolve("legacy"));
        Path mods = Files.createDirectory(dir.resolve("mods"));
        LegacyJar forestry = jar("legacy/forestry.jar", LegacyVersion.V1_2_5, "mod_Forestry", "forestry/mod_Forestry", "forestry/api/core/ItemInterface",
                "forestry/core/config/ForestryItem", "ic2/api/Items");
        LegacyJar later = jar("legacy/later.jar", null, "Later", "later/Mod");
        jar("mods/modern.jar", null, "forestry", "forestry/api/core/IError");
        LegacyVersion.setBridgedRoots(List.of("forestry/api/"));
        List<LegacyJar> jars = List.of(forestry, later);
        LegacyVersion.setHostedRoots(LibraryBridges.hostedRoots(jars, LibraryBridges.KNOWN));
        var packages = LegacyModLocator.crossVersionPackages(jars, jars, List.of(mods));
        for (String name : List.of("forestry/mod_Forestry", "forestry/api/core/ItemInterface", "forestry/core/config/ForestryItem"))
            assertEquals("legacyconnector_relocated/v1_4_7/" + name, packages.map(LegacyVersion.V1_4_7, name));
        assertEquals(null, packages.map(LegacyVersion.V1_4_7, "ic2/api/Items"));
        assertEquals(null, packages.map(LegacyVersion.V1_4_7, "later/Mod"));
    }
}
