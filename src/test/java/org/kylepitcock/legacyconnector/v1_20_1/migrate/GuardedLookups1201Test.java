package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Field;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import org.junit.jupiter.api.Test;

/** A guarded reflective lookup of a missing Forge field fails with an exception its guard catches. */
class GuardedLookups1201Test {
    static class Owner {
        @SuppressWarnings("unused")
        private int present;
    }

    @Test
    void presentFieldIsFound() {
        Field f = GuardedLookups1201.findField(Owner.class, "present", "java/lang/IllegalAccessException");
        assertNotNull(f);
        assertEquals("present", f.getName());
    }

    @Test
    void missingFieldUnderACheckedGuardThrowsTheGuardsType() {
        // the guard catches only IllegalAccessException: NeoForge's runtime exception would pass it
        Throwable t = assertThrows(Throwable.class, () -> GuardedLookups1201.findField(Owner.class, "busID", "java/lang/IllegalAccessException"));
        assertSame(IllegalAccessException.class, t.getClass());
        assertSame(ObfuscationReflectionHelper.UnableToFindFieldException.class, t.getCause().getClass());
    }

    @Test
    void missingFieldUnderARuntimeGuardKeepsNeoForgesException() {
        assertThrows(ObfuscationReflectionHelper.UnableToFindFieldException.class,
                () -> GuardedLookups1201.findField(Owner.class, "busID", "java/lang/RuntimeException,java/lang/IllegalAccessException"));
        assertThrows(ObfuscationReflectionHelper.UnableToFindFieldException.class, () -> GuardedLookups1201.findField(Owner.class, "busID", "*"));
    }

    @Test
    void firstGuardThatCanStandForItWins() {
        Throwable t = assertThrows(Throwable.class,
                () -> GuardedLookups1201.findField(Owner.class, "busID", "java/lang/NoSuchFieldException,java/lang/IllegalAccessException"));
        assertSame(NoSuchFieldException.class, t.getClass());
    }
}
