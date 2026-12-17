package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import org.junit.jupiter.api.Test;

class ForeignAccessorsTest {
    static class Base {
        private int secret = 7;
        private String label = "a";

        private int twice(int x) {
            return 2 * x;
        }

        public String name() {
            return "base";
        }
    }

    static class Target extends Base {
        private boolean open = true;
    }

    private static Object call(String name, MethodType type, Object... args) throws Throwable {
        return ForeignAccessors.bootstrap(MethodHandles.lookup(), name, type, "net/othermod/mixin/TargetAccessor").dynamicInvoker().invokeWithArguments(args);
    }

    @Test
    void accessorNamesReadAndWriteTheFieldsTheyStandFor() throws Throwable {
        Target t = new Target();
        assertEquals(7, call("getSecret", MethodType.methodType(int.class, Object.class), t));
        assertEquals(true, call("isOpen", MethodType.methodType(boolean.class, Object.class), t));
        call("setLabel", MethodType.methodType(void.class, Object.class, String.class), t, "b");
        assertEquals("b", call("getLabel", MethodType.methodType(String.class, Object.class), t));
    }

    @Test
    void invokerAndSameNamedMethodsAreCalled() throws Throwable {
        Target t = new Target();
        assertEquals(10, call("callTwice", MethodType.methodType(int.class, Object.class, int.class), t, 5));
        assertEquals(12, call("invokeTwice", MethodType.methodType(int.class, Object.class, int.class), t, 6));
        assertEquals("base", call("name", MethodType.methodType(String.class, Object.class), t));
    }

    @Test
    void nothingThatFitsThrowsForTheMissingInterface() {
        NoClassDefFoundError e = assertThrows(NoClassDefFoundError.class,
                () -> call("getNothing", MethodType.methodType(int.class, Object.class), new Target()));
        assertEquals("net/othermod/mixin/TargetAccessor", e.getMessage());
    }
}
