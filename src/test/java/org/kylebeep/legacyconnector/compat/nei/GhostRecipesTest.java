package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.OffsetPositioner;
import legacyconnector.v1_7_10.codechicken.nei.PositionedStack;
import legacyconnector.v1_7_10.codechicken.nei.api.DefaultOverlayRenderer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The ghost items of a recipe stand in the slots the mod named, and the recipe page keeps its own. */
class GhostRecipesTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void theOffsetMovesCopies() {
        var stick = new PositionedStack(ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK)), 25, 6);
        var ghosts = new DefaultOverlayRenderer(List.of(stick), new OffsetPositioner(5, 11));
        assertNotNull(GhostRecipes.at(ghosts, 30, 17));
        assertNull(GhostRecipes.at(ghosts, 25, 6));
        assertEquals(25, stick.relx);
    }
}
