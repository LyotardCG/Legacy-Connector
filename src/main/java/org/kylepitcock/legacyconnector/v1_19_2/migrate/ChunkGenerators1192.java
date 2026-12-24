package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.datafixers.Products;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/**
 * 1.19.2's chunk generators held the structure sets they place: {@code ChunkGenerator(Registry<StructureSet>, Optional<HolderSet<StructureSet>>
 * overrides, BiomeSource)} and the codec part {@code commonCodec(instance)} that read the structure set registry from the registry ops. 1.19.3 moved
 * the structure sets out of the generator: {@code ChunkGenerator(BiomeSource)}, and the structure state the level builds asks
 * {@code createState}, which a generator limited to some sets overrides ({@code FlatLevelSource}).
 * <ul>
 *   <li>{@code commonCodec}: a codec part that writes nothing (1.19.2's read the registry from the ops and wrote nothing either) and gives the
 *       stand-in of the structure set registry ({@link BuiltinRegistries1192}), which answers from the world's registry.</li>
 *   <li>the constructor: the overrides a generator passes are recorded for its biome source; {@code createState} of a generator whose overrides
 *       are recorded places only those sets, as 1.19.2 did ({@code ChunkGeneratorStructures1192Mixin}, the same state as the flat generator's).
 *       {@code Optional.empty()} (every set of the world) records nothing.</li>
 * </ul>
 */
public final class ChunkGenerators1192 {
    private ChunkGenerators1192() {
    }

    /** Overrides by the biome source the generator passed to its super constructor (the generator's own: it reads it back as {@code biomeSource}). */
    private static final Map<BiomeSource, HolderSet<StructureSet>> OVERRIDES = Collections.synchronizedMap(new WeakHashMap<>());

    @SuppressWarnings("unchecked")
    private static Registry<StructureSet> structureSets() {
        return BuiltinRegistries1192.<StructureSet>standIn(Registries.STRUCTURE_SET);
    }

    /**
     * A 1.19.2 generator's read of its own {@code structureSets} field (its codec's getter, its placement code): the same stand-in registry
     * {@link #commonCodec} gives, which answers from the world's registry.
     */
    public static Registry<StructureSet> structureSets(Object generator) {
        return structureSets();
    }

    /** {@code ChunkGenerator.commonCodec(instance)}. */
    public static <T extends ChunkGenerator> Products.P1<RecordCodecBuilder.Mu<T>, Registry<StructureSet>> commonCodec(RecordCodecBuilder.Instance<T> instance) {
        Registry<StructureSet> sets = structureSets();
        return instance.group(MapCodec.unit(sets).forGetter(generator -> sets));
    }

    /** The super constructor's structure set overrides (argument 1) and biome source (argument 2): records the overrides, gives the biome source. */
    public static BiomeSource biomeSource(Optional<HolderSet<StructureSet>> overrides, BiomeSource source) {
        if (overrides != null && overrides.isPresent() && source != null) OVERRIDES.put(source, overrides.get());
        return source;
    }

    /** The structure sets a 1.19.2 generator with this biome source limited itself to, or null (every set of the world). */
    public static HolderSet<StructureSet> overrides(BiomeSource source) {
        return OVERRIDES.isEmpty() ? null : OVERRIDES.get(source);
    }
}
