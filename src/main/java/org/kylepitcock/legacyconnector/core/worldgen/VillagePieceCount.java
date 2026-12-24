package org.kylepitcock.legacyconnector.core.worldgen;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Village self test ({@code villages} part): per placed legacy village piece (any version's pool element), the blocks of mods it set itself,
 * summed over the chunks it spans. Neighbouring chunks' features (a legacy tree generator) can write into a piece's box before or after it is
 * placed, depending on which chunk generates first, so a scan of the box at the end is not the same from run to run. Inactive (no snapshot,
 * no map) when the self test is off.
 */
public final class VillagePieceCount {
    private VillagePieceCount() {}

    private static final Map<String, Integer> PLACED =
            org.kylepitcock.legacyconnector.core.flags.SelfTests.on("villages") ? new ConcurrentHashMap<>() : null;

    /** What a piece's box held in the chunk being placed, before the piece placed its part there. */
    public record Snapshot(BoundingBox box, BlockState[] states) {}

    /** Call before the piece places its part in {@code chunk}; null when the self test is off or the piece is not in the chunk. */
    public static Snapshot before(WorldGenLevel level, BoundingBox piece, BoundingBox chunk) {
        if (PLACED == null || !piece.intersects(chunk)) return null;
        BoundingBox b = new BoundingBox(Math.max(piece.minX(), chunk.minX()), Math.max(piece.minY(), chunk.minY()), Math.max(piece.minZ(), chunk.minZ()),
                Math.min(piece.maxX(), chunk.maxX()), Math.min(piece.maxY(), chunk.maxY()), Math.min(piece.maxZ(), chunk.maxZ()));
        BlockState[] out = new BlockState[b.getXSpan() * b.getYSpan() * b.getZSpan()];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int i = 0;
        for (int x = b.minX(); x <= b.maxX(); x++) for (int y = b.minY(); y <= b.maxY(); y++) for (int z = b.minZ(); z <= b.maxZ(); z++)
            out[i++] = level.getBlockState(pos.set(x, y, z));
        return new Snapshot(b, out);
    }

    /** Call after the piece placed its part: adds the positions it changed to a block of a mod to the piece's count. */
    public static void after(WorldGenLevel level, BlockPos position, Rotation rotation, Snapshot before) {
        if (before == null || PLACED == null) return;
        BoundingBox b = before.box();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int i = 0, n = 0;
        for (int x = b.minX(); x <= b.maxX(); x++) for (int y = b.minY(); y <= b.maxY(); y++) for (int z = b.minZ(); z <= b.maxZ(); z++) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (state != before.states()[i++] && !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("minecraft")) n++;
        }
        PLACED.merge(key(position, rotation), n, Integer::sum);
    }

    /** The count of a placed piece ({@code PoolElementStructurePiece} position and rotation), or -1 when none was recorded. */
    public static int placed(BlockPos position, Rotation rotation) {
        Integer n = PLACED == null ? null : PLACED.get(key(position, rotation));
        return n == null ? -1 : n;
    }

    private static String key(BlockPos position, Rotation rotation) {
        return position.asLong() + "/" + rotation.ordinal();
    }
}
