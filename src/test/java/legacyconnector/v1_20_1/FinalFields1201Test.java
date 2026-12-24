package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

/**
 * {@link FinalFields1201} through {@link Early1201}: Java 8's final-field hack (Pixelmon making {@code Lifecycle.EXPERIMENTAL} the stable lifecycle)
 * writes the static final; one the mod did not mark stays refused.
 */
class FinalFields1201Test {
    static final class Holder {
        static final Object VALUE = new Object();
        static final Object OTHER = new Object();
        static final Object KEPT = new Object();
    }

    @Test
    void theModifiersHackMakesAStaticFinalWritable() throws Exception {
        Field value = Early1201.classGetDeclaredField(Holder.class, "VALUE");
        Field other = Early1201.classGetDeclaredField(Holder.class, "OTHER");
        value.setAccessible(true);
        other.setAccessible(true);
        Field modifiers = Early1201.classGetDeclaredField(Field.class, "modifiers");
        modifiers.setAccessible(true);
        Early1201.fieldSetInt(modifiers, value, value.getModifiers() & ~Modifier.FINAL);
        assertEquals(value.getModifiers() & ~Modifier.FINAL, Early1201.fieldGetInt(modifiers, value));
        Object replacement = Early1201.fieldGet(other, null);
        Early1201.fieldSet(value, null, replacement);
        assertSame(Holder.OTHER, Early1201.fieldGet(value, null));
    }

    @Test
    void aStaticFinalTheModDidNotMarkStaysRefused() throws Exception {
        Field kept = Early1201.classGetDeclaredField(Holder.class, "KEPT");
        kept.setAccessible(true);
        assertThrows(IllegalAccessException.class, () -> Early1201.fieldSet(kept, null, new Object()));
        // the mark belongs to the Field object it was made on, as on Java 8
        Field modifiers = Early1201.classGetDeclaredField(Field.class, "modifiers");
        Early1201.fieldSetInt(modifiers, kept, kept.getModifiers() & ~Modifier.FINAL);
        Field again = Holder.class.getDeclaredField("KEPT");
        again.setAccessible(true);
        assertThrows(IllegalAccessException.class, () -> Early1201.fieldSet(again, null, new Object()));
    }
}
