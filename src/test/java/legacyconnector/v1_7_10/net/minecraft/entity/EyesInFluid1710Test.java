package legacyconnector.v1_7_10.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Forge 1.7.10's surface rule of a mod fluid: filled from the bottom, a gas (negative share) from the top. */
class EyesInFluid1710Test {
    @Test
    void aLiquidEndsAtItsSurface() {
        assertTrue(Entity.mcc$eyesInFluid(64.4, 64, 0.5F));
        assertFalse(Entity.mcc$eyesInFluid(64.6, 64, 0.5F));
        assertTrue(Entity.mcc$eyesInFluid(64.99, 64, 1F));
        assertTrue(Entity.mcc$eyesInFluid(-3.6, -4, 0.5F));
    }

    @Test
    void aGasHangsFromTheTop() {
        assertTrue(Entity.mcc$eyesInFluid(64.8, 64, -0.25F));
        assertFalse(Entity.mcc$eyesInFluid(64.7, 64, -0.25F));
    }
}
