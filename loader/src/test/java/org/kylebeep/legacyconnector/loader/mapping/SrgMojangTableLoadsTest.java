package org.kylebeep.legacyconnector.loader.mapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** The inspector asks a table for every SRG id of a jar: reading the whole table for each took half a minute for one large mod. */
class SrgMojangTableLoadsTest {
    @Test
    void aTableIsReadOnceUntilItIsReleased() {
        SrgMojangTable.releaseCaches();
        int before = SrgMojangTable.versionLoads();
        for (int i = 0; i < 5000; i++) for (String version : new String[] {"1.17.1", "1.18.2", "1.19.2"}) SrgMojangTable.has(version, "m_" + i + "_");
        assertEquals(3, SrgMojangTable.versionLoads() - before);
        assertFalse(SrgMojangTable.ids("1.18.2").isEmpty());
        SrgMojangTable.releaseCaches();
        SrgMojangTable.has("1.18.2", "m_1_");
        assertEquals(4, SrgMojangTable.versionLoads() - before, "released with the loader's other tables");
        SrgMojangTable.releaseCaches();
    }
}
