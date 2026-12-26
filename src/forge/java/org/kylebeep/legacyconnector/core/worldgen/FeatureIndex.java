package org.kylebeep.legacyconnector.core.worldgen;

/** A chunk generator that lists its biomes' features again, after its biome source got more biomes ({@code mixin/ChunkGeneratorFeatureIndexMixin}). */
public interface FeatureIndex {
    void legacyconnector$refreshFeatures();
}
