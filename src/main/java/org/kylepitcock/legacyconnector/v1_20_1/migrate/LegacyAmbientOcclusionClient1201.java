package org.kylepitcock.legacyconnector.v1_20_1.migrate;

/**
 * Marks a mod's baked model class that declares Forge 37-47's {@code useAmbientOcclusion(state)} or {@code useAmbientOcclusion(state, renderType)};
 * its 1.21.1 {@code useAmbientOcclusion(state, data, renderType)} is answered by {@link AmbientOcclusionClient1201} ({@code forward/1.20.1/mc-bridges.tsv}).
 */
public interface LegacyAmbientOcclusionClient1201 {
}
