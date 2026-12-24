package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.entity.EntityDimensions;
import org.junit.jupiter.api.Test;

/** A legacy size write on a modern entity is the size the modern dimensions answer. */
class LegacyEntitySizesTest {
    private static final EntityDimensions PLAYER = EntityDimensions.scalable(0.6F, 1.8F).withEyeHeight(1.62F);
    private static final EntityDimensions CROUCHING = EntityDimensions.scalable(0.6F, 1.5F).withEyeHeight(1.27F);

    @Test
    void anAbsoluteOverrideWinsOverThePose() {
        // a 1.7.10 mod crawling: height 0.8 while the game would crouch the player
        EntityDimensions d = LegacyEntitySizes.answer(0.0F, 0.8F, 0.0F, true, CROUCHING, PLAYER, false);
        assertEquals(0.6F, d.width(), 1e-5);
        assertEquals(0.8F, d.height(), 1e-5);
        assertEquals(1.62F * 0.8F / 1.8F, d.eyeHeight(), 1e-5); // the standing eye, scaled with the height
        // the same in the standing pose
        assertEquals(0.8F, LegacyEntitySizes.answer(0.0F, 0.8F, 0.0F, true, PLAYER, PLAYER, true).height(), 1e-5);
    }

    @Test
    void anAbsoluteEyeStaysInsideTheBox() {
        EntityDimensions d = LegacyEntitySizes.answer(0.6F, 0.8F, 1.62F, true, PLAYER, PLAYER, true);
        assertEquals(0.8F, d.eyeHeight(), 1e-5);
        assertEquals(1.0F, LegacyEntitySizes.answer(0.0F, 0.0F, 1.0F, true, PLAYER, PLAYER, true).eyeHeight(), 1e-5);
    }

    @Test
    void aPoseRelativeOverrideScalesThePose() {
        // 1.12.2: a half-size player crouching is half the crouching size
        EntityDimensions d = LegacyEntitySizes.answer(0.3F, 0.9F, 0.0F, false, CROUCHING, PLAYER, false);
        assertEquals(0.3F, d.width(), 1e-5);
        assertEquals(0.75F, d.height(), 1e-5);
        assertEquals(1.27F * 0.5F, d.eyeHeight(), 1e-5);
    }
}
