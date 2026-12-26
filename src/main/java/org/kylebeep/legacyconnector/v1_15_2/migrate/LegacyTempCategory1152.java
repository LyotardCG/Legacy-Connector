package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.level.biome.Biome;
import org.kylebeep.legacyconnector.v1_18_2.world.BiomeCategory1182;

/** Minecraft 1.15's {@code Biome.BiomeTempCategory} (removed in 1.16): how warm a biome is, from its category and base temperature. */
public enum LegacyTempCategory1152 {
    OCEAN("ocean"),
    COLD("cold"),
    MEDIUM("medium"),
    WARM("warm");

    private final String name;

    LegacyTempCategory1152(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public static LegacyTempCategory1152 byName(String name) {
        for (LegacyTempCategory1152 c : values()) if (c.name.equals(name)) return c;
        return null;
    }

    /** 1.15's {@code biome.getTemperatureCategory()}, with its bounds. */
    public static LegacyTempCategory1152 of(Biome biome) {
        if (BiomeCategory1182.of(biome) == BiomeCategory1182.OCEAN) return OCEAN;
        float temperature = biome.getBaseTemperature();
        return temperature < 0.2F ? COLD : temperature < 1.0F ? MEDIUM : WARM;
    }
}
