package legacyconnector.v1_7_10.net.minecraft.world.biome;

/**
 * The forests (1.7.10 {@code BiomeGenForest}): type 0 the forest, 1 the flower forest, 2 the birch forest, 3 the roofed forest (no ordinary trees);
 * mods extend it for their own woods.
 */
public class BiomeGenForest extends BiomeGenBase {
    private final int field_150632_aF;

    public BiomeGenForest(int id, int type) {
        super(id);
        this.field_150632_aF = type;
        this.theBiomeDecorator.treesPerChunk = 10;
        this.theBiomeDecorator.grassPerChunk = 2;
        if (type == 1) {
            this.theBiomeDecorator.treesPerChunk = 6;
            this.theBiomeDecorator.flowersPerChunk = 100;
            this.theBiomeDecorator.grassPerChunk = 1;
        }
        setTemperatureRainfall(0.7F, 0.8F);
        if (type == 2) setTemperatureRainfall(0.6F, 0.6F);
        if (type == 0) this.spawnableCreatureList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityWolf.class, 5, 4, 4));
        if (type == 3) this.theBiomeDecorator.treesPerChunk = -999;
    }

    /** The dark grass of the roofed forest. */
    static int mcc$roofed(int color) {
        return (color & 16711422) + 2634762 >> 1;
    }

    @Override
    public int getBiomeGrassColor(int x, int y, int z) {
        int color = super.getBiomeGrassColor(x, y, z);
        return this.field_150632_aF == 3 ? mcc$roofed(color) : color;
    }

    @Override
    public String mcc$grassModifier(java.util.function.Predicate<BiomeGenBase> own) {
        return this.field_150632_aF == 3 && !own.test(this) ? "dark_forest" : null;
    }

    /** Oaks and birches, birches alone, or the roofed forest's dark oaks. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree func_150567_a(java.util.Random rand) {
        return org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaTrees1710.forest(field_150632_aF, rand, worldGeneratorTrees);
    }
}
