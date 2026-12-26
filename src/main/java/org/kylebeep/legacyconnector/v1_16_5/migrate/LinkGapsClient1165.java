package org.kylebeep.legacyconnector.v1_16_5.migrate;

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

    /** {@code options.getModelParts()} (until 1.16.5): the parts of the skin that are shown. */
    public static java.util.Set<net.minecraft.world.entity.player.PlayerModelPart> modelParts(net.minecraft.client.Options options) {
        java.util.Set<net.minecraft.world.entity.player.PlayerModelPart> out = java.util.EnumSet.noneOf(net.minecraft.world.entity.player.PlayerModelPart.class);
        for (net.minecraft.world.entity.player.PlayerModelPart part : net.minecraft.world.entity.player.PlayerModelPart.values()) {
            if (options.isModelPartEnabled(part)) out.add(part);
        }
        return out;
    }

    /** {@code new User(name, uuid, token, type)}: later versions take a parsed id, the two Xbox ids and the type itself. */
    public static net.minecraft.client.User user(String name, String uuid, String token, String type) {
        net.minecraft.client.User.Type parsed = net.minecraft.client.User.Type.byName(type);
        return new net.minecraft.client.User(name, org.kylebeep.legacyconnector.v1_19_2.migrate.GuiGaps1192.userUuid(uuid), token, java.util.Optional.empty(),
                java.util.Optional.empty(), parsed == null ? net.minecraft.client.User.Type.LEGACY : parsed);
    }
}
