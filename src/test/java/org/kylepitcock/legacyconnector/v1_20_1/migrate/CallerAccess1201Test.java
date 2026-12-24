package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import legacyconnector.v1_20_1.Early1201;
import org.junit.jupiter.api.Test;

/**
 * The translator routes a mod's {@code Field.get}/{@code Method.invoke} through {@link Early1201}; Java's access check is caller-sensitive, so a mod
 * reading its own private member (allowed for its code) was refused once the layer made the call. The routed call keeps the mod's own access, and only
 * that: another class's private member is still refused.
 */
class CallerAccess1201Test {
    static final class Holder {
        private static String secret = "own";
        private int count = 3;

        private String hidden() {
            return "called";
        }

        static Object readOwn() throws Exception {
            return Early1201.fieldGet(Holder.class.getDeclaredField("secret"), null);
        }

        static int readOwnInt(Holder h) throws Exception {
            return Early1201.fieldGetInt(Holder.class.getDeclaredField("count"), h);
        }

        static void writeOwn(String value) throws Exception {
            Early1201.fieldSet(Holder.class.getDeclaredField("secret"), null, value);
        }

        static Object callOwn(Holder h) throws Exception {
            return Early1201.methodInvoke(Holder.class.getDeclaredMethod("hidden"), h);
        }
    }

    @Test
    void aClassKeepsAccessToItsOwnPrivateMembers() throws Exception {
        assertEquals("own", Holder.readOwn());
        assertEquals(3, Holder.readOwnInt(new Holder()));
        Holder.writeOwn("changed");
        assertEquals("changed", Holder.readOwn());
        assertEquals("called", Holder.callOwn(new Holder()));
    }

    /** Not a nestmate of {@link Holder} and in another package: Java refuses it the field, and so does the routed call. */
    @Test
    void anotherPackagesPrivateMemberIsStillRefused() throws Exception {
        java.lang.reflect.Field field = String.class.getDeclaredField("value");
        assertThrows(IllegalAccessException.class, () -> Early1201.fieldGet(field, "x"));
    }
}
