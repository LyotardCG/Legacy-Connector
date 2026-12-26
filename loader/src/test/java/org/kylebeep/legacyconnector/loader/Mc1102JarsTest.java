package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.mapping.ForwardRenames;

/** 1.10.2 as a source version: how a declared version reads, the toggle, the table chain, and that the class rename targets exist in the 1.12.2 shim. */
class Mc1102JarsTest {
    @BeforeEach
    @AfterEach
    void reset() {
        System.clearProperty(Mc1102Jars.PROPERTY);
        Mc1102Jars.configure(new Properties());
    }

    @Test
    void declaredVersions() {
        assertEquals(Boolean.TRUE, Mc1102Jars.declares110("[1.10.2]"));
        assertEquals(Boolean.TRUE, Mc1102Jars.declares110("[1.10,1.11)"));
        assertEquals(Boolean.TRUE, Mc1102Jars.declares110("1.10.2"));
        assertEquals(Boolean.FALSE, Mc1102Jars.declares110("[1.11.2]"));
        assertEquals(Boolean.FALSE, Mc1102Jars.declares110("[1.10.2,1.11.2]"), "a range that includes 1.11.2 is left to the 1.11.2 tables");
        assertEquals(Boolean.FALSE, Mc1102Jars.declares110("[1.12.2]"));
        assertNull(Mc1102Jars.declares110(null));
        assertNull(Mc1102Jars.declares110("[1.9.4]"));
        assertNull(Mc1102Jars.declares110("[1.7.10]"));
    }

    @Test
    void toggle() {
        assertTrue(Mc1102Jars.enabled());
        Properties p = new Properties();
        p.setProperty(Mc1102Jars.CONFIG_KEY, "false");
        Mc1102Jars.configure(p);
        assertFalse(Mc1102Jars.enabled());
        System.setProperty(Mc1102Jars.PROPERTY, "true");
        assertTrue(Mc1102Jars.enabled(), "the system property wins");
    }

    @Test
    void sourceVersionIsHostedAs1122WithTheTablesOf1112First() {
        assertEquals(LegacyVersion.V1_12_2, LegacyVersion.V1_10_2.family());
        assertEquals(LegacyVersion.V1_12_2, LegacyVersion.V1_10_2.forward());
        assertEquals("legacyconnector/v1_12_2/", LegacyVersion.V1_10_2.linkPrefix());
        assertFalse(LegacyVersion.V1_10_2.numericIds());
        assertTrue(LegacyVersion.V1_10_2.isSourceOn1122());
        assertEquals(java.util.List.of("1.11.2", "1.9-1.10", "1.10.2"), LegacyVersion.V1_10_2.forwardTableIds());
    }

    @Test
    void classRenameTargetsExistInTheShim() throws Exception {
        Set<String> shim = new HashSet<>();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("legacyconnector/legacy/1.12.2/hierarchy.txt")) {
            assertNotNull(in);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                int sp = line.indexOf(' ');
                if (sp > 0) shim.add(line.substring(0, sp));
            }
        }
        var renames = ForwardRenames.forVersion(LegacyVersion.V1_10_2);
        assertTrue(renames.size() >= ForwardRenames.forVersion(LegacyVersion.V1_11_2).size(), "the 1.11.2 renames apply to 1.10.2 jars too");
        for (var e : renames.entrySet()) {
            if (!e.getValue().startsWith("mezz/jei/")) assertTrue(shim.contains(e.getValue()), e.getKey() + " -> " + e.getValue() + " is not a 1.12.2 class");
        }
    }

    @Test
    void aModsOwnRegistryIsBuiltWithTheMovedBuilder() {
        for (LegacyVersion v : java.util.List.of(LegacyVersion.V1_11_2, LegacyVersion.V1_10_2, LegacyVersion.V1_9_4)) {
            for (String c : java.util.List.of("RegistryBuilder", "IForgeRegistry$AddCallback", "IForgeRegistry$ClearCallback", "IForgeRegistry$CreateCallback")) {
                assertEquals("net/minecraftforge/registries/" + c, ForwardRenames.map(v, "net/minecraftforge/fml/common/registry/" + c), v.id());
            }
        }
    }

    @Test
    void theHorseChestHadItsOldNameUpTo1102() {
        String old = "net/minecraft/inventory/AnimalChest";
        for (LegacyVersion v : java.util.List.of(LegacyVersion.V1_10_2, LegacyVersion.V1_9_4, LegacyVersion.V1_8_9)) {
            assertEquals("net/minecraft/inventory/ContainerHorseChest", ForwardRenames.map(v, old), v.id());
        }
        assertFalse(ForwardRenames.forVersion(LegacyVersion.V1_11_2).containsKey(old));
    }
}
