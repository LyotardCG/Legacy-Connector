package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * 1.20.1's {@code RealmsMainScreen.realmsServers} is read through {@link ClientCompat#realmsServers}, which reads 1.21.1's private {@code serverList}: the field
 * must still be there and iterable (checked without initializing the screen class).
 */
class RealmsServers1201Test {
    @Test
    void theRealmsListFieldIsThere() throws Exception {
        Class<?> screen = Class.forName("com.mojang.realmsclient.RealmsMainScreen", false, RealmsServers1201Test.class.getClassLoader());
        Class<?> type = screen.getDeclaredField("serverList").getType();
        assertTrue(Iterable.class.isAssignableFrom(type), type.getName());
    }
}
