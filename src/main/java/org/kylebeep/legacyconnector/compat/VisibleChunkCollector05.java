package org.kylebeep.legacyconnector.compat;

import java.util.Map;

/**
 * Sodium 0.5's {@code VisibleChunkCollector}, for 1.20.1 mods that collect sections of their own: 0.8's section collector with the old constructor and
 * calls ({@link SodiumSectionLists}). Calls that name a Sodium class reach the static methods through {@code forward/1.20.1/lib-calls.tsv}.
 */
public final class VisibleChunkCollector05 {
    private final Object collector;

    public VisibleChunkCollector05(int frame) {
        collector = SodiumSectionLists.collector(frame);
    }

    public static void visit(VisibleChunkCollector05 self, Object section, boolean visible) {
        SodiumSectionLists.visit(self.collector, section, visible);
    }

    public static Object createRenderLists(VisibleChunkCollector05 self) {
        return SodiumSectionLists.lists(self.collector);
    }

    /** The sections to build by queue: 0.8 keys them by {@code TaskQueueType}, as the manager's own map they are added to. */
    public Map<?, ?> getRebuildLists() {
        return SodiumSectionLists.tasks(collector);
    }
}
