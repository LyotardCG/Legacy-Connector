package org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.context.Context;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.traits.AreaTransformer2;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.traits.DimensionOffset1Transformer;

/** 1.16's {@code RegionHillsLayer} (MCP HillsLayer: hills and mutated variants from the river noise), 1.16's algorithm. */
public enum RegionHillsLayer implements AreaTransformer2, DimensionOffset1Transformer {
    INSTANCE;

    private static final Int2IntMap MUTATIONS = new Int2IntOpenHashMap();

    static {
        int[] pairs = {1, 129, 2, 130, 3, 131, 4, 132, 5, 133, 6, 134, 12, 140, 21, 149, 23, 151, 27, 155, 28, 156, 29, 157, 30, 158, 32, 160, 33, 161,
                34, 162, 35, 163, 36, 164, 37, 165, 38, 166, 39, 167};
        for (int i = 0; i < pairs.length; i += 2) MUTATIONS.put(pairs[i], pairs[i + 1]);
    }

    @Override
    public int applyPixel(Context context, Area biomes, Area noise, int x, int z) {
        int i = biomes.get(this.getParentX(x + 1), this.getParentY(z + 1));
        int j = noise.get(this.getParentX(x + 1), this.getParentY(z + 1));
        int k = (j - 2) % 29;
        if (!Layers.isShallowOcean(i) && j >= 2 && k == 1) return MUTATIONS.getOrDefault(i, i);
        if (context.nextRandom(3) == 0 || k == 0) {
            int l = i;
            if (i == 2) l = 17;
            else if (i == 4) l = 18;
            else if (i == 27) l = 28;
            else if (i == 29) l = 1;
            else if (i == 5) l = 19;
            else if (i == 32) l = 33;
            else if (i == 30) l = 31;
            else if (i == 1) l = context.nextRandom(3) == 0 ? 18 : 4;
            else if (i == 12) l = 13;
            else if (i == 21) l = 22;
            else if (i == 168) l = 169;
            else if (i == 0) l = 24;
            else if (i == 45) l = 48;
            else if (i == 46) l = 49;
            else if (i == 10) l = 50;
            else if (i == 3) l = 34;
            else if (i == 35) l = 36;
            else if (Layers.isSame(i, 38)) l = 37;
            else if ((i == 24 || i == 48 || i == 49 || i == 50) && context.nextRandom(3) == 0) l = context.nextRandom(2) == 0 ? 1 : 4;
            if (k == 0 && l != i) l = MUTATIONS.getOrDefault(l, i);
            if (l != i) {
                int same = 0;
                if (Layers.isSame(biomes.get(this.getParentX(x + 1), this.getParentY(z + 0)), i)) same++;
                if (Layers.isSame(biomes.get(this.getParentX(x + 2), this.getParentY(z + 1)), i)) same++;
                if (Layers.isSame(biomes.get(this.getParentX(x + 0), this.getParentY(z + 1)), i)) same++;
                if (Layers.isSame(biomes.get(this.getParentX(x + 1), this.getParentY(z + 2)), i)) same++;
                if (same >= 3) return l;
            }
        }
        return i;
    }
}
