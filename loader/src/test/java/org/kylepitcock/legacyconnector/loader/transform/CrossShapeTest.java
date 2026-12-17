package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;

/** Which method shapes of two versions count as the same one, and when a fill table applies. */
class CrossShapeTest {
    private static final String W = "Lnet/minecraft/world/World;", POS = "Lnet/minecraft/util/math/BlockPos;", PLAYER = "Lnet/minecraft/entity/player/EntityPlayer;";

    @Test
    void aPositionIsThreeInts() {
        assertTrue(CrossShape.fits("(" + W + POS + ")V", "(" + W + "III)V"));
        assertTrue(CrossShape.fits("(" + W + "III)V", "(" + W + POS + ")V"));
        assertFalse(CrossShape.fits("(" + W + POS + ")V", "(" + W + "II)V"));
    }

    @Test
    void theHandIsOptional() {
        assertTrue(CrossShape.fits("(" + PLAYER + "Lnet/minecraft/util/EnumHand;)V", "(" + PLAYER + ")V"));
        assertFalse(CrossShape.fits("(" + PLAYER + W + ")V", "(" + PLAYER + ")V"));
    }

    @Test
    void fillsApplyOnlyWithTheOtherVersionsMod() throws IOException {
        byte[] table = "api\t1.12.2\ta/Api\t1.7.10:a\nclass\ta/New\tlegacyconnector/x/New\n".getBytes(StandardCharsets.UTF_8);
        CrossFillTable on = CrossFillTable.forFamily(LegacyVersion.V1_12_2, Map.of("a/Api", LegacyVersion.V1_7_10), new ByteArrayInputStream(table));
        assertTrue("legacyconnector/x/New".equals(on.classFor("a/New")));
        assertTrue(CrossFillTable.forFamily(LegacyVersion.V1_12_2, Map.of("a/Api", LegacyVersion.V1_12_2), new ByteArrayInputStream(table)).isEmpty());
        assertTrue(CrossFillTable.forFamily(LegacyVersion.V1_7_10, Map.of("a/Api", LegacyVersion.V1_7_10), new ByteArrayInputStream(table)).isEmpty());
    }
}
