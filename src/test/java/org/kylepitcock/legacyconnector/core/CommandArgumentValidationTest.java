package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class CommandArgumentValidationTest {
    private static final Set<String> TRANSLATED = Set.of("ebwizardry", "terramity");

    @Test
    void onlyClassesOfTranslatedModsAreDeferred() {
        assertFalse(CommandArgumentValidation.deferredToModLoading("minecraft", TRANSLATED));
        assertFalse(CommandArgumentValidation.deferredToModLoading("neoforge", TRANSLATED));
        assertFalse(CommandArgumentValidation.deferredToModLoading("create", TRANSLATED)); // a native mod
        assertFalse(CommandArgumentValidation.deferredToModLoading(null, TRANSLATED)); // unnamed module
        assertTrue(CommandArgumentValidation.deferredToModLoading("ebwizardry", TRANSLATED));
    }

    @Test
    void noTranslatedModsMeansNothingIsRelaxed() {
        assertFalse(CommandArgumentValidation.deferredToModLoading("ebwizardry", Set.of()));
        assertFalse(CommandArgumentValidation.deferredToModLoading(String.class));
    }
}
