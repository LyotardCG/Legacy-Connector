package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** A legacy renderer's colour over its model, drawn with the overlay's white and the vertex colour. */
class LivingTintTest {
    /** What the texel becomes: times the vertex colour, then mixed toward white. */
    private static float drawn(float texel, float vertex, int white) {
        float w = white / 20.0F;
        return texel * vertex * (1.0F - w) + w;
    }

    @Test
    void aColourWithoutAlphaChangesNothing() {
        assertNull(LivingTint.of(0x00FFFFFF));
    }

    @Test
    void aFusingCreeperTurnsWhite() {
        LivingTint tint = LivingTint.of(51 << 24 | 0xFFFFFF);   // alpha 0.2, the brightest flash
        assertFalse(tint.coloured());
        assertEquals(0.5F * 0.8F + 0.2F, drawn(0.5F, tint.r(), tint.white()), 0.03F);
    }

    @Test
    void redTakesTheOtherChannelsAway() {
        LivingTint tint = LivingTint.of(0x80FF0000);
        assertEquals(0, tint.white());
        assertEquals(1.0F, tint.r(), 0.001F);
        assertEquals(0.5F, tint.g(), 0.01F);
        assertEquals(0.5F, tint.b(), 0.01F);
    }

    @Test
    void greyMixesEveryChannelAlike() {
        LivingTint tint = LivingTint.of(0x80808080);
        float wanted = 0.6F * 0.498F + 0.502F * 0.502F;
        assertEquals(wanted, drawn(0.6F, tint.r(), tint.white()), 0.03F);
        assertEquals(tint.r(), tint.b(), 0.0F);
    }

    @Test
    void blackOnlyDarkens() {
        LivingTint tint = LivingTint.of(0x80000000);
        assertEquals(0, tint.white());
        assertEquals(0.498F, tint.g(), 0.01F);
    }
}
