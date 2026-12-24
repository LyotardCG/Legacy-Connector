package org.kylepitcock.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLClassLoader;
import org.junit.jupiter.api.Test;

/**
 * A 1.12.2 object holder whose name is registered with an object of another type stays unset (as in Forge 1.12); the warning names which case it
 * is: another object under the name, or one class loaded twice (the field's class and the object's class from two loaders).
 */
class Holders1122Test {
    public static class Holders {
        public static Holders INHIBITOR;
    }

    @Test
    void anotherObjectUnderTheNameIsNamed() throws Exception {
        Field f = Holders.class.getField("INHIBITOR");
        String msg = Holders1122.describeMismatch(f, "incorporeal:corporea_inhibitor", "a block registered first");
        assertTrue(msg.contains("incorporeal:corporea_inhibitor"), msg);
        assertTrue(msg.contains("the registry holds a java.lang.String"), msg);
        assertTrue(msg.contains("another object under the name"), msg);
    }

    @Test
    void oneClassFromTwoLoadersIsNamed() throws Exception {
        Field f = Holders.class.getField("INHIBITOR");
        URL here = Holders.class.getProtectionDomain().getCodeSource().getLocation();
        try (URLClassLoader other = new URLClassLoader(new URL[] {here}, null)) {
            Object twin = other.loadClass(Holders.class.getName()).getDeclaredConstructor().newInstance();
            String msg = Holders1122.describeMismatch(f, "incorporeal:corporea_inhibitor", twin);
            assertTrue(msg.contains("the same class from two class loaders"), msg);
        }
    }

    public static class Liar implements org.kylepitcock.legacyconnector.core.crossversion.Hybrid {}

    @Test
    void hybridHolderTakesTheHybridBehindTheView() {
        Liar liar = new Liar();
        org.kylepitcock.legacyconnector.core.crossversion.Hybrid.View view = () -> liar;
        assertSame(liar, Holders1122.hybridOf(view, Liar.class));
        assertNull(Holders1122.hybridOf(view, Holders.class), "a view of another class fills nothing");
        assertNull(Holders1122.hybridOf(liar, Liar.class), "only a registry view is unwrapped");
        assertNull(Holders1122.hybridOf(null, Liar.class));
    }
}
