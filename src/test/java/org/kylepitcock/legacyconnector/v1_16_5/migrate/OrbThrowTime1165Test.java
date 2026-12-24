package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.mixin.ExperienceOrbPickupDelay1122Mixin;
import org.kylepitcock.legacyconnector.v1_12_2.entity.XpOrbDelay1122;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.16's {@code ExperienceOrb.throwTime} acts again: LinkGaps1165's accessors keep it on the orb mixin, whose tick counts it down and whose playerTouch
 * hook keeps players from collecting the orb while it is above 0; 0 (nothing set) leaves the vanilla path. Mixins do not run in unit tests, so the
 * mixin's handlers are driven directly, and its injection targets are checked against 1.21.1's orb.
 */
class OrbThrowTime1165Test {
    private static final class Orb extends ExperienceOrbPickupDelay1122Mixin {}

    @Test
    void aDelayedOrbWaitsUntilTheDelayRunsOut() throws Exception {
        Orb orb = new Orb();
        Method tick = ExperienceOrbPickupDelay1122Mixin.class.getDeclaredMethod("legacyconnector$countDown", CallbackInfo.class);
        Method touch = ExperienceOrbPickupDelay1122Mixin.class.getDeclaredMethod("legacyconnector$notYet", Player.class, CallbackInfo.class);
        tick.setAccessible(true);
        touch.setAccessible(true);

        CallbackInfo vanilla = new CallbackInfo("playerTouch", true);
        touch.invoke(orb, null, vanilla);
        assertFalse(vanilla.isCancelled(), "an orb without a delay is collected as in vanilla");

        ((XpOrbDelay1122) orb).legacyconnector$setPickupDelay(2);
        assertEquals(2, ((XpOrbDelay1122) orb).legacyconnector$pickupDelay());
        for (int ticks = 0; ticks < 2; ticks++) {
            CallbackInfo early = new CallbackInfo("playerTouch", true);
            touch.invoke(orb, null, early);
            assertTrue(early.isCancelled(), "no pickup while the delay is above 0 (tick " + ticks + ")");
            tick.invoke(orb, new CallbackInfo("tick", false));
        }
        assertEquals(0, ((XpOrbDelay1122) orb).legacyconnector$pickupDelay());
        CallbackInfo late = new CallbackInfo("playerTouch", true);
        touch.invoke(orb, null, late);
        assertFalse(late.isCancelled(), "collected once the delay ran out");
    }

    @Test
    void theMixinIsAppliedAndItsTargetsExist() throws Exception {
        ExperienceOrb.class.getDeclaredMethod("tick");
        ExperienceOrb.class.getDeclaredMethod("playerTouch", Player.class);
        try (var in = OrbThrowTime1165Test.class.getResourceAsStream("/legacyconnector.mixins.json")) {
            assertTrue(new String(in.readAllBytes(), StandardCharsets.UTF_8).contains("\"ExperienceOrbPickupDelay1122Mixin\""));
        }
        // LinkGaps1165's accessors go through the orb's interface (the mixin's), not a side table
        Method get = LinkGaps1165.class.getMethod("throwTime", ExperienceOrb.class);
        Method set = LinkGaps1165.class.getMethod("setThrowTime", ExperienceOrb.class, int.class);
        assertEquals(int.class, get.getReturnType());
        assertEquals(void.class, set.getReturnType());
    }
}
