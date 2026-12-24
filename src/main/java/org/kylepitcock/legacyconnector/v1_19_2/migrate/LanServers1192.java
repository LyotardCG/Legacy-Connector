package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.google.common.collect.MapMaker;
import java.util.List;
import java.util.Map;
import net.minecraft.client.server.LanServer;
import net.minecraft.client.server.LanServerDetection;

/**
 * The LAN server list of Minecraft 1.19.2 and older ({@code forward/1.19.2/mc-calls.tsv}, stage C): {@code isDirty()}, {@code getServers()} and
 * {@code markClean()}. 1.20 folded the three into {@code takeDirtyServers()}, which answers the servers once after a change and null otherwise,
 * so the old pattern ({@code if (list.isDirty()) { show(list.getServers()); list.markClean(); }}) is kept here per list: the servers last taken
 * and whether they changed since the mod marked them clean.
 */
public final class LanServers1192 {
    private LanServers1192() {}

    private static final class State {
        List<LanServer> servers = List.of();
        boolean dirty;
    }

    private static final Map<LanServerDetection.LanServerList, State> STATES = new MapMaker().weakKeys().makeMap();

    private static State poll(LanServerDetection.LanServerList list) {
        State s = STATES.computeIfAbsent(list, l -> new State());
        List<LanServer> fresh = list.takeDirtyServers();
        if (fresh != null) {
            synchronized (s) {
                s.servers = fresh;
                s.dirty = true;
            }
        }
        return s;
    }

    /** {@code list.isDirty()}: a server was found or updated since the last {@link #markClean}. */
    public static boolean isDirty(LanServerDetection.LanServerList list) {
        State s = poll(list);
        synchronized (s) {
            return s.dirty;
        }
    }

    /** {@code list.getServers()} (the stage's member table renamed it {@code takeDirtyServers}): every server found, never null. */
    public static List<LanServer> getServers(LanServerDetection.LanServerList list) {
        State s = poll(list);
        synchronized (s) {
            return s.servers;
        }
    }

    /** {@code list.markClean()}: does not take a newer change (that one stays dirty, as with the old list). */
    public static void markClean(LanServerDetection.LanServerList list) {
        State s = STATES.computeIfAbsent(list, l -> new State());
        synchronized (s) {
            s.dirty = false;
        }
    }
}
