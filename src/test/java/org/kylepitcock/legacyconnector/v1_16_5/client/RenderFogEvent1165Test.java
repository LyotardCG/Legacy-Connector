package org.kylepitcock.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_20_1.ForgeApi1201;
import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.Event$Result;
import net.minecraft.world.level.material.FogType;
import org.junit.jupiter.api.Test;

/**
 * Forge 36 posted {@code RenderFogEvent} at the end of vanilla 1.16.5's linear fog branch only: not under water (exp2, no event) and not after a
 * cancelled {@code FogDensity} (the branches were skipped; {@code FogDensity1165} posts it only when not cancelled).
 */
class RenderFogEvent1165Test {
    @Test
    void postedOutsideWaterOnly() {
        assertFalse(RenderFogEvent1165.postedFor(FogType.WATER), "vanilla's water fog was exp2 and posted nothing");
        assertTrue(RenderFogEvent1165.postedFor(FogType.NONE));
        assertTrue(RenderFogEvent1165.postedFor(FogType.LAVA), "lava was in the linear branch");
        assertTrue(RenderFogEvent1165.postedFor(FogType.POWDER_SNOW), "linear fog in 1.21.1, as everything but water in 1.16");
    }

    /** Forge 36's listeners set the event's result (its {@code @HasResult}): the call links, and the value is where the layer's event rules keep it. */
    @Test
    void listenersSetAResult() throws Exception {
        assertEquals(void.class, RenderFogEvent1165.class.getMethod("setResult", Event$Result.class).getReturnType());
        RenderFogEvent1165 event = new RenderFogEvent1165(null, 64.0F);
        assertEquals(Event$Result.DEFAULT, event.getResult());
        event.setResult(Event$Result.ALLOW);
        assertEquals(Event$Result.ALLOW, event.getResult());
        assertEquals(Event$Result.ALLOW, ForgeApi1201.storedResult(event));
        assertTrue(event.hasResult());
    }
}
