package org.kylebeep.legacyconnector.v1_18_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Forge 1.16.5 to 1.18.2 posted the ModelRegistryEvent for the first model load of the game only. */
class ModelRegistry1182Test {
    @Test
    void aSecondReloadPostsItToNobody() {
        ModelRegistry1182.due(List.of()); // whatever ran before, the first load is over now
        assertEquals(List.of(), ModelRegistry1182.due(List.of("one", "two")));
    }

    @Test
    void olderModsKeepIt() {
        assertTrue(ModelRegistry1182.beforeFreeze("1.15.2"));
        assertFalse(ModelRegistry1182.beforeFreeze("1.16.5"));
        assertFalse(ModelRegistry1182.beforeFreeze("1.18.2"));
    }
}
