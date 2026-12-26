package legacyconnector.v1_12_2.net.minecraft.world.biome;

/** 1.12.2 vanilla biome class mods extend (its terrain and decoration are the modern game's in modern worlds). */
public class BiomeSwamp extends Biome {
    /** 1.8's {@code BiomeGenSwamp(int id)}: unnamed until the mod's setters name it. */
    public BiomeSwamp(int id) {
        this(new BiomeProperties("Unnamed"));
        mcc$claim(id);
    }

    public BiomeSwamp(BiomeProperties properties) {
        super(properties);
    }

    @Override
    public void addDefaultFlowers() {
        addFlower(mcc$flower(net.minecraft.world.level.block.Blocks.BLUE_ORCHID), 10);
    }

    protected static final legacyconnector.v1_12_2.net.minecraft.world.gen.NoiseGeneratorPerlin GRASS_COLOR_NOISE = Biome.GRASS_COLOR_NOISE;

    /** Two fixed colours by the grass noise. */
    static int mcc$grass(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
        return GRASS_COLOR_NOISE.getValue((double) pos.getX() * 0.0225D, (double) pos.getZ() * 0.0225D) < -0.1D ? 5011004 : 6975545;
    }

    @Override
    public int getGrassColorAtPos(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
        return getModdedBiomeGrassColor(mcc$grass(pos));
    }

    @Override
    public int getFoliageColorAtPos(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos) {
        return getModdedBiomeFoliageColor(6975545);
    }

    @Override
    public String mcc$grassModifier(boolean own) {
        return own ? null : "swamp";
    }
}
