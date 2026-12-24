package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Client-only members of 1.16.5 the 1.21.1 game dropped or changed (the client half of {@link LinkGaps1165}; forward/1.16.5/mc-calls.tsv). */
public final class LinkGapsClient1165 {
    private LinkGapsClient1165() {}

    /** Forge 36's {@code GuiScreenEvent.InitGuiEvent.Post.removeWidget(widget)}: NeoForge takes any listener. */
    public static void removeListener(ScreenEvent.Init.Post event, AbstractWidget widget) {
        event.removeListener(widget);
    }

    /**
     * {@code new ConnectScreen(parent, minecraft, serverData)}: 1.16 connected from the constructor; 1.20 made it {@code startConnecting}, which opens
     * the screen itself. Returns that screen, so the mod's following {@code setScreen} shows it again.
     */
    public static ConnectScreen connectScreen(Screen parent, Minecraft minecraft, ServerData server) {
        ConnectScreen.startConnecting(parent, minecraft, ServerAddress.parseString(server.ip), server, false, null);
        return minecraft.screen instanceof ConnectScreen c ? c : null;
    }
}
