package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.authlib.GameProfile;
import java.lang.reflect.Field;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.telemetry.TelemetryEventSender;
import net.minecraft.client.telemetry.WorldSessionTelemetryManager;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.ServerLinks;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.scores.Scoreboard;

/**
 * The client's connection objects and server list as 1.16.5 mods use them (forward stage A1 rows of {@code forward/1.16.5/mc-calls.tsv}, section
 * "client connection"): the packet listeners a mod builds itself (a connection of its own, a dummy world for a menu preview), the disconnect
 * callback, the multiplayer server list and the status pinger. 1.20.2 split the login into a configuration phase whose result, a
 * {@link CommonListenerCookie}, the game listener is built from; the helpers make that cookie from what a 1.16.5 caller had.
 */
public final class ClientNet1165 {
    private ClientNet1165() {}

    // ------------------------------------------------------------------ packet listeners a mod builds itself

    /**
     * {@code new ClientPacketListener(minecraft, screen, connection, profile)}: 1.20.2 takes the configuration result instead. It carries the
     * registries (the open world's, or the vanilla ones when there is no world yet, as 1.16's built-in registries were), the vanilla features,
     * no telemetry and the screen to return to on disconnect, as 1.16.5's listener had.
     */
    public static ClientPacketListener clientPacketListener(Minecraft minecraft, Screen screen, Connection connection, GameProfile profile) {
        return new ClientPacketListener(minecraft, connection, cookie(minecraft, screen, profile));
    }

    static CommonListenerCookie cookie(Minecraft minecraft, Screen screen, GameProfile profile) {
        ClientPacketListener open = minecraft.getConnection();
        RegistryAccess.Frozen registries = open != null ? open.registryAccess() : offlineRegistries();
        WorldSessionTelemetryManager telemetry = new WorldSessionTelemetryManager(TelemetryEventSender.DISABLED, false, null, null);
        return new CommonListenerCookie(profile, telemetry, registries, FeatureFlags.DEFAULT_FLAGS, null, null, screen, Map.of(), null, false, Map.of(),
                ServerLinks.EMPTY);
    }

    private static RegistryAccess.Frozen offline;

    /**
     * The registries a world needs (damage types, dimension types, biomes...) when no server sent any: the built-in ones and the vanilla data
     * registries, as 1.16's {@code DynamicRegistries.builtin()} was.
     */
    public static synchronized RegistryAccess.Frozen offlineRegistries() {
        if (offline == null) {
            List<Registry<?>> all = new ArrayList<>();
            Set<ResourceKey<?>> seen = new HashSet<>();
            for (Registry<?> r : BuiltInRegistries.REGISTRY) {
                all.add(r);
                seen.add(r.key());
            }
            HolderLookup.Provider vanilla = VanillaRegistries.createLookup();
            vanilla.listRegistries().forEach(key -> {
                if (seen.add(key)) all.add(copy(vanilla.lookupOrThrow(key)));
            });
            offline = new RegistryAccess.ImmutableRegistryAccess(all).freeze();
        }
        return offline;
    }

    private static <T> Registry<T> copy(HolderLookup.RegistryLookup<T> lookup) {
        @SuppressWarnings("unchecked")
        ResourceKey<? extends Registry<T>> key = (ResourceKey<? extends Registry<T>>) (ResourceKey<?>) lookup.key();
        MappedRegistry<T> registry = new MappedRegistry<>(key, lookup.registryLifecycle());
        lookup.listElements().forEach(h -> registry.register(h.key(), h.value(), RegistrationInfo.BUILT_IN));
        return registry.freeze();
    }

    /**
     * {@code new ClientHandshakePacketListenerImpl(connection, minecraft, parent, updateStatus)}: 1.20 added the server entry, whether the world is
     * new, its load time and (1.20.5) the transfer state; 1.16.5's listener had none of them (a connection of the mod's own).
     */
    public static ClientHandshakePacketListenerImpl handshakeListener(Connection connection, Minecraft minecraft, Screen parent,
            Consumer<Component> updateStatus) {
        return new ClientHandshakePacketListenerImpl(connection, minecraft, null, parent, false, null, updateStatus, null);
    }

    /** {@code listener.onDisconnect(reason)}: 1.21 passes the details (the reason and an optional report). */
    public static void onDisconnect(ClientPacketListener listener, Component reason) {
        listener.onDisconnect(new DisconnectionDetails(reason));
    }

    private static volatile Field scoreboardField;
    private static volatile Field connectionField;

    /**
     * {@code level.setScoreboard(scoreboard)}: 1.16's client level held the scoreboard; 1.20.2 moved it to the connection (a final field, read by
     * {@code ClientLevel.getScoreboard()}). The level's connection gets the mod's scoreboard.
     */
    public static void setScoreboard(ClientLevel level, Scoreboard scoreboard) {
        if (level == null || scoreboard == null) return;
        try {
            Field c = connectionField;
            if (c == null) {
                c = ClientLevel.class.getDeclaredField("connection");
                c.setAccessible(true);
                connectionField = c;
            }
            Field f = scoreboardField;
            if (f == null) {
                f = ClientPacketListener.class.getDeclaredField("scoreboard");
                f.setAccessible(true);
                scoreboardField = f;
            }
            Object connection = c.get(level);
            if (connection != null) f.set(connection, scoreboard);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // the level keeps the connection's scoreboard
        }
    }

    // ------------------------------------------------------------------ server list

    /** {@code serverList.add(data)}: 1.19 added hidden entries (servers joined without being in the list); 1.16's were all shown. */
    public static void addServer(ServerList list, ServerData data) {
        list.add(data, false);
    }

    /**
     * {@code pinger.pingServer(data, onChange)}: 1.20.3 added a ping-finished hook beside the list update (1.16's one callback, run when the
     * server's icon changed).
     */
    public static void pingServer(ServerStatusPinger pinger, ServerData data, Runnable onChange) throws UnknownHostException {
        pinger.pingServer(data, onChange, () -> {});
    }
}
