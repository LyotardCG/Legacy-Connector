package org.kylepitcock.legacyconnector.v1_16_5.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testentries.OwnBgButton1165;
import testentries.OwnRowsList1165;

/**
 * 1.16's {@code renderList(...)} on a list class that does not declare it (a mod's own render, or {@code super.renderList} from its override) draws
 * Minecraft's rows. It must not dispatch virtually: the mod's override is reached through its 1.21.1 bridge, which would run it (and its super call) again.
 */
class GuiLists1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void renderListDrawsMinecraftsRowsNotTheModsBridge() {
        OwnRowsList1165 list = new OwnRowsList1165();
        GuiLists1165.renderRows(list, null, 0, 0, 0.0F);
        assertEquals(0, list.ownRows, "the mod's override (its bridge) must not run");
        assertTrue(list.rowWidthAsked > 0, "Minecraft's renderListItems ran (it asks the row width)");
    }

    @Test
    void aWidgetsOwnRenderBgIsCalledWhereOldWidgetsCalledIt() {
        OwnBgButton1165 button = new OwnBgButton1165.Plain();
        GuiLists1165.callRenderBg(button, new com.mojang.blaze3d.vertex.PoseStack(), null, 7, 3);
        assertEquals(1, button.backgrounds);
        assertEquals(7, button.lastMouseX);
        // a widget without the hook draws nothing extra
        GuiLists1165.callRenderBg(net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.empty(), b -> {}).build(),
                new com.mojang.blaze3d.vertex.PoseStack(), null, 0, 0);
    }

    @Test
    void theOldTooltipIsAskedOfAModsOwnClass() {
        OwnBgButton1165.Tipped tipped = new OwnBgButton1165.Tipped();
        assertEquals(tipped.lines, GuiLists1165.tooltip(tipped).orElseThrow());
        assertTrue(GuiLists1165.tooltip(new Object()).isEmpty());
        assertTrue(GuiLists1165.tooltip(null).isEmpty());
    }
}
