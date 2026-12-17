package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Field;

import legacyconnector.v1_20_1.net.minecraftforge.fml.unsafe.UnsafeHacks;
import org.junit.jupiter.api.Test;

/** Forge 1.20.1's UnsafeHacks facade: an instance without its constructor, and final fields read and written in place. */
class UnsafeHacks1201Test {
    static final class Loaded {
        final String name;
        final int size;
        static String shared = "a";

        Loaded() {
            throw new IllegalStateException("the constructor must not run");
        }
    }

    @Test
    void newInstanceSkipsTheConstructorAndFieldsAreWritable() throws Exception {
        Loaded l = UnsafeHacks.newInstance(Loaded.class);
        assertNull(l.name);
        Field name = Loaded.class.getDeclaredField("name");
        Field size = Loaded.class.getDeclaredField("size");
        UnsafeHacks.setField(name, l, "shader");
        UnsafeHacks.setIntField(size, l, 7);
        assertEquals("shader", UnsafeHacks.getField(name, l));
        assertEquals(7, UnsafeHacks.getIntField(size, l));

        Loaded copy = UnsafeHacks.newInstance(Loaded.class);
        UnsafeHacks.copyFields(copy, l);
        assertEquals("shader", copy.name);
        assertEquals(7, copy.size);
    }

    @Test
    void staticFieldsGoThroughTheirBase() throws Exception {
        Field shared = Loaded.class.getDeclaredField("shared");
        UnsafeHacks.setField(shared, null, "b");
        assertEquals("b", Loaded.shared);
        assertEquals("b", UnsafeHacks.getField(shared, null));
    }
}
