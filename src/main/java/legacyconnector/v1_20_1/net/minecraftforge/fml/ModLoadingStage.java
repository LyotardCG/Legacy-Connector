package legacyconnector.v1_20_1.net.minecraftforge.fml;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.neoforged.fml.DeferredWorkQueue;
import net.neoforged.fml.ModContainer;

/**
 * Forge 1.20.1's {@code ModLoadingStage} (NeoForge 1.21.1 reports loading issues without a stage); mods mostly pass it to {@link ModLoadingWarning}, some ask
 * the stage for its {@link #getDeferredWorkQueue() deferred work queue} (Xaero's maps enqueue their client setup there).
 */
public enum ModLoadingStage {
    ERROR, VALIDATE, CONSTRUCT, CREATE_REGISTRIES, LOAD_REGISTRIES, COMMON_SETUP, SIDED_SETUP, ENQUEUE_IMC, PROCESS_IMC, COMPLETE, GATHER, DONE;

    private final DeferredWorkQueue queue = new MainThreadQueue(name());

    /**
     * The 1.20.1 stage queue ran its work on the main thread after the parallel dispatch of that stage. NeoForge 1.21.1 has one queue per dispatch event that
     * is not reachable from here, so this queue hands the work to the game's main thread right away (APPROXIMATION: the order relative to the other mods'
     * setup handlers is not the stage's).
     */
    public DeferredWorkQueue getDeferredWorkQueue() {
        return queue;
    }

    private static final class MainThreadQueue extends DeferredWorkQueue {
        MainThreadQueue(String name) {
            super(name);
        }

        @Override
        public CompletableFuture<Void> enqueueWork(ModContainer owner, Runnable work) {
            return enqueueWork(owner, () -> {
                work.run();
                return null;
            });
        }

        @Override
        public <T> CompletableFuture<T> enqueueWork(ModContainer owner, Supplier<T> work) {
            CompletableFuture<T> result = new CompletableFuture<>();
            Runnable task = () -> {
                try {
                    result.complete(work.get());
                } catch (Throwable t) {
                    result.completeExceptionally(t);
                    org.apache.logging.log4j.LogManager.getLogger("legacyconnector").error("Deferred work of {} failed", owner == null ? "?" : owner.getModId(), t);
                }
            };
            if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) ClientHolder.execute(task);
            else task.run();
            return result;
        }
    }

    /** Client-only part, loaded only when the client dist asks for it. */
    private static final class ClientHolder {
        static void execute(Runnable task) {
            net.minecraft.client.Minecraft.getInstance().execute(task);
        }
    }
}
