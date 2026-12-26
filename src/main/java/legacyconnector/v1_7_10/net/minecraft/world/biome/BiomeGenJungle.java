package legacyconnector.v1_7_10.net.minecraft.world.biome;

/** The jungle (and its edge): warm and wet, mods extend it for their own rainforests. */
public class BiomeGenJungle extends BiomeGenBase {
    private final boolean field_150614_aC;

    public BiomeGenJungle(int id, boolean edge) {
        super(id);
        this.field_150614_aC = edge;
        this.theBiomeDecorator.grassPerChunk = 25;
        this.theBiomeDecorator.flowersPerChunk = 4;
        if (!edge) this.theBiomeDecorator.treesPerChunk = 50;
        else this.theBiomeDecorator.treesPerChunk = 2;
    }

    /** Jungle trees and shrubs; the edge has no giant ones. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenAbstractTree func_150567_a(java.util.Random rand) {
        return org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaTrees1710.jungle(field_150614_aC, rand, worldGeneratorBigTree);
    }
}
