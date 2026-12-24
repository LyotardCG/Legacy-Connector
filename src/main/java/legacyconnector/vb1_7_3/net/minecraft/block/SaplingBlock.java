package legacyconnector.vb1_7_3.net.minecraft.block;

import java.util.Random;

import legacyconnector.vb1_7_3.net.minecraft.world.World;

/**
 * Beta 1.7.3 {@code BlockSapling}: meta bits 0-1 are the tree type (0 oak, 1 spruce, 2 birch), bit 3 the first growth stage. A random
 * tick with light 9 or more above grows it one stage in 30. Trees come from the native tree growers (oak: 1 in 10 a fancy oak, as Beta's
 * big tree); detached generation without a level falls back to Beta's small oak.
 */
public class SaplingBlock extends PlantBlock {
    public SaplingBlock(int id, int textureId) {
        super(id, textureId);
        float f = 0.4F;
        setBoundingBox(0.5F - f, 0.0F, 0.5F - f, 0.5F + f, f * 2.0F, 0.5F + f);
    }

    @Override
    public void onTick(World world, int x, int y, int z, Random random) {
        super.onTick(world, x, y, z, random);
        // a vanilla sapling view grows through its own native random tick
        if (mcc$owner == null && mcc$modern != null) return;
        if (world.isRemote || world.getLightLevel(x, y + 1, z) < 9 || random.nextInt(30) != 0) return;
        int meta = world.getBlockMeta(x, y, z);
        if ((meta & 8) == 0) world.setBlockMeta(x, y, z, meta | 8);
        else generate(world, x, y, z, random);
    }

    @Override
    public int getTexture(int side, int meta) {
        meta &= 3;
        if (meta == 1) return 63;
        if (meta == 2) return 79;
        return super.getTexture(side, meta);
    }

    /** MCP {@code growTree}: replaces the sapling with a tree of its type; the sapling stays when the tree does not fit. */
    public void generate(World world, int x, int y, int z, Random random) {
        int type = world.getBlockMeta(x, y, z) & 3;
        if (!World.mcc$generationActive() && world.mcc$level() instanceof net.minecraft.server.level.ServerLevel level) {
            var pos = new net.minecraft.core.BlockPos(x, y, z);
            var state = level.getBlockState(pos);
            if (mcc$owner == null && state.getBlock() instanceof net.minecraft.world.level.block.SaplingBlock sapling) {
                sapling.advanceTree(level, pos, state.setValue(net.minecraft.world.level.block.SaplingBlock.STAGE, 1), level.getRandom());
                return;
            }
            var grower = type == 1 ? net.minecraft.world.level.block.grower.TreeGrower.SPRUCE
                    : type == 2 ? net.minecraft.world.level.block.grower.TreeGrower.BIRCH : net.minecraft.world.level.block.grower.TreeGrower.OAK;
            grower.growTree(level, level.getChunkSource().getGenerator(), pos, state, level.getRandom());
            return;
        }
        int meta = world.getBlockMeta(x, y, z);
        world.setBlockWithoutNotifyingNeighbors(x, y, z, 0);
        if (!new legacyconnector.vb1_7_3.net.minecraft.world.gen.feature.OakTreeFeature().generate(world, random, x, y, z))
            world.setBlockWithoutNotifyingNeighbors(x, y, z, id, meta);
    }

    @Override
    public int getDroppedItemMeta(int meta) {
        return meta & 3;
    }
}
