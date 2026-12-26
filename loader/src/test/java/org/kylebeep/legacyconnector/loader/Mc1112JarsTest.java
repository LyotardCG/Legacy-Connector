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

/** 1.11.2 as a source version: how a declared version reads, the toggle, and that the class rename table points at classes the 1.12.2 shim has. */
class Mc1112JarsTest {
    @BeforeEach
    @AfterEach
    void reset() {
        System.clearProperty(Mc1112Jars.PROPERTY);
        Mc1112Jars.configure(new Properties());
    }

    @Test
    void declaredVersions() {
        assertEquals(Boolean.TRUE, Mc1112Jars.declares111("[1.11.2]"));
        assertEquals(Boolean.TRUE, Mc1112Jars.declares111("[1.11]"));
        assertEquals(Boolean.TRUE, Mc1112Jars.declares111("1.11.2"));
        assertEquals(Boolean.TRUE, Mc1112Jars.declares111("[1.10,1.12)"), "the range stops before 1.12");
        assertEquals(Boolean.FALSE, Mc1112Jars.declares111("[1.12.2]"));
        assertEquals(Boolean.FALSE, Mc1112Jars.declares111("[1.11,1.12.2]"), "a range that includes 1.12.2 runs there");
        assertNull(Mc1112Jars.declares111(null));
        assertNull(Mc1112Jars.declares111("[1.7.10]"));
    }

    @Test
    void toggle() {
        assertTrue(Mc1112Jars.enabled());
        Properties p = new Properties();
        p.setProperty(Mc1112Jars.CONFIG_KEY, "false");
        Mc1112Jars.configure(p);
        assertFalse(Mc1112Jars.enabled());
        System.setProperty(Mc1112Jars.PROPERTY, "true");
        assertTrue(Mc1112Jars.enabled(), "the system property wins");
    }

    @Test
    void sourceVersionIsHostedAs1122() {
        assertEquals(LegacyVersion.V1_12_2, LegacyVersion.V1_11_2.family());
        assertEquals(LegacyVersion.V1_12_2, LegacyVersion.V1_11_2.forward());
        assertEquals("legacyconnector/v1_12_2/", LegacyVersion.V1_11_2.linkPrefix());
        assertFalse(LegacyVersion.V1_11_2.numericIds());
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
        var renames = ForwardRenames.forVersion(LegacyVersion.V1_11_2);
        assertFalse(renames.isEmpty());
        for (var e : renames.entrySet()) {
            // the shim classes below the shim prefix are hand-written; the hierarchy file lists the legacy names of the full 1.12.2 API
            if (!e.getValue().startsWith("mezz/jei/")) assertTrue(shim.contains(e.getValue()), e.getKey() + " -> " + e.getValue() + " is not a 1.12.2 class");
        }
    }
}
