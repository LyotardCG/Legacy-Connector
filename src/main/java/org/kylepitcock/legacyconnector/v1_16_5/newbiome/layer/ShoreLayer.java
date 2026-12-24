package org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.context.Context;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.traits.CastleTransformer;

/** 1.16's {@code ShoreLayer} (beaches, snowy beaches, stone shores, jungle edges, mushroom shores), 1.16's algorithm. */
public enum ShoreLayer implements CastleTransformer {
    INSTANCE;

    private static final IntSet SNOWY = new IntOpenHashSet(new int[] {26, 11, 12, 13, 140, 30, 31, 158, 10});
    private static final IntSet JUNGLES = new IntOpenHashSet(new int[] {168, 169, 21, 22, 23, 149, 151});

    @Override
    public int apply(Context context, int n, int e, int s, int w, int c) {
        if (c == 14) {
            if (Layers.isShallowOcean(n) || Layers.isShallowOcean(e) || Layers.isShallowOcean(s) || Layers.isShallowOcean(w)) return 15;
        } else if (JUNGLES.contains(c)) {
            if (!isJungleCompatible(n) || !isJungleCompatible(e) || !isJungleCompatible(s) || !isJungleCompatible(w)) return 23;
            if (Layers.isOcean(n) || Layers.isOcean(e) || Layers.isOcean(s) || Layers.isOcean(w)) return 16;
        } else if (c != 3 && c != 34 && c != 20) {
            if (SNOWY.contains(c)) {
                if (!Layers.isOcean(c) && (Layers.isOcean(n) || Layers.isOcean(e) || Layers.isOcean(s) || Layers.isOcean(w))) return 26;
            } else if (c != 37 && c != 38) {
                if (!Layers.isOcean(c) && c != 7 && c != 6 && (Layers.isOcean(n) || Layers.isOcean(e) || Layers.isOcean(s) || Layers.isOcean(w))) return 16;
            } else if (!Layers.isOcean(n) && !Layers.isOcean(e) && !Layers.isOcean(s) && !Layers.isOcean(w)
                    && (!isMesa(n) || !isMesa(e) || !isMesa(s) || !isMesa(w))) {
                return 2;
            }
        } else if (!Layers.isOcean(c) && (Layers.isOcean(n) || Layers.isOcean(e) || Layers.isOcean(s) || Layers.isOcean(w))) {
            return 25;
        }
        return c;
    }

    private static boolean isJungleCompatible(int id) {
        return JUNGLES.contains(id) || id == 4 || id == 5 || Layers.isOcean(id);
    }

    private static boolean isMesa(int id) {
        return id == 37 || id == 38 || id == 39 || id == 165 || id == 166 || id == 167;
    }
}
