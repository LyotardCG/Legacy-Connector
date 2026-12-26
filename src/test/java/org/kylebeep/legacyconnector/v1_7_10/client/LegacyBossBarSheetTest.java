package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/** The rows 1.20.1's BossHealthOverlay blitted: colour * 10 (progress + 5), overlays from 80. */
class LegacyBossBarSheetTest {
    @Test
    void theBarsSitWhereTheOldOverlayReadThem() {
        var layout = LegacyBossBarSheet.layout();
        assertEquals(22, layout.size());
        assertEquals(0, layout.get("boss_bar/pink_background"));
        assertEquals(65, layout.get("boss_bar/white_progress"));
        assertEquals(80, layout.get("boss_bar/notched_6_background"));
        assertEquals(115, layout.get("boss_bar/notched_20_progress"));
        for (String sprite : layout.keySet()) {
            assertNotNull(LegacyBossBarSheet.class.getResource("/assets/minecraft/textures/gui/sprites/" + sprite + ".png"), sprite);
        }
    }
}
