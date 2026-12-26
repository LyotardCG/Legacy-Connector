package legacyconnector.v1_12_2.net.minecraft.client.renderer;

import java.util.Arrays;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.ChunkCache;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;

/**
 * 1.8.9's cache of a render chunk's surroundings (1.12 compiles from a plain {@link ChunkCache}): a chunk cache that asks for each block
 * and light once. It remembers a box of 20 blocks a side; a position outside of it is looked up each time (1.8.9 failed or took another
 * block's entry there).
 */
public class RegionRenderCache extends ChunkCache {
    private static final int SIDE = 20;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int[] combinedLights = new int[SIDE * SIDE * SIDE];
    private final IBlockState[] blockStates = new IBlockState[SIDE * SIDE * SIDE];

    public RegionRenderCache(World worldIn, BlockPos posFromIn, BlockPos posToIn, int subIn) {
        super(worldIn, posFromIn, posToIn, subIn);
        this.minX = posFromIn.getX() - subIn;
        this.minY = posFromIn.getY() - subIn;
        this.minZ = posFromIn.getZ() - subIn;
        Arrays.fill(combinedLights, -1);
    }

    /** Asked while a chunk is compiled, so a missing tile entity is not made at once. */
    @Override
    public TileEntity getTileEntity(BlockPos pos) {
        return getTileEntity(pos, Chunk.EnumCreateEntityType.QUEUED);
    }

    @Override
    public int getCombinedLight(BlockPos pos, int lightValue) {
        int index = index(pos);
        if (index < 0) return super.getCombinedLight(pos, lightValue);
        int light = combinedLights[index];
        if (light == -1) combinedLights[index] = light = super.getCombinedLight(pos, lightValue);
        return light;
    }

    @Override
    public IBlockState getBlockState(BlockPos pos) {
        int index = index(pos);
        if (index < 0) return super.getBlockState(pos);
        IBlockState state = blockStates[index];
        if (state == null) blockStates[index] = state = super.getBlockState(pos);
        return state;
    }

    private int index(BlockPos pos) {
        int x = pos.getX() - minX, y = pos.getY() - minY, z = pos.getZ() - minZ;
        return x < 0 || y < 0 || z < 0 || x >= SIDE || y >= SIDE || z >= SIDE ? -1 : (x * SIDE + z) * SIDE + y;
    }
}
