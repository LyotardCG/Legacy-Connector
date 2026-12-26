package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.world.level.biome.Biome;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Biomes1152;
import org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyLevelType1152;
import org.kylebeep.legacyconnector.v1_16_5.world.OverworldBiomeSource1165;

/** 1.15's {@code OverworldBiomeSource(settings)}: the 1.16 stand-in made from the settings' seed and world type. */
public class LegacyOverworldSource1152 extends OverworldBiomeSource1165 {
    public LegacyOverworldSource1152(LegacyOverworldSourceSettings1152 settings) {
        super(settings.getSeed(), false, settings.getGeneratorType() == LegacyLevelType1152.LARGE_BIOMES, Biomes1152.registry());
    }

    /** 1.15's question, for a subclass's super call. */
    public Biome getNoiseBiome(int x, int y, int z) {
        return org.kylebeep.legacyconnector.v1_16_5.world.Biomes1165.getNoiseBiome(this, x, y, z);
    }
}
