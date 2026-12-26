package org.kylebeep.legacyconnector.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.server.MinecraftServer;

/**
 * Told by {@code GameRuleCommandChangeMixin} when {@code /gamerule} has set a rule (NeoForge has no event for it). Holds no legacy types, so the mixin
 * reads it whatever versions are loaded.
 */
public final class GameRuleChanges {
    private static final List<BiConsumer<MinecraftServer, String>> LISTENERS = new CopyOnWriteArrayList<>();

    private GameRuleChanges() {}

    /** A version's event bridge: gets the server and the name of the rule. */
    public static void add(BiConsumer<MinecraftServer, String> listener) {
        LISTENERS.add(listener);
    }

    public static void changed(MinecraftServer server, String rule) {
        for (var listener : LISTENERS) listener.accept(server, rule);
    }
}
