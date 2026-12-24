package org.kylepitcock.legacyconnector.loader.tools;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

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
}
