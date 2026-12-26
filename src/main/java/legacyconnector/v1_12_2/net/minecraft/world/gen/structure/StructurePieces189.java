package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockHorizontal;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.WeightedRandomChestContent;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * How the pieces of 1.8 mods build. 1.8 placed a state as it was given, and the piece turned the metadata before ({@code getMetadataWithOffset}); since 1.9
 * the placing methods turn the state. The calls of 1.8 mods come here and place as given, also when they reach a mod's override; vanilla's own pieces keep
 * 1.12's way.
 */
public final class StructurePieces189 {
    private StructurePieces189() {}

    public static void setBlockState(StructureComponent piece, World world, IBlockState state, int x, int y, int z, StructureBoundingBox box) {
        piece.mcc$asIs++;
        try {
            piece.setBlockState(world, state, x, y, z, box);
        } finally {
            piece.mcc$asIs--;
        }
    }

    public static void fillWithBlocks(StructureComponent piece, World world, StructureBoundingBox box, int x0, int y0, int z0, int x1, int y1, int z1, IBlockState edge, IBlockState inside, boolean existingOnly) {
        piece.mcc$asIs++;
        try {
            piece.fillWithBlocks(world, box, x0, y0, z0, x1, y1, z1, edge, inside, existingOnly);
        } finally {
            piece.mcc$asIs--;
        }
    }

    public static void fillWithRandomBox(StructureComponent piece, World world, StructureBoundingBox box, Random rand, float chance, int x0, int y0, int z0, int x1, int y1, int z1, IBlockState edge, IBlockState inside, boolean existingOnly) {
        piece.mcc$asIs++;
        try {
            piece.generateMaybeBox(world, box, rand, chance, x0, y0, z0, x1, y1, z1, edge, inside, existingOnly, 0);
        } finally {
            piece.mcc$asIs--;
        }
    }

    public static void randomlyPlaceBlock(StructureComponent piece, World world, StructureBoundingBox box, Random rand, float chance, int x, int y, int z, IBlockState state) {
        piece.mcc$asIs++;
        try {
            piece.randomlyPlaceBlock(world, box, rand, chance, x, y, z, state);
        } finally {
            piece.mcc$asIs--;
        }
    }

    public static void randomlyRareFillWithBlocks(StructureComponent piece, World world, StructureBoundingBox box, int x0, int y0, int z0, int x1, int y1, int z1, IBlockState state, boolean existingOnly) {
        piece.mcc$asIs++;
        try {
            piece.randomlyRareFillWithBlocks(world, box, x0, y0, z0, x1, y1, z1, state, existingOnly);
        } finally {
            piece.mcc$asIs--;
        }
    }

    public static void replaceAirAndLiquidDownwards(StructureComponent piece, World world, IBlockState state, int x, int y, int z, StructureBoundingBox box) {
        piece.mcc$asIs++;
        try {
            piece.replaceAirAndLiquidDownwards(world, state, x, y, z, box);
        } finally {
            piece.mcc$asIs--;
        }
    }

    /** 1.8 named the side the door's hinge line looks to; the door faces a quarter turn from it. */
    public static void placeDoorCurrentPosition(StructureComponent piece, World world, StructureBoundingBox box, Random rand, int x, int y, int z, EnumFacing facing) {
        piece.mcc$asIs++;
        try {
            piece.generateDoor(world, box, rand, x, y, z, facing.rotateYCCW(), Blocks.OAK_DOOR);
        } finally {
            piece.mcc$asIs--;
        }
    }

    public static boolean generateChestContents(StructureComponent piece, World world, StructureBoundingBox box, Random rand, int x, int y, int z,
            List<WeightedRandomChestContent> contents, int rolls) {
        if (!piece.generateChest(world, box, rand, x, y, z, null)) return false;
        fill(piece, world, rand, x, y, z, contents, rolls);
        return true;
    }

