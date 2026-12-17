package org.kylepitcock.legacyconnector.api;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class WorldAndTaskApiTest {
    @Test
    void fromLegacyAnswersNullForNonWorlds() {
        assertNull(LegacyWorlds.fromLegacy(null));
        assertNull(LegacyWorlds.fromLegacy("not a world"));
    }

    @Test
    void aiTaskRejectsNonLivings() {
        assertThrows(IllegalArgumentException.class, () -> LegacyEntities.aiTask("not a mob", 1, mob -> null));
        assertThrows(IllegalArgumentException.class, () -> LegacyEntities.aiTask(null, 1, mob -> null));
        assertThrows(NullPointerException.class, () -> LegacyEntities.aiTask("x", 1, null));
    }
}
