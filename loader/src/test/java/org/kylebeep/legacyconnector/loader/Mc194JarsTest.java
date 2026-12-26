package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 1.9.4 as a source version: how a declared version reads, the toggle, the table chain and that the jar is hosted as 1.12.2. */
class Mc194JarsTest {
    @BeforeEach
    @AfterEach
    void reset() {
        System.clearProperty(Mc194Jars.PROPERTY);
        Mc194Jars.configure(new Properties());
    }

    @Test
    void declaredVersions() {
        assertEquals(Boolean.TRUE, Mc194Jars.declares19("[1.9.4]"));
        assertEquals(Boolean.TRUE, Mc194Jars.declares19("[1.9]"));
        assertEquals(Boolean.TRUE, Mc194Jars.declares19("1.9.4"));
        assertEquals(Boolean.TRUE, Mc194Jars.declares19("1.9"));
        assertEquals(Boolean.TRUE, Mc194Jars.declares19("[1.9,1.10)"), "the range stops before 1.10");
        assertEquals(Boolean.FALSE, Mc194Jars.declares19("[1.9.4,1.10.2]"), "a range that includes 1.10.2 is the newer version's");
        assertEquals(Boolean.FALSE, Mc194Jars.declares19("[1.9.4,1.12.2]"));
        assertEquals(Boolean.FALSE, Mc194Jars.declares19("1.10.2"));
        assertEquals(Boolean.FALSE, Mc194Jars.declares19("1.11.2"));
        assertEquals(Boolean.FALSE, Mc194Jars.declares19("1.19.2"), "1.19 is not 1.9");
        assertNull(Mc194Jars.declares19("[1.8.9]"));
        assertNull(Mc194Jars.declares19(null));
    }

    @Test
    void toggle() {
        assertTrue(Mc194Jars.enabled());
        Properties p = new Properties();
        p.setProperty(Mc194Jars.CONFIG_KEY, "false");
        Mc194Jars.configure(p);
        assertFalse(Mc194Jars.enabled());
        System.setProperty(Mc194Jars.PROPERTY, "true");
        assertTrue(Mc194Jars.enabled(), "the system property wins");
    }

    @Test
    void sourceVersionIsHostedAs1122() {
        assertEquals(LegacyVersion.V1_12_2, LegacyVersion.V1_9_4.family());
        assertEquals(LegacyVersion.V1_12_2, LegacyVersion.V1_9_4.forward());
        assertEquals("legacyconnector/v1_12_2/", LegacyVersion.V1_9_4.linkPrefix());
        assertTrue(LegacyVersion.V1_9_4.isSourceOn1122());
        assertFalse(LegacyVersion.V1_9_4.numericIds());
        assertEquals(java.util.List.of("1.11.2", "1.9-1.10", "1.10.2", "1.9.4"), LegacyVersion.V1_9_4.forwardTableIds());
    }

    @Test
    void theNumberTagBaseWasNestedUpTo194() {
        String nested = "net/minecraft/nbt/NBTBase$NBTPrimitive", top = "net/minecraft/nbt/NBTPrimitive";
        assertEquals(top, org.kylebeep.legacyconnector.loader.mapping.ForwardRenames.map(LegacyVersion.V1_9_4, nested));
        assertEquals(top, org.kylebeep.legacyconnector.loader.mapping.ForwardRenames.map(LegacyVersion.V1_8_9, nested));
        assertFalse(org.kylebeep.legacyconnector.loader.mapping.ForwardRenames.forVersion(LegacyVersion.V1_10_2).containsKey(nested));
    }
}
