package org.kylebeep.legacyconnector.v1_16_5.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProviderType;

/**
 * 1.16's {@code BlockStateProviderType.FOREST_FLOWER_PROVIDER}: its codec was a unit of the forest flower provider (the flower picked by a noise
 * over the flower forest's flowers). 1.18 made that provider the flower forest's {@code noise_provider}, so this type
 * ({@code legacyconnector:forest_flower_provider_1165}) is a unit of vanilla's flower forest provider: a mod provider that names it as its type
 * encodes as it did in 1.16 and decodes to the vanilla flowers.
 */
public final class ForestFlowerProvider1165 {
    private ForestFlowerProvider1165() {}

    public static final BlockStateProviderType<BlockStateProvider> TYPE =
            org.kylebeep.legacyconnector.v1_20_1.migrate.StandInNames.named(new BlockStateProviderType<BlockStateProvider>(MapCodec.unit(ForestFlowerProvider1165::provider)), "forest_flower_provider");

    private static volatile BlockStateProvider provider;

    /** 1.16 {@code BlockStateProviderType.FOREST_FLOWER_PROVIDER} (forward/1.16.5 mc-fields row). */
    public static BlockStateProviderType<?> forestFlowerProvider() {
        return TYPE;
    }

    /** Vanilla's flower forest flowers ({@code VegetationFeatures.FLOWER_FLOWER_FOREST}'s provider); poppies if that cannot be read. */
    public static BlockStateProvider provider() {
        BlockStateProvider p = provider;
        if (p != null) return p;
        try {
            var feature = VanillaRegistries.createLookup().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                    .getOrThrow(VegetationFeatures.FLOWER_FLOWER_FOREST).value();
            if (feature.config() instanceof RandomPatchConfiguration patch
                    && patch.feature().value().feature().value().config() instanceof SimpleBlockConfiguration block) {
                p = block.toPlace();
            }
        } catch (RuntimeException ignored) {
            // falls back below
        }
        if (p == null) p = BlockStateProvider.simple(Blocks.POPPY);
        provider = p;
        return p;
    }
}
