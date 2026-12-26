package org.kylebeep.legacyconnector.core;

import java.util.Comparator;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;

/**
 * The nether portals of the old game's own teleporter (Minecraft 1.12.2 and older): the nearest one within 128 blocks in every dimension, or a new one
 * within 16. The old game read each block of that area; the modern game keeps a list of its portals and has a builder, so those answer here.
 */
public final class LegacyPortals {
    private LegacyPortals() {}

    /** How far the old game looked for a portal, to each side and at any height. */
    static final int REACH = 128;

    /** The lowest block of the portal nearest by the version's own measure, null when there is none within reach. */
    public static BlockPos nearest(ServerLevel level, BlockPos from, ToDoubleFunction<BlockPos> distance) {
        var known = level.getPoiManager();
        known.ensureLoadedAndValid(level, from, REACH);
        return nearest(level, known.getInSquare(type -> type.is(PoiTypes.NETHER_PORTAL), from, REACH, PoiManager.Occupancy.ANY).map(PoiRecord::getPos), distance);
    }

    static BlockPos nearest(BlockGetter level, Stream<BlockPos> portals, ToDoubleFunction<BlockPos> distance) {
        // of two equally near ones the old loops kept the first they met: x and z upwards, y downwards
        return portals.filter(p -> isPortal(level, p)).map(p -> lowest(level, p)).min(Comparator.comparingDouble(distance).thenComparingInt(BlockPos::getX)
                .thenComparingInt(BlockPos::getZ).thenComparingInt(p -> -p.getY())).orElse(null);
    }

    public static boolean isPortal(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.NETHER_PORTAL);
    }

    private static BlockPos lowest(BlockGetter level, BlockPos portal) {
        while (isPortal(level, portal.below())) portal = portal.below();
        return portal.immutable();
    }

    /**
     * Builds a portal near the place; answers the block of its bottom row that is nearest by the version's own measure, null when the world's border leaves
     * no room. The answer has to be kept by who asks: the modern game lists a new portal only after the task that is running.
     */
    public static BlockPos build(ServerLevel level, BlockPos near, Direction.Axis axis, ToDoubleFunction<BlockPos> distance) {
        var made = level.getPortalForcer().createPortal(near, axis).orElse(null);
        if (made == null) return null;
        var along = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        return Stream.iterate(0, i -> i < made.axis1Size, i -> i + 1).map(i -> made.minCorner.relative(along, i)).min(Comparator.comparingDouble(distance)).orElse(null);
    }
}
