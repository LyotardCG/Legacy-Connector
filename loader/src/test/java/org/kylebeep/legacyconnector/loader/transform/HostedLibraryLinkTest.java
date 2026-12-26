package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyModDecl;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.synth.SynthDemand;

/** What the transformer does with the API classes of a hosted ModLoader build of a bridged library, and where its add-ons link. */
class HostedLibraryLinkTest {
    private static final String GENOME = "forestry/api/apiculture/IBeeGenome"; // the shim has a later one
    private static final String FLOWERS = "forestry/api/apiculture/IFlowerProvider"; // here the shim has none
    private static final String SHIM_GENOME = "legacyconnector/v1_7_10/" + GENOME;

    private final ShimIndex shim = new ShimIndex(Map.of(SHIM_GENOME, new ClassInfo(SHIM_GENOME, "java/lang/Object", List.of(), 1)));

    @BeforeEach
    void roots() {
        LegacyVersion.setBridgedRoots(List.of("forestry/api/"));
        LegacyVersion.setHostedRoots(Map.of(LegacyVersion.V1_2_5, List.of("forestry/api/")));
    }

    @AfterEach
    void reset() {
        LegacyVersion.setBridgedRoots(List.of());
    }

    private LegacyRemapper remapper(LegacyVersion source) {
        LegacyRemapper remapper = new LegacyRemapper(LegacyVersion.V1_4_7, McpMappings.forVersion(LegacyVersion.V1_4_7), shim, new SynthDemand());
        remapper.source(source);
        return remapper;
    }

    private int relocate(LegacyVersion source, Map<String, byte[]> classes, LegacyRemapper remapper) {
        LegacyJar jar = new LegacyJar(Path.of("forestry.jar"));
        jar.version = LegacyVersion.V1_4_7;
        jar.sourceVersion = source;
        LegacyModDecl mod = new LegacyModDecl();
        mod.legacyId = "mod_Forestry";
        mod.mainClass = "forestry/mod_Forestry";
        jar.mods.add(mod);
        return new LegacyJarTransformer(shim, getClass().getClassLoader()).relocateBundled(jar, classes, remapper);
    }

    private static Map<String, byte[]> classes() {
        Map<String, byte[]> classes = new LinkedHashMap<>();
        for (String name : List.of("forestry/mod_Forestry", GENOME, FLOWERS)) classes.put(name, new byte[0]);
        return classes;
    }

    @Test
    void theHostedBuildKeepsItsClasses() {
        Map<String, byte[]> classes = classes();
        LegacyRemapper remapper = remapper(LegacyVersion.V1_2_5);
        assertEquals(0, relocate(LegacyVersion.V1_2_5, classes, remapper));
        assertEquals(classes().keySet(), classes.keySet());
        assertEquals(GENOME, remapper.map(GENOME));
        assertEquals(FLOWERS, remapper.map(FLOWERS));
    }

    @Test
    void itsAddOnsLinkToItAndLaterModsToTheBridge() {
        assertEquals(GENOME, remapper(LegacyVersion.V1_2_5).map(GENOME));
        assertEquals("forestry.api.apiculture.IBeeGenome", remapper(LegacyVersion.V1_2_5).mapString("forestry.api.apiculture.IBeeGenome"));
        assertEquals(SHIM_GENOME, remapper(null).map(GENOME));
        Map<String, byte[]> shaded = classes();
        assertEquals(1, relocate(null, shaded, remapper(null)));
        assertEquals(Set.of("forestry/mod_Forestry", FLOWERS), shaded.keySet());
    }

    @Test
    void besideTheModernModTheyMoveTogether() {
        CrossVersionPackages packages = new CrossVersionPackages();
        for (String name : List.of(GENOME, FLOWERS)) packages.add(LegacyVersion.V1_4_7, name);
        packages.modern(Set.of("forestry/api/apiculture"), Set.of()).done();
        LegacyRemapper owner = remapper(LegacyVersion.V1_2_5);
        owner.crossVersion(packages);
        assertEquals("legacyconnector_relocated/v1_4_7/" + GENOME, owner.map(GENOME));
        LegacyRemapper later = remapper(null);
        later.crossVersion(packages);
        assertEquals(SHIM_GENOME, later.map(GENOME));
    }
}
