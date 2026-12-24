package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.junit.jupiter.api.Test;

/** Without a client the redirected call registers at once, on the manager's own (possibly overridden) method. */
class ReloadListeners1201Test {
    @Test
    void registersDirectlyWithoutAClient() {
        List<PreparableReloadListener> seen = new ArrayList<>();
        ReloadableResourceManager manager = new ReloadableResourceManager(PackType.CLIENT_RESOURCES) {
            @Override
            public void registerReloadListener(PreparableReloadListener listener) {
                seen.add(listener);
            }
        };
        PreparableReloadListener listener = new PreparableReloadListener() {
            @Override
            public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager resources, ProfilerFiller prepare, ProfilerFiller apply,
                    Executor background, Executor game) {
                return barrier.wait(null);
            }
        };
        ReloadListeners1201.register(manager, listener);
        assertEquals(List.of(listener), seen);
    }
}
