package org.kylepitcock.legacyconnector.v1_18_2.world;

import com.mojang.serialization.Lifecycle;
import java.util.Set;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import org.kylepitcock.legacyconnector.core.worldgen.CodeDimensions;

/**
 * 1.18.2's dimension types and dimensions mods added in code ({@link CodeDimensions}' source for 1.18.2). 1.18.2 built the game's dimension types in
 * {@code DimensionType.registerBuiltin} and its default dimensions in {@code DimensionType.defaultDimensions}; mods mixed into both (structure_gel posts
 * its dimension events there for its dependents, AE2 adds its spatial storage type and dimension, BYG replaces the nether's and the end's biome sources).
 * 1.19 made both data, so those mixins move onto the layer's stand-ins ({@link DimensionTypes1182}, mixin-targets C rows), and this source calls them
 * with a writable access holding the game's own dimension types (the mods look them up by key): the types the mods add and the stems they add or
 * replace are written as data, and called again with each world's seed for the dimension's generator. Runs only with hosted 1.18.2 mods.
 */
public final class ModDimensions1182 {
    private ModDimensions1182() {
    }

    public static void install() {
        CodeDimensions.addSource("1.18.2", ModDimensions1182::collect);
    }

    static void collect(MappedRegistry<DimensionType> types, MappedRegistry<LevelStem> stems, RegistryAccess registries, long seed) {
        // only with hosted 1.18.2 mods (no 1.18.2 mod, no mixin of the 1.18.2 methods)
        if (!org.kylepitcock.legacyconnector.core.flags.Flags.FORGE1201_SOURCES.get("").contains("=1.18.2")) return;
        MappedRegistry<DimensionType> all = gamesTypes();
        Set<ResourceKey<DimensionType>> games = Set.copyOf(all.registryKeySet());
        WritableAccess1182 access = WritableAccess1182.withTypes(all, registries);
        DimensionTypes1182.registerBuiltin(access);
        for (var e : all.entrySet()) if (!games.contains(e.getKey())) CodeDimensions.register(types, e.getKey(), e.getValue());
        Registry<LevelStem> made = DimensionTypes1182.defaultDimensions(access, seed);
        for (var e : made.entrySet()) if (!DimensionTypes1182.isGamesOwn(e.getValue())) CodeDimensions.register(stems, e.getKey(), e.getValue());
    }

    /** The game's own dimension types (overworld, its caves variant, nether, end), as 1.21.1 bootstraps them. */
    static MappedRegistry<DimensionType> gamesTypes() {
        MappedRegistry<DimensionType> out = new MappedRegistry<>(Registries.DIMENSION_TYPE, Lifecycle.stable());
        net.minecraft.data.worldgen.DimensionTypes.bootstrap(new BootstrapContext<>() {
            @Override
            public net.minecraft.core.Holder.Reference<DimensionType> register(ResourceKey<DimensionType> key, DimensionType value, Lifecycle lifecycle) {
                return out.register(key, value, RegistrationInfo.BUILT_IN);
            }

            @Override
            public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> registryKey) {
                throw new UnsupportedOperationException("dimension types look up nothing");
            }
        });
        return out;
    }
}
