package org.kylebeep.legacyconnector.v1_15_2.world;

import java.util.Set;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Biomes1152;
import org.kylebeep.legacyconnector.v1_16_5.world.SurfaceNoises1165;

/** 1.15's {@code TheEndBiomeSource} (MCP {@code EndBiomeProvider}): the end's biomes by the height of its islands. */
public class LegacyEndSource1152 extends LegacyBiomeSource1152 {
    private final SimplexNoise islandNoise;
    private final Biome end;
    private final Biome highlands;
    private final Biome midlands;
    private final Biome smallIslands;
    private final Biome barrens;

    public LegacyEndSource1152(LegacyEndSourceSettings1152 settings) {
        this(settings.getSeed(), Biomes1152.vanillaField("THE_END"), Biomes1152.vanillaField("END_HIGHLANDS"), Biomes1152.vanillaField("END_MIDLANDS"),
                Biomes1152.vanillaField("SMALL_END_ISLANDS"), Biomes1152.vanillaField("END_BARRENS"));
    }

    private LegacyEndSource1152(long seed, Biome end, Biome highlands, Biome midlands, Biome smallIslands, Biome barrens) {
        super(Set.of(end, highlands, midlands, smallIslands, barrens));
        this.end = end;
        this.highlands = highlands;
        this.midlands = midlands;
        this.smallIslands = smallIslands;
        this.barrens = barrens;
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(seed));
        random.consumeCount(17292);
        this.islandNoise = new SimplexNoise(random);
    }

    /** The biome of a block column (1.14.4's question; 1.15's of a cell comes here through the base class, so an override of either is asked). */
    @Override
    public Biome getBiome(int x, int z) {
        int cx = x >> 4;
        int cz = z >> 4;
        if ((long) cx * cx + (long) cz * cz <= 4096L) return end;
        float height = getHeightValue(cx * 2 + 1, cz * 2 + 1);
        if (height > 40.0F) return highlands;
        if (height >= 0.0F) return midlands;
        return height < -20.0F ? smallIslands : barrens;
    }

    @Override
    protected boolean moreThanTold() {
        return getClass() != LegacyEndSource1152.class;
    }

    @Override
    public float getHeightValue(int x, int z) {
        return SurfaceNoises1165.endHeight(islandNoise, x, z);
    }
}
