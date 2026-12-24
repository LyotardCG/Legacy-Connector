package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

/** Members of the old {@code StructurePiece} that 1.21.1 no longer has, for mods' own pieces. */
public final class StructurePieces1201 {
    private StructurePieces1201() {}

    /**
     * The old {@code edgesLiquid(level, box)}: whether a liquid touches the piece's box grown by one block on any side, within the chunk's box; a piece
     * (a mineshaft corridor, a stronghold room) does not build where it would open onto water or lava. It read the bottom and top faces, then the two
     * north/south faces, then the two west/east faces, and asked each block's material whether it was a liquid.
     */
    public static boolean edgesLiquid(StructurePiece piece, BlockGetter level, BoundingBox box) {
        BoundingBox own = piece.getBoundingBox();
        int minX = Math.max(own.minX() - 1, box.minX());
        int minY = Math.max(own.minY() - 1, box.minY());
        int minZ = Math.max(own.minZ() - 1, box.minZ());
        int maxX = Math.min(own.maxX() + 1, box.maxX());
        int maxY = Math.min(own.maxY() + 1, box.maxY());
        int maxZ = Math.min(own.maxZ() + 1, box.maxZ());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (liquid(level.getBlockState(pos.set(x, minY, z)))) return true;
                if (liquid(level.getBlockState(pos.set(x, maxY, z)))) return true;
            }
        }
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                if (liquid(level.getBlockState(pos.set(x, y, minZ)))) return true;
                if (liquid(level.getBlockState(pos.set(x, y, maxZ)))) return true;
            }
        }
        for (int z = minZ; z <= maxZ; z++) {
            for (int y = minY; y <= maxY; y++) {
                if (liquid(level.getBlockState(pos.set(minX, y, z)))) return true;
                if (liquid(level.getBlockState(pos.set(maxX, y, z)))) return true;
            }
        }
        return false;
    }

    /** The old {@code state.getMaterial().isLiquid()}, as the layer answers it for every legacy material query. */
    private static boolean liquid(BlockState state) {
        return org.kylepitcock.legacyconnector.v1_19_2.migrate.Materials1192.getMaterial(state).isLiquid();
    }
}
