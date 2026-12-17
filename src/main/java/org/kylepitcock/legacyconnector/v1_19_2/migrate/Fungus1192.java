package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.HugeFungusConfiguration;

/**
 * Forward stage C (1.19.2 -> 1.20.1): {@code FungusBlock(Properties, Supplier<Holder<ConfiguredFeature<HugeFungusConfiguration, ?>>>)}. 1.19.3 gave the
 * fungus the key of its feature and the block it grows on instead; 1.19.2 took both from the supplied feature (its key, and its configuration's
 * {@code validBaseState}). The supplier is asked once, at construction: a feature not there yet (a mod registering it later) leaves a key nothing is
 * registered under (bone meal then grows nothing) and no ground block. A subclass that overrides growth (the usual case for a mod fungus) is not affected.
 * Row: forward/1.19.2/mc-calls.tsv (stage 1, blocks).
 */
public final class Fungus1192 {
    private Fungus1192() {}

    private static final ResourceKey<ConfiguredFeature<?, ?>> UNBOUND =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ResourceLocation.fromNamespaceAndPath("legacyconnector", "unbound_fungus"));

    /** The key of the supplied feature. */
    public static ResourceKey<ConfiguredFeature<?, ?>> featureKey(Supplier<?> feature) {
        Holder<?> holder = holder(feature);
        if (holder != null) {
            @SuppressWarnings({"unchecked", "rawtypes"})
            java.util.Optional<ResourceKey<ConfiguredFeature<?, ?>>> key = (java.util.Optional) holder.unwrapKey();
            if (key.isPresent()) return key.get();
        }
        return UNBOUND;
    }

    /** The block the supplied huge fungus grows on ({@code validBaseState}); air when the feature is not known yet. */
    public static Block groundBlock(Supplier<?> feature) {
        Holder<?> holder = holder(feature);
        try {
            if (holder != null && holder.isBound() && holder.value() instanceof ConfiguredFeature<?, ?> configured
                    && configured.config() instanceof HugeFungusConfiguration fungus) return fungus.validBaseState.getBlock();
        } catch (RuntimeException e) {
            // not bound yet
        }
        return Blocks.AIR;
    }

    private static Holder<?> holder(Supplier<?> feature) {
        if (feature == null) return null;
        try {
            return feature.get() instanceof Holder<?> h ? h : null;
        } catch (RuntimeException | LinkageError e) {
            return null; // a registry object that is not filled yet
        }
    }
}
