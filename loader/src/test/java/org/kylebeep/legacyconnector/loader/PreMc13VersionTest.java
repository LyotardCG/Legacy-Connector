package org.kylebeep.legacyconnector.loader;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The source versions hosted as 1.4.7 after a rename: all four share the tables, only the ones before 1.3 had two games (client and server) and one single-player world. */
class PreMc13VersionTest {
    @Test
    void theFourSourceVersionsShareTheRoute() {
        Set<LegacyVersion> four = Set.of(LegacyVersion.V1_0, LegacyVersion.V1_1, LegacyVersion.V1_2_5, LegacyVersion.V1_3_2);
        for (LegacyVersion v : LegacyVersion.values()) {
            assertEquals(four.contains(v), v.isNotchSource(), v.id());
            assertEquals(four.contains(v) && v != LegacyVersion.V1_3_2, v.isPre13(), v.id());
            if (!four.contains(v)) continue;
            assertEquals(LegacyVersion.V1_7_10, v.forward(), v.id());
            assertTrue(v.numericIds() && v.flatNames(), v.id());
            assertEquals(LegacyVersion.V1_2_5.forwardTableIds(), v.forwardTableIds(), v.id());
        }
    }

    @Test
    void clientAndServerBuildsAreOnlyChosenBefore13() {
        for (LegacyVersion v : List.of(LegacyVersion.V1_0, LegacyVersion.V1_1, LegacyVersion.V1_2_5, LegacyVersion.V1_3_2)) {
            LegacyJar client = jar("client-" + v.id() + ".zip", v, 'c'), server = jar("server-" + v.id() + ".zip", v, 's');
            var dropped = Mc125Builds.select(List.of(client, server), "SERVER");
            if (v.isPre13()) assertEquals(Set.of(client), dropped.keySet(), v.id());
            else assertTrue(dropped.isEmpty(), v.id());
        }
    }

    private static LegacyJar jar(String name, LegacyVersion source, char side) {
        LegacyJar j = new LegacyJar(java.nio.file.Path.of(name));
        j.version = LegacyVersion.V1_4_7;
        j.sourceVersion = source;
        j.notchSide = side;
        LegacyModDecl d = new LegacyModDecl();
        d.legacyId = "mod_Test";
        d.mainClass = "mod_Test";
        j.mods.add(d);
        return j;
    }
}
