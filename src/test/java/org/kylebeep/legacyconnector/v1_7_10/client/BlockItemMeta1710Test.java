package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks;
import org.junit.jupiter.api.Test;

class BlockItemMeta1710Test {
    /** RenderBlocks.renderBlockAsItem drew a piston with metadata 1: its head on top, whatever the damage of the stack. */
    @Test
    void aPistonItemFacesUp() {
        assertEquals(1, RenderBlocks.mcc$itemMeta(16, 0));
        assertEquals(1, RenderBlocks.mcc$itemMeta(16, 5));
    }

    @Test
    void everyOtherBlockKeepsItsOwnMetadata() {
        assertEquals(0, RenderBlocks.mcc$itemMeta(0, 0));
        assertEquals(7, RenderBlocks.mcc$itemMeta(31, 7));
    }
}