    public static boolean generateDispenserContents(StructureComponent piece, World world, StructureBoundingBox box, Random rand, int x, int y, int z, int facing,
            List<WeightedRandomChestContent> contents, int rolls) {
        piece.mcc$asIs++;
        try {
            EnumFacing turned = EnumFacing.getFront(getMetadataWithOffset(piece, Blocks.DISPENSER, facing));
            if (!piece.createDispenser(world, box, rand, x, y, z, turned, null)) return false;
        } finally {
            piece.mcc$asIs--;
        }
        fill(piece, world, rand, x, y, z, contents, rolls);
        return true;
    }

    private static void fill(StructureComponent piece, World world, Random rand, int x, int y, int z, List<WeightedRandomChestContent> contents, int rolls) {
        BlockPos pos = new BlockPos(piece.getXWithOffset(x, z), piece.getYWithOffset(y), piece.getZWithOffset(x, z));
        if (contents != null && !contents.isEmpty() && world.getTileEntity(pos) instanceof IInventory inventory) {
            WeightedRandomChestContent.generateChestContents(rand, contents, inventory, rolls);
        }
    }

    /** 1.8's table: the metadata of a block drawn in a piece that looks north, for the side this piece looks to. South and west pieces are mirrored. */
    public static int getMetadataWithOffset(StructureComponent piece, Block block, int meta) {
        EnumFacing side = piece.getCoordBaseMode();
        return side == null ? meta : turn(side.getHorizontalIndex(), kind(block), meta);
    }

    enum Kind { RAIL, DOOR, STAIRS, LADDER, BUTTON, HORIZONTAL, SIX_SIDED, OTHER }

    private static Kind kind(Block block) {
        if (block == Blocks.RAIL) return Kind.RAIL;
        if (block == Blocks.OAK_DOOR || block == Blocks.IRON_DOOR) return Kind.DOOR;
        if (block == Blocks.STONE_STAIRS || block == Blocks.OAK_STAIRS || block == Blocks.NETHER_BRICK_STAIRS || block == Blocks.STONE_BRICK_STAIRS
                || block == Blocks.SANDSTONE_STAIRS) return Kind.STAIRS;
        if (block == Blocks.LADDER) return Kind.LADDER;
        if (block == Blocks.STONE_BUTTON) return Kind.BUTTON;
        if (block == Blocks.TRIPWIRE_HOOK || block instanceof BlockHorizontal) return Kind.HORIZONTAL;
        if (block == Blocks.PISTON || block == Blocks.STICKY_PISTON || block == Blocks.LEVER || block == Blocks.DISPENSER) return Kind.SIX_SIDED;
        return Kind.OTHER;
    }

    /** Sides by horizontal index: 0 south, 1 west, 2 north, 3 east. A row lists the new metadata of 0, 1, 2, ... */
    static int turn(int side, Kind kind, int meta) {
        if (side == 2) return meta;
        int[] row = switch (kind) {
            case RAIL -> side == 0 ? null : new int[] {1, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1};
            case DOOR -> side == 0 ? new int[] {2, 1, 0} : null;
            case STAIRS -> side == 0 ? new int[] {0, 1, 3, 2} : side == 1 ? new int[] {2, 3, 0, 1} : new int[] {2, 3, 1, 0};
            case LADDER, SIX_SIDED -> side == 0 ? new int[] {0, 1, 3, 2} : side == 1 ? new int[] {0, 1, 4, 5, 2, 3} : new int[] {0, 1, 5, 4, 2, 3};
            case BUTTON -> side == 0 ? new int[] {0, 1, 2, 4, 3} : side == 1 ? new int[] {0, 4, 3, 1, 2} : new int[] {0, 4, 3, 2, 1};
            case HORIZONTAL -> side == 0 ? new int[] {2, 1, 0} : side == 1 ? new int[] {3, 2, 1, 0} : new int[] {1, 2, 3, 0};
            case OTHER -> null;
        };
        if (kind == Kind.DOOR && side != 0) return meta + side & 3;
        return row == null || meta < 0 || meta >= row.length ? meta : row[meta];
    }

    /** {@code piece.coordBaseMode = facing}: 1.12 keeps the mirror and rotation of its own placing methods with it. */
    public static void setCoordBaseMode(StructureComponent piece, EnumFacing facing) {
        piece.setCoordBaseMode(facing);
    }
}
