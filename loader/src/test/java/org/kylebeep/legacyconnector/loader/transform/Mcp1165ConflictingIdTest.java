package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** One id with different Mojang names per declaring class (MCPConfig 1.14.4 and 1.15.2: func_175456_n) is answered by the owner. */
class Mcp1165ConflictingIdTest {
    private final Mcp1165Names names = new Mcp1165Names(Map.of(),
            Map.of("func_175456_n", "resetAmbientSoundTime",
                    "func_175456_n@test/MobEntity", "resetAmbientSoundTime",
                    "func_175456_n@test/AnimalEntity", "addBehaviourGoals"));

    @Test
    void theDeclaringClassDecides() {
        assertEquals("addBehaviourGoals", names.byOwner("test/AnimalEntity", "func_175456_n"));
        assertEquals("resetAmbientSoundTime", names.byOwner("test/MobEntity", "func_175456_n"));
    }

    @Test
    void aSubclassAsksItsSuperclasses() {
        assertNull(names.byOwner("test/Cow", "func_175456_n"));
        names.superOf = c -> c.equals("test/Cow") ? "test/AnimalEntity" : null;
        assertEquals("addBehaviourGoals", names.byOwner("test/Cow", "func_175456_n"));
    }

    @Test
    void anIdWithoutOwnerRowsIsLeftToTheBareName() {
        assertNull(names.byOwner("test/MobEntity", "func_1_a"));
    }
}
