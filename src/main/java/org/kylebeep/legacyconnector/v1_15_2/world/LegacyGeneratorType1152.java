package org.kylebeep.legacyconnector.v1_15_2.world;

import java.util.function.Supplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;

/** 1.15's {@code ChunkGeneratorType}: makes a generator for a level; mods register their own and take the game's terrains from here (not the superflat one yet). */
public class LegacyGeneratorType1152<C extends LegacyGeneratorSettings1152, T extends ChunkGenerator> implements LegacyGeneratorFactory1152<C, T> {
    public static final LegacyGeneratorType1152<LegacyOverworldSettings1152, LegacyOverworldGenerator1152> SURFACE =
            new LegacyGeneratorType1152<>(LegacyOverworldGenerator1152::new, true, LegacyOverworldSettings1152::new);
    public static final LegacyGeneratorType1152<LegacyNetherSettings1152, LegacyNetherGenerator1152> CAVES =
            new LegacyGeneratorType1152<>(LegacyNetherGenerator1152::new, true, LegacyNetherSettings1152::new);
    public static final LegacyGeneratorType1152<LegacyEndSettings1152, LegacyEndGenerator1152> FLOATING_ISLANDS =
            new LegacyGeneratorType1152<>(LegacyEndGenerator1152::new, true, LegacyEndSettings1152::new);
    public static final LegacyGeneratorType1152<LegacyDebugSettings1152, LegacyDebugGenerator1152> DEBUG =
            new LegacyGeneratorType1152<>(LegacyDebugGenerator1152::new, false, LegacyDebugSettings1152::new);

    private final LegacyGeneratorFactory1152<C, T> factory;
    private final boolean isPublic;
    private final Supplier<C> settingsFactory;

    public LegacyGeneratorType1152(LegacyGeneratorFactory1152<C, T> factory, boolean isPublic, Supplier<C> settingsFactory) {
        this.factory = factory;
        this.isPublic = isPublic;
        this.settingsFactory = settingsFactory;
    }

    @Override
    public T create(Level level, BiomeSource source, C settings) {
        return factory.create(level, source, settings);
    }

    public C createSettings() {
        return settingsFactory.get();
    }

    public boolean isPublic() {
        return isPublic;
    }
}
