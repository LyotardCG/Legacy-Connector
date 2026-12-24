package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** The network phase check: legacy channels are play-phase payloads; Forge's login wrapper is the one configuration-phase payload. */
class SilentFailureNetworkPhasesTest {
    private static final ResourceLocation WRAPPER = ResourceLocation.fromNamespaceAndPath("legacyconnector", "login_wrapper");

    @Test
    void theLoginWrapperBelongsToTheConfigurationPhase() {
        assertTrue(SilentFailureChecks.configurationPayloadExpected("CONFIGURATION", WRAPPER));
    }

    @Test
    void anythingElseOutsideThePlayPhaseIsStillReported() {
        assertFalse(SilentFailureChecks.configurationPayloadExpected("LOGIN", WRAPPER));
        assertFalse(SilentFailureChecks.configurationPayloadExpected("CONFIGURATION", ResourceLocation.fromNamespaceAndPath("legacyconnector", "legacy")));
    }
}
