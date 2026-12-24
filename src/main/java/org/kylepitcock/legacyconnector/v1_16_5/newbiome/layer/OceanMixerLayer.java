package org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer;

import org.kylepitcock.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.context.Context;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.traits.AreaTransformer2;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.traits.DimensionOffset0Transformer;

/** 1.16's {@code OceanMixerLayer} (MCP MixOceansLayer: ocean temperatures into the biomes), 1.16's algorithm. */
public enum OceanMixerLayer implements AreaTransformer2, DimensionOffset0Transformer {
    INSTANCE;

    @Override
    public int applyPixel(Context context, Area biomes, Area oceans, int x, int z) {
        int biome = biomes.get(this.getParentX(x), this.getParentY(z));
        int ocean = oceans.get(this.getParentX(x), this.getParentY(z));
        if (!Layers.isOcean(biome)) return biome;
        for (int dx = -8; dx <= 8; dx += 4) {
            for (int dz = -8; dz <= 8; dz += 4) {
                int near = biomes.get(this.getParentX(x + dx), this.getParentY(z + dz));
                if (!Layers.isOcean(near)) {
                    if (ocean == 44) return 45;
                    if (ocean == 10) return 46;
                }
            }
        }
        if (biome == 24) {
            if (ocean == 45) return 48;
            if (ocean == 0) return 24;
            if (ocean == 46) return 49;
            if (ocean == 10) return 50;
        }
        return ocean;
    }
}
