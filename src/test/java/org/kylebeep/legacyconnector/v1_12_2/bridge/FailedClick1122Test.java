package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.InteractionResult;
import org.junit.jupiter.api.Test;

/** The 1.12.2 client went on to onItemRightClick after onItemUse answered FAIL; the answer of a modern item still ends the click. */
class FailedClick1122Test {
    @Test void aLegacyFailGoesOn() {
        FailedClick1122.begin();
        assertSame(InteractionResult.FAIL, FailedClick1122.answered(InteractionResult.FAIL, true));
        assertSame(InteractionResult.PASS, FailedClick1122.forClick(InteractionResult.FAIL));
        assertSame(InteractionResult.FAIL, FailedClick1122.forClick(InteractionResult.FAIL));
    }

    @Test void aModernFailAndALegacySuccessStay() {
        FailedClick1122.begin();
        assertSame(InteractionResult.FAIL, FailedClick1122.forClick(InteractionResult.FAIL));
        FailedClick1122.answered(InteractionResult.SUCCESS, true);
        assertSame(InteractionResult.SUCCESS, FailedClick1122.forClick(InteractionResult.SUCCESS));
        FailedClick1122.answered(InteractionResult.FAIL, false);
        assertSame(InteractionResult.FAIL, FailedClick1122.forClick(InteractionResult.FAIL));
    }
}
