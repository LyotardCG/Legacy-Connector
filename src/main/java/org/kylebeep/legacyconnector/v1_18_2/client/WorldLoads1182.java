package org.kylebeep.legacyconnector.v1_18_2.client;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * 1.18.2's {@code Minecraft.doLoadLevel(levelId, dataPacks, worldData, safeMode, dialog, creating)}, which every opened and every created world passed
 * before anything of it was read, so that a mod can stop it there and start it again later. 1.21.1 opens and creates worlds in {@code WorldOpenFlows}
 * and {@code CreateWorldScreen}: these ask the method on their way in ({@link #pass}); a call a mod makes itself takes the stopped way again
 * ({@link #body}).
 *
 * <p>Differences: the two functions that made the data pack settings and the world data have no counterpart, a hook can hand them on but not call
 * them. 1.21.1 chooses safe mode itself, from what failed to load. The question about a new world's experimental settings is asked before the method,
 * 1.18.2 asked it after it.
 */
public final class WorldLoads1182 {
    /** What the layer's mixin gives {@code Minecraft}. */
    public interface Host {
        WorldLoads1182 legacyconnector$worldLoads();

        /** Calls {@code doLoadLevel} with the hooks of the mods. */
        void legacyconnector$doLoadLevel(String levelId, Function<?, ?> dataPacks, Function<?, ?> worldData, boolean safeMode, ExperimentalDialogType1182 dialog,
                boolean creating);
    }

    private static final Function<Object, Object> GONE = access -> {
        throw new UnsupportedOperationException("Minecraft 1.21.1 reads the data packs and the data of a world itself: doLoadLevel's functions can only be handed on");
    };

    private boolean passing, passed, resuming;
    private ExperimentalDialogType1182 dialog = ExperimentalDialogType1182.BACKUP;
    private String stopped;
    private boolean stoppedCreating;
    private Consumer<Boolean> again;

    /**
     * Asks {@code doLoadLevel}; false when a hook stopped it. {@code again} then takes the same way once more when the mod calls the method, with whether
     * the question about experimental settings is asked.
     */
    public boolean pass(Host host, String levelId, boolean creating, Consumer<Boolean> again) {
        dialog = creating ? ExperimentalDialogType1182.CREATE : ExperimentalDialogType1182.BACKUP;
        if (resuming) {   // the mod's own call has passed the hooks
            resuming = false;
            return true;
        }
        passing = true;
        passed = false;
        try {
            host.legacyconnector$doLoadLevel(levelId, GONE, GONE, false, dialog, creating);
        } finally {
            passing = false;
        }
        stopped = passed ? null : levelId;
        stoppedCreating = creating;
        this.again = passed ? null : again;
        return passed;
    }

    /** Whether the hooks left the question about experimental settings on, for the way {@link #pass} let through. */
    public boolean asks() {
        return dialog != ExperimentalDialogType1182.NONE;
    }

    /** The body of {@code doLoadLevel}: {@code open} opens a saved world no hook stopped before, with whether the question is asked. */
    public void body(String levelId, ExperimentalDialogType1182 dialog, boolean creating, Consumer<Boolean> open) {
        if (passing) {
            passed = true;
            this.dialog = dialog;
            return;
        }
        Consumer<Boolean> way = levelId.equals(stopped) && creating == stoppedCreating ? again : null;
        if (way == null && creating) throw new UnsupportedOperationException("doLoadLevel can only create the world whose creation it stopped, not " + levelId);
        stopped = null;
        again = null;
        resuming = way != null;
        try {
            (way == null ? open : way).accept(dialog != ExperimentalDialogType1182.NONE);
        } finally {
            resuming = false;
        }
    }
}
