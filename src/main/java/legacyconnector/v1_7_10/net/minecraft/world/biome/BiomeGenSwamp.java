package legacyconnector.v1_7_10.net.minecraft.world.biome;

/** The swamp (1.7.10 {@code BiomeGenSwamp}): few trees, lily pads, reeds, clay, mushrooms, murky water, slimes at night (mods extend it for their own bogs). */
public class BiomeGenSwamp extends BiomeGenBase {
    public BiomeGenSwamp(int id) {
        super(id);
        this.theBiomeDecorator.treesPerChunk = 2;
        this.theBiomeDecorator.flowersPerChunk = 1;
        this.theBiomeDecorator.deadBushPerChunk = 1;
        this.theBiomeDecorator.mushroomsPerChunk = 8;
        this.theBiomeDecorator.reedsPerChunk = 10;
        this.theBiomeDecorator.clayPerChunk = 1;
        this.theBiomeDecorator.waterlilyPerChunk = 4;
        this.theBiomeDecorator.sandPerChunk2 = 0;
        this.theBiomeDecorator.sandPerChunk = 0;
        this.theBiomeDecorator.grassPerChunk = 5;
        this.waterColorMultiplier = 14745518;
        this.spawnableMonsterList.add(new SpawnListEntry(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySlime.class, 1, 1, 1));
    }

    static final int mcc$FOLIAGE = 6975545;

    /** 1.7.10: two fixed colours by the plant noise, without the event. */
    static int mcc$grass(int x, int z) {
        return plantNoise.func_151601_a(x * 0.0225D, z * 0.0225D) < -0.1D ? 5011004 : 6975545;
    }

    /** 1.6.4 and older: the colour map's colour for the plain climate, half mixed with a fixed one. */
    private boolean mcc$mixes() {
        return legacyconnector.v1_6_4.net.minecraft.util.Ids.idEraClass(getClass());
    }

    @Override
    public int getBiomeGrassColor(int x, int y, int z) {
        return mcc$mixes() ? ((mcc$mapGrass(x, 64, z) & 16711422) + 5115470) / 2 : mcc$grass(x, z);
    }

    @Override
    public int getBiomeFoliageColor(int x, int y, int z) {
        return mcc$mixes() ? ((mcc$mapFoliage(x, 64, z) & 16711422) + 5115470) / 2 : mcc$FOLIAGE;
    }

    @Override
    public String mcc$grassModifier(java.util.function.Predicate<BiomeGenBase> own) {
        return own.test(this) || mcc$mixes() ? null : "swamp";
    }

    /** The oaks with vines. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree func_150567_a(java.util.Random rand) {
        return worldGeneratorSwamp;
    }
}
