package org.kylebeep.legacyconnector.loader.tools;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

/**
 * The 1.20.1 gap report's target list takes libraries from a shared Gradle cache (the newest version there); the game's runtime class path decides:
 * a library the runtime holds in another version is left out of the targets, so the version the game loads is the one indexed (a 6.0 alpha of
 * jopt-simple lacks {@code Strings.join}, which the 5.0.4 Minecraft 1.21.1 ships has).
 */
class Gap1201ClasspathTest {
    private static final String CACHE = "C:/cache/modules-2/files-2.1/";

    @Test
    void coordinatesOfAGradleCacheJar() {
        assertArrayEquals(new String[] {"net.sf.jopt-simple:jopt-simple", "5.0.4"},
                Gap1201.mavenCoordinates("C:\\cache\\modules-2\\files-2.1\\net.sf.jopt-simple\\jopt-simple\\5.0.4\\abc\\jopt-simple-5.0.4.jar"));
        assertNull(Gap1201.mavenCoordinates("C:/build/moddev/artifacts/neoforge-21.1.268-merged.jar"));
    }

    @Test
    void aTargetLibraryInAnotherVersionThanTheRuntimeIsLeftOut() {
        String jopt6 = CACHE + "net.sf.jopt-simple/jopt-simple/6.0-alpha-3/h/jopt-simple-6.0-alpha-3.jar";
        String jopt5 = CACHE + "net.sf.jopt-simple/jopt-simple/5.0.4/h/jopt-simple-5.0.4.jar";
        String gson = CACHE + "com.google.code.gson/gson/2.10.1/h/gson-2.10.1.jar";
        String neo = "C:/build/moddev/artifacts/neoforge-21.1.268-merged.jar";
        String other = CACHE + "org.joml/joml/1.10.5/h/joml-1.10.5.jar";
        String kept = Gap1201.withoutOtherVersions(String.join(",", neo, jopt6, gson, other), List.of(jopt5, gson));
        assertEquals(String.join(",", neo, gson, other), kept);
    }

    /** The report runs without FML on its class path: a loader class it names whose supertypes are FML's stops every in-place probe at start-up. */
    @Test
    void noLoaderClassTheReportNamesExtendsAnFmlType() throws Exception {
        TreeSet<String> named = new TreeSet<>();
        try (var in = Gap1201.class.getResourceAsStream("Gap1201.class")) {
            new ClassReader(in).accept(new ClassRemapper(new ClassWriter(0), new Remapper() {
                @Override
                public String map(String name) {
                    if (name.startsWith("org/kylebeep/legacyconnector/loader/")) named.add(name);
                    return name;
                }
            }), 0);
        }
        assertTrue(named.contains("org/kylebeep/legacyconnector/loader/ForgeLanguageProviders"), named.toString());
        for (String name : named) {
            try (var in = Gap1201.class.getResourceAsStream("/" + name + ".class")) {
                ClassReader cr = new ClassReader(in);
                List<String> supers = new java.util.ArrayList<>(List.of(cr.getInterfaces()));
                supers.add(cr.getSuperName());
                assertTrue(supers.stream().noneMatch(t -> t.startsWith("net/neoforged/")), name + " extends " + supers);
            }
        }
    }
}
