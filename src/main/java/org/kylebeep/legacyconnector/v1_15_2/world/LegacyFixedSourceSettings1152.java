package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.LevelData;

/** 1.15's {@code FixedBiomeSourceSettings} (MCP {@code SingleBiomeProviderSettings}). */
public class LegacyFixedSourceSettings1152 implements LegacyBiomeSourceSettings1152 {
    private Biome biome;

    public LegacyFixedSourceSettings1152(LevelData level) {}

    /** 1.14.4's constructor. */
    public LegacyFixedSourceSettings1152() {}

    public LegacyFixedSourceSettings1152 setBiome(Biome biome) {
        this.biome = biome;
        return this;
    }

    public Biome getBiome() {
        return biome != null ? biome : org.kylebeep.legacyconnector.v1_15_2.migrate.Biomes1152.vanillaField("PLAINS");
    }
}
