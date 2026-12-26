package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.client.renderer.BiomeColors;
import org.junit.jupiter.api.Test;

/** {@code ClientLevel.getBlockTint} looks the resolver up in a map that holds the game's own three and fails for another one: the colour of a grass block asked of the client's world. */
class BlockAccessViewTintTest {
    @Test
    void theClientAsksWithTheResolversItsLevelHasCachesFor() {
        assertSame(BiomeColors.GRASS_COLOR_RESOLVER, BlockAccessView.resolver(0, true));
        assertSame(BiomeColors.FOLIAGE_COLOR_RESOLVER, BlockAccessView.resolver(1, true));
    }

    @Test
    void aServerDoesNotNeedTheClientsClass() {
        assertNotSame(BiomeColors.GRASS_COLOR_RESOLVER, BlockAccessView.resolver(0, false));
        assertNotSame(BiomeColors.FOLIAGE_COLOR_RESOLVER, BlockAccessView.resolver(1, false));
    }
}
