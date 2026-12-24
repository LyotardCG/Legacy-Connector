package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The run-time half of the loader's shape guard ({@code loader/transform/ShapeGuard1201}): a translated block's shape method threw. Asked without a
 * real level (an empty getter, or no block entity at the position of a block that has one: a culling cache built for every state when the renderer
 * loads asks that way), the block answers what an unloaded block gives (a full block; no interaction shape), and that is logged once per block class.
 * Asked in a real level, the exception is the block's own and goes on as it was.
 */
public final class ShapeGuard1201 {
    private ShapeGuard1201() {}

    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Shapes");
    private static final Set<Class<?>> REPORTED = ConcurrentHashMap.newKeySet();

    /** Called from the wrapped shape method with the exception its body threw; rethrows it unless the getter has no real level. */
    public static VoxelShape fallback(Throwable thrown, Object block, BlockState state, BlockGetter getter, BlockPos pos, String method) {
        if (!noRealLevel(block, getter, pos)) throw ShapeGuard1201.<RuntimeException>sneaky(thrown);
        if (REPORTED.add(block.getClass())) {
            LOG.warn("Legacy Connector: {}.{} failed when asked without a level ({}); it answers an unloaded block's shape there (reported once)",
                    block.getClass().getName(), method, thrown.toString());
        }
        return "getInteractionShape".equals(method) ? Shapes.empty() : Shapes.block();
    }

    /** No real level: an empty getter, or no block entity at the position of a block that keeps one. */
    static boolean noRealLevel(Object block, BlockGetter getter, BlockPos pos) {
        if (getter == null || getter instanceof EmptyBlockGetter) return true;
        if (!(block instanceof EntityBlock) || pos == null) return false;
        try {
            return getter.getBlockEntity(pos) == null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> T sneaky(Throwable t) throws T {
        throw (T) t;
    }
}
