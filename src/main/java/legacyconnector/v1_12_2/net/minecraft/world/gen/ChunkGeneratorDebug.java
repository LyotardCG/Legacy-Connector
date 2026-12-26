package legacyconnector.v1_12_2.net.minecraft.world.gen;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;

/**
 * The debug world's generator: every block state on a grid at height 70 above a floor of barriers. 1.8 mods use it as the harmless chunk provider of a
 * world of their own, 1.12 made it a plain generator; it is both here ({@link IChunkProvider189}).
 */
public class ChunkGeneratorDebug implements IChunkProvider189 {
    /** All states, listed when first asked for: the original did it when the class was loaded, too early for blocks registered later. */
    private static final class States {
        static final List<IBlockState> ALL = new ArrayList<>();
        static final int WIDTH;
        static final int LENGTH;

        static {
            for (Block block : Block.REGISTRY) ALL.addAll(block.getBlockState().getValidStates());
            WIDTH = (int) Math.ceil(Math.sqrt(ALL.size()));
            LENGTH = WIDTH == 0 ? 0 : (ALL.size() + WIDTH - 1) / WIDTH;
        }
    }

    private final World world;

    public ChunkGeneratorDebug(World world) {
        this.world = world;
    }

    @Override
    public Chunk provideChunk(int x, int z) {
        ChunkPrimer primer = new ChunkPrimer();
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                primer.setBlockState(i, 60, j, Blocks.BARRIER.getDefaultState());
                IBlockState state = getBlockStateFor(x * 16 + i, z * 16 + j);
                if (state != null) primer.setBlockState(i, 70, j, state);
            }
        }
        Chunk chunk = new Chunk(world, primer, x, z);
        Biome[] biomes = world.getBiomeProvider().getBiomes(null, x * 16, z * 16, 16, 16);
        byte[] ids = new byte[256];
        for (int i = 0; i < ids.length; i++) ids[i] = (byte) Biome.getIdForBiome(biomes[i]);
        chunk.setBiomeArray(ids);
        chunk.generateSkylightMap();
        return chunk;
    }

    /** The state shown at a column: every second one of each direction, counted along x then z; null between them and outside the grid. */
    public static IBlockState getBlockStateFor(int x, int z) {
        if (x <= 0 || z <= 0 || x % 2 == 0 || z % 2 == 0) return null;
        x /= 2;
        z /= 2;
        if (x > States.WIDTH || z > States.LENGTH) return null;
        int index = Math.abs(x * States.WIDTH + z);
        return index < States.ALL.size() ? States.ALL.get(index) : null;
    }

    @Override
    public String makeString() {
        return "DebugLevelSource";
    }

    @Override
    public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
        return world.getBiome(pos).getSpawnableList(type);
    }
}
