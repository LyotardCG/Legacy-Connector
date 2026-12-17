package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.Target;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/**
 * Node evaluator members 1.20.1 had and 1.21.1 reshaped (rows in {@code mc-calls.tsv}, {@code mc-bridges.tsv}, {@code mc-overrides.tsv}): mods that subclass
 * {@code WalkNodeEvaluator} for big or special mobs call them on {@code this}. The protected members used here are reached through method handles (the evaluator subclasses override them, so the access transformer cannot open them).
 */
public final class PathfinderCompat1201 {
    private PathfinderCompat1201() {}

    private static final java.lang.invoke.MethodHandle CACHED;
    private static final java.lang.invoke.MethodHandle DIAGONAL_ONE;
    private static final java.lang.invoke.MethodHandle DIAGONAL_THREE;

    static {
        try {
            var lookup = java.lang.invoke.MethodHandles.privateLookupIn(WalkNodeEvaluator.class, java.lang.invoke.MethodHandles.lookup());
            CACHED = lookup.findVirtual(WalkNodeEvaluator.class, "getCachedPathType", java.lang.invoke.MethodType.methodType(PathType.class, int.class, int.class, int.class));
            DIAGONAL_ONE = lookup.findVirtual(WalkNodeEvaluator.class, "isDiagonalValid", java.lang.invoke.MethodType.methodType(boolean.class, Node.class));
            DIAGONAL_THREE = lookup.findVirtual(WalkNodeEvaluator.class, "isDiagonalValid",
                    java.lang.invoke.MethodType.methodType(boolean.class, Node.class, Node.class, Node.class));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** {@code getCachedBlockType(mob, x, y, z)}: the per-pathfind cached path type of a block; 1.21.1 keeps the mob in the evaluator. */
    public static PathType cachedBlockType(WalkNodeEvaluator evaluator, Mob mob, int x, int y, int z) {
        try {
            return (PathType) CACHED.invokeExact(evaluator, x, y, z);
        } catch (Throwable t) {
            throw sneaky(t);
        }
    }

    /**
     * 1.20.1's {@code isDiagonalValid(root, xNode, zNode, diagonal)}: 1.21.1 split it into the three-node check (heights, doors, fences) and the single-node
     * check of the diagonal neighbour.
     */
    public static boolean isDiagonalValid(WalkNodeEvaluator evaluator, Node root, Node xNode, Node zNode, Node diagonal) {
        try {
            return (boolean) DIAGONAL_ONE.invokeExact(evaluator, diagonal) && (boolean) DIAGONAL_THREE.invokeExact(evaluator, root, xNode, zNode);
        } catch (Throwable t) {
            throw sneaky(t);
        }
    }

    /** {@code getTargetFromNode(node)}: a pathfinding target for a node. */
    public static Target targetFromNode(net.minecraft.world.level.pathfinder.NodeEvaluator evaluator, Node node) {
        return new Target(node);
    }

    /** The block getter of a pathfinding context, for the old {@code getBlockPathType(getter, x, y, z, ...)} argument. */
    public static BlockGetter level(PathfindingContext context) {
        return context.level();
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> RuntimeException sneaky(Throwable t) throws T {
        throw (T) t;
    }
}
