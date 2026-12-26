package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * The place of a mod's data loader in a data load. 1.16 posted {@code AddReloadListenerEvent} with the load's own resource manager at hand, and a mod could
 * put its loader into the manager's {@code listeners} at a position: before the advancements (Abnormals Core, whose loader holds the changes it makes to them).
 * 1.21.1 runs a mod's loaders after the game's. The list 1.16's manager shows while the event is posted ({@link #listeners}) adds a loader through the event and
 * remembers which of the game's it was put before, and the load runs it there ({@code ReloadOrderMixin}).
 */
public final class ReloadOrder1165 {
    private static final Map<PreparableReloadListener, PreparableReloadListener> BEFORE = new com.google.common.collect.MapMaker().weakKeys().weakValues().makeMap();
    private static volatile AddReloadListenerEvent posting;

    private ReloadOrder1165() {}

    static void posting(AddReloadListenerEvent event) {
        posting = event;
    }

    /** 1.16's {@code listeners} of the manager of the data load whose event is being posted, or null when none is. */
    static List<PreparableReloadListener> listeners() {
        AddReloadListenerEvent event = posting;
        return event == null ? null : new Listeners(event);
    }

    /** The listeners of a load in the order to run them: the same list when no mod asked for a place. */
    public static List<PreparableReloadListener> order(List<PreparableReloadListener> listeners) {
        posting = null;
        if (BEFORE.isEmpty()) return listeners;
        List<PreparableReloadListener> out = new ArrayList<>(listeners);
        for (PreparableReloadListener l : listeners) {
            PreparableReloadListener game = BEFORE.get(l);
            if (game == null || at(out, game) < 0) continue;
            out.remove(at(out, l));
            out.add(at(out, game), l);
        }
        return out;
    }

    private static int at(List<PreparableReloadListener> list, PreparableReloadListener l) {
        for (int i = 0; i < list.size(); i++) if (list.get(i) == l) return i;
        return -1;
    }

    /** 1.16's six listeners in 1.16's order: tags, predicates, recipes, loot tables, advancements, functions (loot data is a registry now: listeners that do nothing). */
    private static final class Listeners extends ArrayList<PreparableReloadListener> {
        private final transient AddReloadListenerEvent event;
        private final transient List<PreparableReloadListener> games;

        Listeners(AddReloadListenerEvent event) {
            this.event = event;
            var r = event.getServerResources();
            games = r.listeners();
            PreparableReloadListener tags = games.stream().filter(net.minecraft.tags.TagManager.class::isInstance).findFirst().orElseGet(Listeners::nothing);
            for (PreparableReloadListener l : List.of(tags, nothing(), r.getRecipeManager(), nothing(), r.getAdvancements(), r.getFunctionLibrary())) super.add(size(), l);
        }

        private static PreparableReloadListener nothing() {
            return new PreparableReloadListener() {
                @Override
                public CompletableFuture<Void> reload(PreparationBarrier barrier, net.minecraft.server.packs.resources.ResourceManager resources,
                        net.minecraft.util.profiling.ProfilerFiller prepare, net.minecraft.util.profiling.ProfilerFiller apply,
                        java.util.concurrent.Executor background, java.util.concurrent.Executor game) {
                    return barrier.wait(net.minecraft.util.Unit.INSTANCE).thenRun(() -> {});
                }
            };
        }

        @Override
        public boolean add(PreparableReloadListener listener) {
            add(size(), listener);
            return true;
        }

        @Override
        public void add(int index, PreparableReloadListener listener) {
            PreparableReloadListener before = null;
            for (int i = index; i < size() && before == null; i++) if (at(games, get(i)) >= 0) before = get(i);
            super.add(Math.min(index, size()), listener);
            event.addListener(listener);
            // the event wraps what it is given
            List<PreparableReloadListener> added = event.getListeners();
            if (before != null && !added.isEmpty()) BEFORE.put(added.get(added.size() - 1), before);
        }
    }
}
