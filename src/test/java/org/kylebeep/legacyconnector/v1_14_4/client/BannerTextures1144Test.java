package org.kylebeep.legacyconnector.v1_14_4.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** One pixel of a banner layer over the ones below it: ABGR pixels, an ARGB dye. */
class BannerTextures1144Test {
    private static final int CLOTH = 0xFF808080, RED_DYE = 0xFFB02E26;

    @Test
    void aLayerIsDyedAndBlendedByItsAlpha() {
        assertEquals(CLOTH, BannerTextures1144.blended(CLOTH, 0x00FFFFFF, RED_DYE), "outside the pattern");
        assertEquals(0xFF262EB0, BannerTextures1144.blended(CLOTH, 0xFFFFFFFF, RED_DYE), "red stays red in ABGR");
        assertEquals(0xFF000000 | 0x52 << 16 | 0x56 << 8 | 0x98, BannerTextures1144.blended(CLOTH, 0x80FFFFFF, RED_DYE), "half of each");
        assertEquals(0xFF000000, BannerTextures1144.blended(CLOTH, 0xFF000000, RED_DYE), "the cloth's shading");
    }
}
