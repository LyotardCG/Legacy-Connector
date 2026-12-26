package org.kylebeep.legacyconnector.loader.mapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** An obfuscated field is found by its name and its type, and ModLoader's renderer class is known without a package. */
class NotchFieldTypesTest {
    @Test
    void aLetterUsedTwiceOnTheWayUpIsToldApartByItsType() {
        NotchNames n = NotchNames.get();
        assertEquals("field_70151_c", n.field("of", "d", "I", null));          // Entity.fire
        String attributes = n.field("of", "d", "Lov;", null);
        assertNotNull(attributes);
        assertNotEquals("field_70151_c", attributes);
        assertEquals(attributes, n.field("of", "d", null), "without a type: the nearest");
        assertEquals("field_70151_c", n.field("my/Mob", "d", "I", Map.of("my/Mob", new String[] {"of"})));
    }

    @Test
    void modLoadersRendererIsAnEntityRenderer() {
        NotchNames n = NotchNames.get("1.5.2");
        Map<String, String[]> locals = Map.of("my/Renderer", new String[] {"EntityRendererProxy"});
        assertEquals("func_78473_a", n.method("my/Renderer", "a", "(F)V", locals));
        assertNotNull(n.method("my/Renderer", "b", "(F)V", locals));
    }
}
