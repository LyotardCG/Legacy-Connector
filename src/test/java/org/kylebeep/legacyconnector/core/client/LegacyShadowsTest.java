package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The modern shadow radius that stands for the shadowSize a legacy render event handler left on its renderer. */
class LegacyShadowsTest {
    @Test void theHandlersFactorScalesTheModernRadius() {
        assertEquals(1.5F, LegacyShadows.radius(0.5F, 0.5F, 1.5F));
        assertEquals(0.35F, LegacyShadows.radius(0.7F, 0.5F, 0.25F), 1e-6F);
        assertEquals(0.0F, LegacyShadows.radius(0.5F, 0.5F, 0.0F));
        assertEquals(0.0F, LegacyShadows.radius(0.5F, 0.5F, -1.0F));
    }

    @Test void anUntouchedSizeGivesTheOwnRadiusBack() {
        assertEquals(0.7F, LegacyShadows.radius(0.7F, 0.5F, 0.5F));
        assertEquals(0.7F, LegacyShadows.radius(0.7F, 0.0F, 0.0F));
    }

    @Test void aRendererWithoutAShadowOfItsOwnTakesTheSizeAsItIs() {
        assertEquals(0.4F, LegacyShadows.radius(0.7F, 0.0F, 0.4F));
    }
}
