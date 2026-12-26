package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.world.level.storage.LevelData;
import org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyLevelType1152;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Misc1152;

/** 1.15's {@code OverworldBiomeSourceSettings} (MCP {@code OverworldBiomeProviderSettings}): the world's seed and type. */
public class LegacyOverworldSourceSettings1152 implements LegacyBiomeSourceSettings1152 {
    private LevelData levelData;
    private long seed;
    private LegacyLevelType1152 generatorType = LegacyLevelType1152.NORMAL;
    private LegacyOverworldSettings1152 generatorSettings = new LegacyOverworldSettings1152();

    public LegacyOverworldSourceSettings1152(LevelData level) {
        setLevelData(level);
    }

    /** 1.14.4's constructor; {@link #setLevelData} follows. */
    public LegacyOverworldSourceSettings1152() {}

    /** 1.14.4 kept the level's data itself (1.15: its seed and world type). */
    public final LegacyOverworldSourceSettings1152 setLevelData(LevelData level) {
        this.levelData = level;
        this.seed = Misc1152.worldSeed(level);
        this.generatorType = LegacyLevelType1152.of(level);
        return this;
    }

    public LevelData getLevelData() {
        return levelData;
    }

    public LegacyOverworldSourceSettings1152 setGeneratorSettings(LegacyOverworldSettings1152 settings) {
        this.generatorSettings = settings;
        return this;
    }

    public long getSeed() {
        return seed;
    }

    public LegacyLevelType1152 getGeneratorType() {
        return generatorType;
    }

    public LegacyOverworldSettings1152 getGeneratorSettings() {
        return generatorSettings;
    }
}
