package org.kylebeep.legacyconnector.v1_14_4.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** From 1.15 on the chunk no longer called a block entity's {@code setPosition}. */
class Placed1144Test {
    @Test
    void onlyTheVersionsWhoseChunkCalledIt() {
        for (String v : new String[] {"1.13.2", "1.14", "1.14.4"}) assertTrue(Placed1144.toldByTheChunk(v), v);
        for (String v : new String[] {"", "1.1", "1.12.2", "1.15.2", "1.16.5", "1.20.1"}) assertFalse(Placed1144.toldByTheChunk(v), v);
    }
}
