package legacyconnector.v1_6_4.facade.net.minecraft.world.gen;

/** Facade of the 1.7.10 shim's {@code ChunkProviderGenerate} for 1.4.7 to 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class ChunkProviderGenerate {
    private ChunkProviderGenerate() {}

    private static final int COLUMNS = 256;
    private static final int GENERATED_HEIGHT = 256;

    /**
     * {@code generateTerrain(chunkX, chunkZ, ids)}: stone and water by the density field, as block ids. The old array is 128 blocks high (its length says so);
     * the shape comes from the 1.7.10 generator the shim has, of which the old array gets the part it has room for.
     */
    public static void generateTerrain(legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderGenerate self, int chunkX, int chunkZ, byte[] ids) {
        legacyconnector.v1_7_10.net.minecraft.block.Block[] blocks = new legacyconnector.v1_7_10.net.minecraft.block.Block[COLUMNS * GENERATED_HEIGHT];
        self.func_147424_a(chunkX, chunkZ, blocks);
        int height = ids.length / COLUMNS;
        for (int column = 0; column < COLUMNS; column++) {
            for (int y = 0; y < height; y++) ids[column * height + y] = y < GENERATED_HEIGHT ? id(blocks[column * GENERATED_HEIGHT + y]) : 0;
        }
    }

    /** {@code replaceBlocksForBiome(chunkX, chunkZ, ids, biomes)}: the event, then each biome's surface; metadata of a surface block is lost, the old array has none. */
    public static void replaceBlocksForBiome(legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderGenerate self, int chunkX, int chunkZ, byte[] ids, legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase[] biomes) {
        legacyconnector.v1_7_10.net.minecraft.block.Block[] blocks = new legacyconnector.v1_7_10.net.minecraft.block.Block[ids.length];
        for (int i = 0; i < ids.length; i++) blocks[i] = ids[i] == 0 ? null : legacyconnector.v1_6_4.net.minecraft.util.Ids.block(ids[i] & 255);
        legacyconnector.v1_7_10.net.minecraft.block.Block[] before = blocks.clone();
        self.replaceBlocksForBiome(chunkX, chunkZ, blocks, new byte[ids.length], biomes);
        // only what changed: an id of the caller's that no block answers for stays
        for (int i = 0; i < ids.length; i++) if (blocks[i] != before[i]) ids[i] = id(blocks[i]);
    }

    /** The id as the byte the old arrays hold. */
    private static byte id(legacyconnector.v1_7_10.net.minecraft.block.Block block) {
        return block == null ? 0 : (byte) legacyconnector.v1_6_4.net.minecraft.util.Ids.blockId(block);
    }
}
