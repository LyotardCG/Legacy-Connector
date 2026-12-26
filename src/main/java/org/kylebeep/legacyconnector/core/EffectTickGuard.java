package org.kylebeep.legacyconnector.core;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import org.kylebeep.legacyconnector.v1_20_1.migrate.SoftLinkException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * An effect ticks inside its entity's tick, so what it throws is a "Ticking entity" crash of the server, for a player as well, who cannot be taken out of the world
 * instead. Two failures of an old mod's effect are contained: a client class asked for on a dedicated server (the old loader's server refused it too), and a member
 * 1.21.1 lacks (a soft link). The rest of that tick is skipped, the effect stays. Every other exception is left to the game.
 */
public final class EffectTickGuard {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/EffectTickGuard");
    private static final Set<Object> LOGGED = ConcurrentHashMap.newKeySet();

    private EffectTickGuard() {}

    public static boolean contain(MobEffect effect, Throwable e) {
        if (!contained(e)) return false;
        if (LOGGED.add(effect.getClass())) {
            LOG.error("The effect {} could not finish its tick: it needs something a dedicated server or Minecraft 1.21.1 does not have. The server keeps running, "
                    + "that part of the effect is missing (logged once)", BuiltInRegistries.MOB_EFFECT.getKey(effect), e);
        }
        return true;
    }

    static boolean contained(Throwable e) {
        Throwable c = e;
        for (int i = 0; c != null && i < 16; i++, c = c.getCause()) {
            if (c instanceof SoftLinkException) return true;
            if (c.getMessage() != null && c.getMessage().contains("for invalid dist DEDICATED_SERVER")) return true;
        }
        return false;
    }
}
