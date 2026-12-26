package org.kylebeep.legacyconnector.v1_15_2.world;

import java.util.function.Function;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.storage.LevelData;

/** 1.15's {@code BiomeSourceType} (MCP {@code BiomeProviderType}): makes a biome source from its settings; mods register their own. */
public class LegacyBiomeSourceType1152<C extends LegacyBiomeSourceSettings1152, T extends BiomeSource> {
    public static final LegacyBiomeSourceType1152<LegacyFixedSourceSettings1152, BiomeSource> FIXED =
            new LegacyBiomeSourceType1152<>(Generation1152::fixedSource, (Function<LevelData, LegacyFixedSourceSettings1152>) LegacyFixedSourceSettings1152::new);
    public static final LegacyBiomeSourceType1152<LegacyOverworldSourceSettings1152, BiomeSource> VANILLA_LAYERED =
            new LegacyBiomeSourceType1152<>(LegacyOverworldSource1152::new, (Function<LevelData, LegacyOverworldSourceSettings1152>) LegacyOverworldSourceSettings1152::new);
    public static final LegacyBiomeSourceType1152<LegacyEndSourceSettings1152, BiomeSource> THE_END =
            new LegacyBiomeSourceType1152<>(LegacyEndSource1152::new, (Function<LevelData, LegacyEndSourceSettings1152>) LegacyEndSourceSettings1152::new);

    private final Function<C, T> factory;
    private final Function<LevelData, C> settingsFactory;

    public LegacyBiomeSourceType1152(Function<C, T> factory, Function<LevelData, C> settingsFactory) {
        this.factory = factory;
        this.settingsFactory = settingsFactory;
    }

    /** 1.14.4's constructor: its settings were made empty and filled by the caller. */
    public LegacyBiomeSourceType1152(Function<C, T> factory, java.util.function.Supplier<C> settingsFactory) {
        this(factory, (LevelData level) -> settingsFactory.get());
    }

    /** 1.14.4's {@code createSettings()}. */
    public C createSettings() {
        return settingsFactory.apply(null);
    }

    public T create(C settings) {
        return factory.apply(settings);
    }

    public C createSettings(LevelData level) {
        return settingsFactory.apply(level);
    }
}
