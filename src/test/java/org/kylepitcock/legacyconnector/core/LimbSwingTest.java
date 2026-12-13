package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import net.minecraft.world.entity.WalkAnimationState;
import org.junit.jupiter.api.Test;

/** The legacy limb fields and the modern walk animation are the same state, advanced by the same formula. */
class LimbSwingTest {
    @Test
    void walkAnimationHasTheFieldsTheAccessorNames() throws Exception {
        for (String name : new String[] {"position", "speed", "speedOld"}) {
            Field f = WalkAnimationState.class.getDeclaredField(name);
            assertEquals(float.class, f.getType(), name);
        }
    }

    @Test
    void modernUpdateEqualsTheLegacyFormula() {
        // 1.7.10 moveEntityWithHeading: prev = amount; amount += (target - amount) * 0.4; swing += amount
        WalkAnimationState state = new WalkAnimationState();
        float swing = 0, amount = 0, prev;
        for (float target : new float[] {1.0F, 1.0F, 0.5F, 0.0F, 0.0F}) {
            prev = amount;
            amount += (target - amount) * 0.4F;
            swing += amount;
            state.update(target, 0.4F);
            assertEquals(swing, state.position(), 1.0e-5F);
            assertEquals(amount, state.speed(), 1.0e-5F);
            assertEquals(prev, state.speed(0.0F), 1.0e-5F);
        }
    }
}
