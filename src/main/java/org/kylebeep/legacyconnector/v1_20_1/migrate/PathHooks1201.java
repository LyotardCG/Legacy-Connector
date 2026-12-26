package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** The path type cache of 1.20.1's node evaluators for mods' mixins. */
public final class PathHooks1201 {
    private PathHooks1201() {
    }

    /** Implemented by the layer's mixin on {@code WalkNodeEvaluator}. */
    public interface Cached {
        PathType legacyconnector$cachedPathType(int x, int y, int z);

        PathType legacyconnector$blockPathType(Mob mob, BlockPos pos);
    }

    /** 0: not looked up yet, 1: no translated mixin hooks 1.20.1's {@code getBlockPathType(mob, pos)}, 2: one does. */
    private static byte typeHooked;

    public static boolean typeHooked() {
        byte b = typeHooked;
        if (b == 0) typeHooked = b = org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets.hooked("net/minecraft/world/level/pathfinder/WalkNodeEvaluator",
                "getBlockPathType", "(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/pathfinder/PathType;") ? (byte) 2 : (byte) 1;
        return b == 2;
    }

    /** The put-back {@code getBlockPathType(mob, pos)}, with the evaluator's mob as 1.20.1 asked it. */
    public static PathType blockPathType(WalkNodeEvaluator evaluator, int x, int y, int z) {
        return ((Cached) evaluator).legacyconnector$blockPathType(evaluator.mob, new BlockPos(x, y, z));
    }

    /** {@code getCachedBlockPathType(x, y, z)}: 1.21.1's protected {@code getCachedPathType} (the flying evaluator overrides it with its own cache). */
    public static PathType cachedPathType(WalkNodeEvaluator evaluator, int x, int y, int z) {
        return ((Cached) evaluator).legacyconnector$cachedPathType(x, y, z);
    }
}
