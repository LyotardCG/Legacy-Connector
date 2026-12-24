package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylepitcock.legacyconnector.mixinplugin.LegacyMixinPlugin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 1.20.1's per-section block entity step, {@code RebuildTask.handleBlockEntity(results, blockEntity)}, for a section mesher that collects the block
 * entities of a section itself instead of through the vanilla task. Legacy mixins hook that step to take a block entity over (a renderer that draws
 * it by instancing cancels it, and the block entity's own renderer then draws nothing, so a mesher that skipped the step would show neither).
 * The layer puts the step back on the task ({@code RebuildTaskLegacy1201Mixin}, E row); its body reads no state of the task, so a task object made
 * without its constructor runs it, with the legacy hooks, for such a mesher.
 *
 * <p>Answers true (keep the block entity) unless a legacy mixin applied to the task and a hook cancelled the step.
 */
public final class LegacyChunkBlockEntities {
    /** The put-back step on the task (implemented by {@code RebuildTaskLegacy1201Mixin}). */
    public interface Step {
        /** Runs the 1.20.1 step for this block entity; false when a hook cancelled it (the block entity was taken over). */
        boolean legacyconnector$runsBlockEntityStep(BlockEntity blockEntity);
    }

    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector");
    private static final String TASK = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$RebuildTask";
    private static volatile Step step;
    private static volatile boolean looked;

    private LegacyChunkBlockEntities() {}

    /** Whether the section mesher keeps the block entity in its list (see the class comment). */
    public static boolean keep(BlockEntity blockEntity) {
        if (blockEntity == null || !Boolean.getBoolean(LegacyMixinPlugin.LEGACY_REBUILD_TASK)) return true;
        Step s = step();
        if (s == null) return true;
        try {
            return s.legacyconnector$runsBlockEntityStep(blockEntity);
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("legacy block entity step failed for {}: {}", blockEntity.getType(), e.toString());
            return true;
        }
    }

    private static Step step() {
        if (looked) return step;
        synchronized (LegacyChunkBlockEntities.class) {
            if (looked) return step;
            try {
                java.lang.reflect.Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
                f.setAccessible(true);
                Object task = ((sun.misc.Unsafe) f.get(null)).allocateInstance(Class.forName(TASK));
                if (task instanceof Step s) step = s;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                LOG.warn("legacy block entity step not available for this section mesher ({}); block entities are kept as it collects them", e.toString());
            }
            looked = true;
            return step;
        }
    }
}
