package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.21.1's arrow hands the stored colour to its particles, alpha included: the hooked old method's number has none. */
class LegacyPotionColorTest {
    @Test
    void theHookedColourIsOpaque() throws Exception {
        GameForTests.boot();
        var hooked = LegacyPotionUtils.class.getDeclaredField("hookedColor");
        hooked.setAccessible(true);
        Object before = hooked.get(null);
        hooked.set(null, true);
        try {
            PotionContents swift = new PotionContents(Potions.SWIFTNESS);
            assertEquals(swift.getColor(), LegacyPotionUtils.legacyColor(swift, 1));
            assertEquals(255, LegacyPotionUtils.legacyColor(PotionContents.EMPTY, 1) >>> 24);
        } finally {
            hooked.set(null, before);
        }
    }
}
