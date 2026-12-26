package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.ItemDisplayContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** GL_CULL_FACE as 1.7.10 had it when an item renderer started: off only around a living entity, and there on for a block of render pass 1. */
class ItemCullingTest {
    @BeforeAll
    static void game() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void onlyHeldAndWornItemsAreDrawnFromBothSides() {
        for (ItemDisplayContext c : ItemDisplayContext.values()) {
            boolean onEntity = c == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || c == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                    || c == ItemDisplayContext.HEAD;
            if (c != ItemDisplayContext.NONE) assertEquals(!onEntity, LegacyItemRenderer.culls(c, 0, false), c.name());
            assertTrue(LegacyItemRenderer.culls(c, 1, false), c.name());
        }
    }

    @Test
    void anItemLegacyCodeDrawsItselfKeepsTheCallersState() {
        assertFalse(LegacyItemRenderer.culls(ItemDisplayContext.NONE, 0, false));
        assertTrue(LegacyItemRenderer.culls(ItemDisplayContext.NONE, 0, true));
    }
}
