package org.kylepitcock.legacyconnector.loader.mapping;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * A notch-named jar (a universal ModLoader/Forge build such as Smart Moving 14.6) reads a field of another mod's class whose superclass that
 * jar names in MCP names (Render Player API's {@code api/player/model/ModelPlayer extends net/minecraft/client/model/ModelBiped}): the walk
 * must look at {@code ModelBiped}'s own fields (notch {@code bbj}), not skip straight to its superclass.
 */
class NotchNamesMcpSuperTest {
    private static final String MODEL_PLAYER = "api/player/model/ModelPlayer";

    @Test
    void anMcpNamedVanillaSuperclassIsLookedUpUnderItsNotchName() {
        NotchNames notch = NotchNames.get("1.6.4");
        Map<String, String[]> locals = Map.of(MODEL_PLAYER, new String[] {"net/minecraft/client/model/ModelBiped"});
        assertEquals("field_78115_e", notch.field(MODEL_PLAYER, "e", locals), "bipedBody");
        assertEquals("field_78116_c", notch.field(MODEL_PLAYER, "c", locals), "bipedHead");
        // the notch-named path still works, and a name the class does not have stays unmapped
        assertEquals("field_78115_e", notch.field("bbj", "e", null));
        assertNull(notch.field(MODEL_PLAYER, "zz", locals));
    }
}
