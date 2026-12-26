package legacyconnector.vb1_7_3.net.minecraft.client.render.block.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The board's direction for a sign a mod draws through the renderer map. */
class SignTurnB173Test {
    @Test void standingInSixteenthsAndHangingBySide() {
        assertEquals(0, SignBlockEntityRenderer.turn(true, 0));
        assertEquals(22.5F, SignBlockEntityRenderer.turn(true, 1));
        assertEquals(337.5F, SignBlockEntityRenderer.turn(true, 15));
        assertEquals(180, SignBlockEntityRenderer.turn(false, 2));
        assertEquals(0, SignBlockEntityRenderer.turn(false, 3));
        assertEquals(90, SignBlockEntityRenderer.turn(false, 4));
        assertEquals(-90, SignBlockEntityRenderer.turn(false, 5));
    }
}
