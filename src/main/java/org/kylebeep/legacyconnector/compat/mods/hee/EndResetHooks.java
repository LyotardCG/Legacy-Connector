package org.kylebeep.legacyconnector.compat.mods.hee;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraftforge.common.DimensionManager;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.kylebeep.legacyconnector.core.LegacyConfig;
import org.kylebeep.legacyconnector.core.WorldStateReset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** MOD-SPECIFIC FIX (Hardcore Ender Expansion): called by the mod's classes as the loader's {@code HeeEndReset1710} changed them. */
public final class EndResetHooks {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Dimensions");
    private static final String OFF = "The End is not reset: legacy.unloadGameDimensions is off in config/legacyconnector.properties.";
    private static final String HELD = "An End reset begun with an older Legacy Connector never finished in this world. It stays stopped: the End must not be "
            + "deleted just because the world was opened. To reset the End, hold the temple ritual again.";
    private static Class<?> events;
    private static boolean held;

    static {
        WorldStateReset.onServerStopped(EndResetHooks::serverStopped);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (held && e.getEntity().hasPermissions(2)) e.getEntity().sendSystemMessage(Component.literal(HELD));
        });
    }

    private EndResetHooks() {}

    /** The class that holds the stage, from the mod's class that called a hook. */
    private static void events(Class<?> caller) {
        try {
            events = Class.forName("chylex.hee.mechanics.misc.TempleEvents", false, caller.getClassLoader());
        } catch (ClassNotFoundException e) {
            LOG.warn("The mod's End reset was not found", e);
        }
    }

    /** The stage after the players were sent out. Forge unloaded the world whatever chunks were kept loaded in it. */
    public static void unloadWorld(int id) {
        DimensionManager.mcc$unloadWorld(id, true);
    }

    /**
     * The mod keeps the stage of a reset in a static field, so leaving a singleplayer world within the seconds before the deletion made
     * the next opened world lose its End. The world the ritual was held in has it in its save and starts the reset again.
     */
    private static void serverStopped() {
        held = false;
        if (events == null) return;
        try {
            var instance = events.getDeclaredField("instance");
            var stage = events.getDeclaredField("stage");
            instance.setAccessible(true);
            stage.setAccessible(true);
            stage.set(instance.get(null), stage.getType().getEnumConstants()[0]);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("The mod's End reset could not be put back to its first stage", e);
        }
    }

    /** The item that calls the temple: its own text says that the server disabled it. */
    public static boolean callerEnabled(boolean mods) {
        if (mods && !LegacyConfig.unloadGameDimensions()) {
            LOG.info(OFF);
            return false;
        }
        return mods;
    }

    /** An egg placed on the temple's altar: whether nothing begins (nobody is in the temple, or the End may not be reset). */
    public static boolean noRitual(Set<?> inTemple) {
        if (inTemple.isEmpty() || LegacyConfig.unloadGameDimensions()) return inTemple.isEmpty();
        LOG.info(OFF);
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            for (var player : server.getPlayerList().getPlayers()) {
                if (player.level().dimension() == Level.END) player.sendSystemMessage(Component.literal(OFF));
            }
        }
        return true;
    }

    /** Beside the mod's own data: a reset begun by a build that can finish it. */
    private static Path marker() {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("legacyconnector_end_reset");
    }

    /** The ritual was held. */
    public static void started() {
        events(StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).getCallerClass());
        held = false;
        Path marker = marker();
        if (marker == null) return;
        try {
            Files.createDirectories(marker.getParent());
            if (!Files.exists(marker)) Files.createFile(marker);
        } catch (IOException e) {
            LOG.warn("The End reset is not continued if the world is left before it finishes", e);
        }
    }

    /** The mod reads its save: whether a reset it was in the middle of goes on. The mod's own mark stays in its save either way. */
    public static boolean resume(boolean begun) {
        Path marker = marker();
        if (!begun) {
            try {
                if (marker != null) Files.deleteIfExists(marker);
            } catch (IOException e) {
                LOG.debug("{} stays", marker, e);
            }
            return false;
        }
        if (!LegacyConfig.unloadGameDimensions()) {
            LOG.info(OFF);
            return false;
        }
        if (marker != null && Files.exists(marker)) {
            events(StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).getCallerClass());
            return true;
        }
        held = true;
        LOG.warn(HELD);
        return false;
    }
}
