package org.kylebeep.legacyconnector.v1_20_1.client;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Only a hosted mod's menu that cannot be built stays closed without a disconnect. */
class FailedMenus1201Test {
    private static void fails() {
        throw new NullPointerException("the block is gone");
    }

    @Test
    void aHostedMenuStaysClosed() {
        assertDoesNotThrow(() -> FailedMenus1201.open("old:furnace", true, FailedMenus1201Test::fails));
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void undeclared(Throwable t) throws T {
        throw (T) t;
    }

    @Test
    void anUndeclaredExceptionAndAFailedAssertionToo() {
        assertDoesNotThrow(() -> FailedMenus1201.open("old:furnace", true, () -> FailedMenus1201Test.<RuntimeException>undeclared(new java.io.IOException("gone"))));
        assertDoesNotThrow(() -> FailedMenus1201.open("old:furnace", true, () -> {
            throw new AssertionError("gone");
        }));
        assertThrows(java.io.IOException.class, () -> FailedMenus1201.open("new:furnace", false,
                () -> FailedMenus1201Test.<RuntimeException>undeclared(new java.io.IOException("gone"))));
    }

    @Test
    void anotherMenuFailsAsTheHostHasIt() {
        assertThrows(NullPointerException.class, () -> FailedMenus1201.open("new:furnace", false, FailedMenus1201Test::fails));
    }
}
