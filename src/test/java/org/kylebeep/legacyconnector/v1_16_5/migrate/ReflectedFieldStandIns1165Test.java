package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.Mcp1165Names;

/** The loader's audit counts a reflection on a stand-in name as answered: its list is the stand-in fields of {@link ReflectedFields1165}. */
class ReflectedFieldStandIns1165Test {
    @Test
    void theAuditKnowsEveryStandIn() {
        Set<String> fields = new TreeSet<>();
        for (Field f : ReflectedFields1165.class.getDeclaredFields()) {
            int mod = f.getModifiers();
            if (Modifier.isPublic(mod) && Modifier.isStatic(mod) && f.getType() == Object.class) fields.add(f.getName());
        }
        fields.remove("legacy$absent"); // the place of a field nothing answers: the audit goes on counting it as missing
        assertEquals(fields, new TreeSet<>(Mcp1165Names.REFLECTED_FIELD_STAND_INS));
    }
}
