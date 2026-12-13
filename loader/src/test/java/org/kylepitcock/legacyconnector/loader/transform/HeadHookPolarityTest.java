package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A head hook followed by {@code ifne; return} returns on false; one followed by {@code ifeq; return} on true (no op recorded). */
class HeadHookPolarityTest {
    private static CoremodHookDiscovery.Hook hook(String jump) {
        return new CoremodHookDiscovery.Hook("net/minecraft/client/renderer/EntityRenderer.func_78484_h()V#head-cancel", "mod/Hooks", "onRain", "()Z",
                List.of("invokestatic mod/Hooks.onRain()Z", jump, "return"), List.of());
    }

    @Test
    void jumpOverTheReturnOnTrueReturnsOnFalse() {
        assertEquals(CoremodHookDiscovery.RETURNS_ON_FALSE, hook("ifne").combineOp());
    }

    @Test
    void jumpOverTheReturnOnFalseReturnsOnTrue() {
        assertEquals("", hook("ifeq").combineOp());
    }
}
