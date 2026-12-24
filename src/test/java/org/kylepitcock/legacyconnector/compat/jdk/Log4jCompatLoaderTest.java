package org.kylepitcock.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.Test;

/** log4j's Loader.getResource as legacy mods use it: a missing resource is null (never an empty stream), a present one has a URL (#311). */
class Log4jCompatLoaderTest {
    @Test
    void missingResourceIsNull() {
        assertNull(Log4jCompat.getResource("no/such/legacyconnector-test-resource.json", null));
        assertNull(Log4jCompat.getResource("no/such/legacyconnector-test-resource.json", Log4jCompatLoaderTest.class.getClassLoader()));
    }

    @Test
    void presentResourceHasAUrl() {
        assertNotNull(Log4jCompat.getResource("org/kylepitcock/legacyconnector/compat/jdk/Log4jCompatLoaderTest.class", null));
    }
}
