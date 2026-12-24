package org.kylepitcock.legacyconnector.v1_16_5.world;

import java.util.List;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import org.kylepitcock.legacyconnector.core.worldgen.CodeDimensions;

/**
 * 1.16's dimension types and dimensions mods added in code ({@link CodeDimensions}' source for 1.16.5). 1.16 built the game's dimension types in
 * {@code DimensionType.registerBuiltin} and its default dimensions in {@code DimensionType.defaultDimensions}; mods mixed into both (1.16 AE2: its
 * spatial storage type and dimension). 1.18 made both data, so those mixins move onto the layer's stand-ins of the two methods ({@link
 * DimensionTypes1165}, mixin-targets C rows), and this source calls them once with the shared empty registries: what the mods' handlers register is
 * written as data, and called again with each world's seed for the dimension's generator (1.16 made it with the seed). Runs only with hosted 1.16 mods.
 */
public final class ModDimensions1165 {
    private ModDimensions1165() {}

    public static void install() {
        CodeDimensions.addSource("1.16.5", ModDimensions1165::collect);
    }

    static void collect(MappedRegistry<DimensionType> types, MappedRegistry<LevelStem> stems, RegistryAccess registries, long seed) {
        // only with hosted 1.16 mods (no 1.16 mod, no mixin of the 1.16 methods)
        if (!org.kylepitcock.legacyconnector.core.flags.Flags.FORGE1201_SOURCES.get("").contains("=1.16.5")) return;
        DimensionTypes1165.registerBuiltin(new RegistryAccess.ImmutableRegistryAccess(List.of(types)));
        MappedRegistry<LevelStem> made;
        DimensionTypes1165.COLLECTING.set(true);
        try {
            made = DimensionTypes1165.defaultDimensions(types, registries.registryOrThrow(Registries.BIOME), registries.registryOrThrow(Registries.NOISE_SETTINGS), seed);
        } finally {
            DimensionTypes1165.COLLECTING.remove();
        }
        for (var e : made.entrySet()) CodeDimensions.register(stems, e.getKey(), e.getValue());
    }
}
