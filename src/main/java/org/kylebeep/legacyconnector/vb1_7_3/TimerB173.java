package org.kylebeep.legacyconnector.vb1_7_3;

import java.lang.reflect.Field;
import legacyconnector.vb1_7_3.net.minecraft.client.Minecraft;
import legacyconnector.vb1_7_3.net.minecraft.client.util.Timer;

/**
 * A mod that replaces the client's private timer changes how fast its game runs. Beta's client ran the single-player world itself, so there
 * everything went faster or slower: the native tick rate, which the server owns and its clients follow. On a server Beta's timer was the
 * client's alone and the world went on at 20 ticks; one player must not change it for everybody, so nothing happens there.
 */
public final class TimerB173 {
    /** The last timer a mod set, null while the client has its own. */
    private static volatile Timer current;

    private TimerB173() {}

    /** Called after {@code ModLoader.setPrivateValue} wrote a field. */
    public static void afterWrite(Field field, Object instance, Object value) {
        if (!(instance instanceof Minecraft) || !(value instanceof Timer timer) || !field.getName().equals("timer")) return;
        current = timer;
        apply(net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer());
    }

    /** The mod's timer stays the client's: it counts for every world opened after it. */
    public static void install() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent event) -> apply(event.getServer()));
    }

    private static void apply(net.minecraft.server.MinecraftServer server) {
        Timer timer = current;
        if (timer == null || server == null || !alone(server.isSingleplayer(), server.isPublished())) return;
        float rate = rate(timer);
        server.execute(() -> {
            var ticks = server.tickRateManager();
            if (ticks.tickrate() != rate) ticks.setTickRate(rate);
        });
    }

    /** A single-player world that is not open to others. (One opened while a mod's timer counts keeps the rate it has.) */
    static boolean alone(boolean singlePlayer, boolean published) {
        return singlePlayer && !published;
    }

    /** The ticks per second asked for, at least the one tick the game's own command allows and at most Beta's ten ticks a frame at 60 frames. */
    static float rate(Timer timer) {
        float rate = timer.tps * timer.tpsScale;
        return Float.isFinite(rate) ? Math.max(1, Math.min(600, rate)) : 20;
    }
}
