package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.List;

/**
 * Game fields older versions had whose job 1.21.1 does by itself, so a read answers the neutral value and a write changes nothing. Reached by direct
 * access ({@code $get$}/{@code $set$} rows of {@code mc-calls.tsv}) and by reflection ({@link FieldAccessRows1201}).
 */
public final class RemovedFields1201 {
    private RemovedFields1201() {}

    /**
     * 1.16's {@code Entity.forceChunkAddition}: set after moving an entity by hand so that the next tick moved it to the chunk of its new position
     * (Blue Skies' bosses after a teleport). 1.21.1's entity sections follow every position change themselves ({@code EntityInLevelCallback.onMove}),
     * so nothing is left to force: false, and a write has nothing to do.
     */
    public static boolean forceChunkAddition(net.minecraft.world.entity.Entity entity) {
        return false;
    }

    public static void setForceChunkAddition(net.minecraft.world.entity.Entity entity, boolean force) {
    }

    /**
     * 1.16's {@code SimpleReloadableResourceManager.recentlyRegistered}: listeners registered since the last reload, run by the next one before it
     * ran all of them. A 1.21.1 reload runs every listener of the manager ({@code listeners}) each time, so a listener a mod puts in its list is
     * already run; the old list is answered as a fresh one whose additions change nothing.
     */
    public static List<Object> recentlyRegistered(net.minecraft.server.packs.resources.ReloadableResourceManager manager) {
        return new ArrayList<>() {
            /** At a position among 1.16's own listeners, which are not in here. */
            @Override
            public void add(int index, Object listener) {
                super.add(Math.min(index, size()), listener);
            }
        };
    }
}
