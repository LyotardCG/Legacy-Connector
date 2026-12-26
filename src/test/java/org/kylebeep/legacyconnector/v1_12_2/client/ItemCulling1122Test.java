package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** GL_CULL_FACE as 1.12.2 had it when an item's own renderer started: off only around a living entity. */
class ItemCulling1122Test {
    @BeforeAll
    static void game() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static boolean cullOf(ItemDisplayContext context, boolean outer) {
        MultiBufferSource none = type -> {
            throw new AssertionError("nothing is drawn");
        };
        RenderContext.beginWorld(new PoseStack(), none, 0xF000F0, 0);
        try {
            LegacyItemStackRenderer1122.startState(context, outer);
            return RenderContext.cull();
        } finally {
            RenderContext.end();
        }
    }

    @Test
    void onlyHeldAndWornItemsAreDrawnFromBothSides() {
        for (ItemDisplayContext c : ItemDisplayContext.values()) {
            if (c == ItemDisplayContext.NONE) continue;
            boolean onEntity = c == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || c == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                    || c == ItemDisplayContext.HEAD;
            assertEquals(!onEntity, cullOf(c, false), c.name());
            assertEquals(!onEntity, cullOf(c, true), c.name());
        }
    }

    @Test
    void anItemLegacyCodeDrawsItselfKeepsTheCallersState() {
        assertFalse(cullOf(ItemDisplayContext.NONE, false));
        assertTrue(cullOf(ItemDisplayContext.NONE, true));
    }
}
