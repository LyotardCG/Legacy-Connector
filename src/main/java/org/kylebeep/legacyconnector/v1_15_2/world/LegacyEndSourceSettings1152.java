package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.world.level.storage.LevelData;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Misc1152;

/** 1.15's {@code TheEndBiomeSourceSettings} (MCP {@code EndBiomeProviderSettings}). */
public class LegacyEndSourceSettings1152 implements LegacyBiomeSourceSettings1152 {
    private long seed;

    public LegacyEndSourceSettings1152(LevelData level) {
        this.seed = Misc1152.worldSeed(level);
    }

    /** 1.14.4's constructor; {@link #setSeed} follows. */
    public LegacyEndSourceSettings1152() {}

    public LegacyEndSourceSettings1152 setSeed(long seed) {
        this.seed = seed;
        return this;
    }

    public long getSeed() {
        return seed;
    }
}
