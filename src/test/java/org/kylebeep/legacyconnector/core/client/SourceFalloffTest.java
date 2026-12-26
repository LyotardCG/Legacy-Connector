package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The loudness of the old sound library's sources over distance. */
class SourceFalloffTest {
    @Test
    void linearFadesEveryFileToNothingAtItsRange() {
        for (boolean mono : new boolean[] {true, false}) {
            assertEquals(1.0F, SourceFalloff.gain(SourceFalloff.LINEAR, 16.0F, 0.0D, mono));
            assertEquals(0.75F, SourceFalloff.gain(SourceFalloff.LINEAR, 16.0F, 4.0D, mono), 1e-6F);
            assertEquals(0.5F, SourceFalloff.gain(SourceFalloff.LINEAR, 16.0F, 8.0D, mono), 1e-6F);
            assertEquals(0.0F, SourceFalloff.gain(SourceFalloff.LINEAR, 16.0F, 16.0D, mono));
            assertEquals(0.0F, SourceFalloff.gain(SourceFalloff.LINEAR, 16.0F, 500.0D, mono));
        }
        assertEquals(0.0F, SourceFalloff.gain(SourceFalloff.LINEAR, 0.0F, 1.0D, true), "no range at all");
    }

    /** OpenAL's inverse distance: 1 / (1 + factor * (distance - 1)), for mono files only. */
    @Test
    void rollOffIsOpenAlsAndLeavesStereoAlone() {
        assertEquals(1.0F, SourceFalloff.gain(SourceFalloff.ROLLOFF, 0.5F, 0.3D, true));
        assertEquals(0.5F, SourceFalloff.gain(SourceFalloff.ROLLOFF, 0.5F, 3.0D, true), 1e-6F);
        assertEquals(0.2F, SourceFalloff.gain(SourceFalloff.ROLLOFF, 0.5F, 9.0D, true), 1e-6F);
        assertEquals(1.0F, SourceFalloff.gain(SourceFalloff.ROLLOFF, 0.0F, 500.0D, true));
        assertEquals(1.0F, SourceFalloff.gain(SourceFalloff.ROLLOFF, 0.5F, 500.0D, false));
    }

    @Test
    void withoutAttenuationNothingFades() {
        assertEquals(1.0F, SourceFalloff.gain(0, 16.0F, 500.0D, true));
    }
}
